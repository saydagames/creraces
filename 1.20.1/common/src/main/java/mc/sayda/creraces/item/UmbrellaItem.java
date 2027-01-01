package mc.sayda.creraces.item;

import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Arrays;
import java.util.List;

/**
 * Protects its holder from rain and sunlight, for soggy wings, burning undead and the
 * exposed_to_rain and in_sunlight conditions. Can be dyed like leather armour.
 * A mini holding one floats down slowly.
 */
public class UmbrellaItem extends Item implements DyeableLeatherItem {
    /** Gray wool, like in Classic. */
    public static final int DEFAULT_COLOR = 0x474F52;
    /** Short, so floating stops soon after the umbrella is put away. */
    private static final int FLOAT_TICKS = 5;
    /** How close to its end the float is renewed, early enough that it never runs out while held. */
    private static final int RENEW_TICKS = 2;

    public UmbrellaItem(Properties properties) {
        super(properties);
    }

    /** Whether the entity holds an umbrella. */
    public static boolean shelters(LivingEntity entity) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (entity.getItemInHand(hand).getItem() instanceof UmbrellaItem) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof Player player && RaceUtils.isMini(player)
                && (player.getMainHandItem() == stack || player.getOffhandItem() == stack)) {
            // Only an ending one is renewed, so a potion's longer Slow Falling keeps its icon and particles
            MobEffectInstance floating = player.getEffect(MobEffects.SLOW_FALLING);
            if (floating == null || floating.endsWithin(RENEW_TICKS)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FLOAT_TICKS, 0, true, false, false));
            }
        }
    }

    @Override
    public int getColor(ItemStack stack) {
        CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, CompoundTag.TAG_ANY_NUMERIC)
                ? display.getInt(TAG_COLOR)
                : DEFAULT_COLOR;
    }

    /** Gray is the default, so it isn't saved. */
    public ItemStack inColor(DyeColor dye) {
        ItemStack umbrella = new ItemStack(this);
        return dye == DyeColor.GRAY ? umbrella : DyeableLeatherItem.dyeArmor(umbrella, List.of(DyeItem.byColor(dye)));
    }

    /** For the creative menu. */
    public List<ItemStack> colorVariants() {
        return Arrays.stream(DyeColor.values()).map(this::inColor).toList();
    }
}
