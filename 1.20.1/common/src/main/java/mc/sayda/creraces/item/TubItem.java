package mc.sayda.creraces.item;

import com.google.common.collect.MapMaker;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * The tub from CreRaces Classic, filled or empty, worn as boots. Races that breathe in water can breathe
 * on land in a filled one (see Breathing). Walking spills it until it is empty, and using it on a water
 * source fills it again.
 */
public class TubItem extends ArmorItem {
    /** How many blocks of walking a full tub lasts, as in Classic. */
    public static final int CAPACITY = 195;
    private static final int CENTIMETRES_PER_WATER = 100;
    private static final String WATER = "Water";
    private static final int BAR_COLOR = 0x3F76E4;
    // Centimetres walked since the last spill
    private static final Map<ServerPlayer, Integer> WALKED = new MapMaker().weakKeys().makeMap();

    public TubItem(ArmorMaterial material, Properties properties) {
        super(material, Type.BOOTS, properties);
    }

    /** The water left, 0 for an empty tub. */
    public static int water(ItemStack tub) {
        if (!tub.is(ModItems.WATER_TUB.get())) {
            return 0;
        }
        CompoundTag tag = tub.getTag();
        return tag != null && tag.contains(WATER) ? tag.getInt(WATER) : CAPACITY;
    }

    /** Whether the entity wears a filled tub. */
    public static boolean keepsWet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.WATER_TUB.get());
    }

    /** Spills the worn tub by the distance walked, and swaps it for an empty one when it runs dry. */
    public static void walked(ServerPlayer player, int centimetres) {
        ItemStack tub = player.getItemBySlot(EquipmentSlot.FEET);
        if (!tub.is(ModItems.WATER_TUB.get())) {
            WALKED.remove(player);
            return;
        }
        int walked = WALKED.getOrDefault(player, 0) + centimetres;
        WALKED.put(player, walked % CENTIMETRES_PER_WATER);
        int spilt = walked / CENTIMETRES_PER_WATER;
        if (spilt == 0) {
            return;
        }
        int left = water(tub) - spilt;
        if (left > 0) {
            tub.getOrCreateTag().putInt(WATER, left);
        } else {
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.EMPTY_TUB.get()));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUCKET_EMPTY,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack tub = player.getItemInHand(hand);
        if (water(tub) < CAPACITY && scoopWater(level, player, tub)) {
            ItemStack full = ItemUtils.createFilledResult(tub, player, new ItemStack(ModItems.WATER_TUB.get()));
            return InteractionResultHolder.sidedSuccess(full, level.isClientSide());
        }
        return super.use(level, player, hand);
    }

    /** Takes the water the player looks at, as a bucket does. Works on waterlogged blocks too. */
    private boolean scoopWater(Level level, Player player, ItemStack tub) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().is(FluidTags.WATER) || !(state.getBlock() instanceof BucketPickup source)
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos.relative(hit.getDirection()), hit.getDirection(), tub)
                || source.pickupBlock(level, pos, state).isEmpty()) {
            return false;
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        source.getPickupSound().ifPresent(sound -> player.playSound(sound, 1.0F, 1.0F));
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        if (stack.is(ModItems.WATER_TUB.get())) {
            tooltip.add(Component.translatable("tooltip.creraces.water_tub", water(stack), CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.is(ModItems.WATER_TUB.get()) && water(stack) < CAPACITY;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * water(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }
}
