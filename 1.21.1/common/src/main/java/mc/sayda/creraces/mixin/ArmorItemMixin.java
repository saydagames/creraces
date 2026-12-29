package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.ArmorRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Stops right-clicking armor the race can't wear (see ArmorRules)
@Mixin(ArmorItem.class)
public abstract class ArmorItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void creraces$refuseForbiddenArmor(Level level, Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (!ArmorRules.canWear(player, stack, ((ArmorItem) (Object) this).getEquipmentSlot())) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
        }
    }
}
