package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.ArmorRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Stops armor the race can't wear in the inventory (see ArmorRules). ArmorSlot is package-private, hence the name
@Mixin(targets = "net.minecraft.world.inventory.ArmorSlot")
public abstract class ArmorSlotMixin {
    @Shadow
    @Final
    private LivingEntity owner;
    @Shadow
    @Final
    private EquipmentSlot slot;

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void creraces$refuseForbiddenArmor(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (owner instanceof Player player && !ArmorRules.canWear(player, stack, slot)) {
            cir.setReturnValue(false);
        }
    }
}
