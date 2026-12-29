package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.ArmorRules;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops armor the race can't wear in the inventory (see ArmorRules). There is no ArmorSlot in
 * 1.20.1, only an anonymous class that takes items for its own slot.
 */
@Mixin(targets = "net.minecraft.world.inventory.InventoryMenu$1")
public abstract class ArmorSlotMixin extends Slot {
    private ArmorSlotMixin(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void creraces$refuseForbiddenArmor(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (container instanceof Inventory inventory && !ArmorRules.canWear(inventory.player, stack)) {
            cir.setReturnValue(false);
        }
    }
}
