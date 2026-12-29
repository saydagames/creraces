package mc.sayda.creraces.item;

import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

public class TowelItem extends Item {
    public TowelItem(Properties properties) {
        super(properties.durability(200));
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        // Pulls back like a crossbow, but doesn't show one
        return ItemUseAnimation.CROSSBOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 20;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            var effect = ModMobEffects.SOGGY;
            if (player.hasEffect(effect)) {
                player.removeEffect(effect);
                stack.hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
