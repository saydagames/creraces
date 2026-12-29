package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.ArmorRules;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Stops right-clicking armor the race can't wear (see ArmorRules)
@Mixin(Equippable.class)
public abstract class EquippableMixin {

    @Inject(method = "swapWithEquipmentSlot", at = @At("HEAD"), cancellable = true)
    private void creraces$refuseForbiddenArmor(ItemStack inHand, Player player,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (!ArmorRules.canWear(player, inHand, ((Equippable) (Object) this).slot())) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
