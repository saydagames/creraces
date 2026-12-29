package mc.sayda.creraces.item;

import mc.sayda.creraces.entity.SlingshotStoneEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * The slingshot from Classic. Shoots stone buttons for little damage and some knockback, with a
 * cooldown after each shot.
 */
public class SlingshotItem extends Item {
    private static final int COOLDOWN = 60;
    private static final float SHOT_SPEED = 4.0f;

    public SlingshotItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack slingshot = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild && findAmmo(player).isEmpty()) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack slingshot, Level level, LivingEntity user, int timeLeft) {
        if (level.isClientSide() || !(user instanceof Player player)) {
            return false;
        }
        ItemStack ammo = findAmmo(player);
        boolean creative = player.getAbilities().instabuild;
        if (!creative && ammo.isEmpty()) {
            return false;
        }
        SlingshotStoneEntity stone = new SlingshotStoneEntity(level, player);
        stone.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, SHOT_SPEED, 0.0f);
        level.addFreshEntity(stone);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.STONE_FALL,
                SoundSource.PLAYERS, 1.0f, 1.2f + level.getRandom().nextFloat() * 0.3f);
        if (!creative) {
            ammo.shrink(1);
            slingshot.hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
        }
        player.getCooldowns().addCooldown(slingshot, COOLDOWN);
        return true;
    }

    /** A stone button from either hand, then the inventory. */
    public static ItemStack findAmmo(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(Items.STONE_BUTTON)) {
                return player.getItemInHand(hand);
            }
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(Items.STONE_BUTTON)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.creraces.slingshot").withStyle(ChatFormatting.GRAY));
    }
}
