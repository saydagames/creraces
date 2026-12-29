package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.ArmorRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Stops dispensers from putting on armor the race can't wear (see ArmorRules)
@Mixin(LivingEntity.class)
public abstract class LivingEntityArmorMixin {

    @Inject(method = "canEquipWithDispenser", at = @At("HEAD"), cancellable = true)
    private void creraces$refuseForbiddenArmor(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && !ArmorRules.canWear(player, stack)) {
            cir.setReturnValue(false);
        }
    }
}
