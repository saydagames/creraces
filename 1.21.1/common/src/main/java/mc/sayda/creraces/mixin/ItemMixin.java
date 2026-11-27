package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.ItemUses;
import mc.sayda.creraces.engine.traits.ItemInteractionTrait;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a race hold an item in use like food before an item_interaction trait runs, whatever the
 * item normally does; see ItemUses. Items with a use of their own, such as bows, override these
 * methods and keep it.
 */
@Mixin(Item.class)
public abstract class ItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void creraces$holdInUse(Level level, Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (ItemUses.begin(player, hand)) {
            cir.setReturnValue(InteractionResultHolder.consume(player.getItemInHand(hand)));
        }
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void creraces$useTime(ItemStack stack, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        ItemInteractionTrait use = ItemUses.of(stack);
        if (use != null) {
            cir.setReturnValue(use.useTime());
        }
    }

    @Inject(method = "getUseAnimation", at = @At("HEAD"), cancellable = true)
    private void creraces$useAnimation(ItemStack stack, CallbackInfoReturnable<UseAnim> cir) {
        ItemInteractionTrait use = ItemUses.of(stack);
        if (use != null) {
            cir.setReturnValue(use.animation());
        }
    }

    @Inject(method = "onUseTick", at = @At("HEAD"))
    private void creraces$keepInUse(Level level, LivingEntity entity, ItemStack stack, int remaining, CallbackInfo ci) {
        ItemUses.keep(entity, stack);
    }

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void creraces$finishUse(ItemStack stack, Level level, LivingEntity entity,
            CallbackInfoReturnable<ItemStack> cir) {
        ItemStack finished = ItemUses.finish(level, entity, stack);
        if (finished != null) {
            cir.setReturnValue(finished);
        }
    }
}
