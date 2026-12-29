package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.ItemOnItemTrait;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// creraces:item_on_item, in the same place as bundles
@Mixin(AbstractContainerMenu.class)
public abstract class ContainerItemOnItemMixin {

    @Inject(method = "tryItemClickBehaviourOverride", at = @At("HEAD"), cancellable = true)
    private void creraces$itemOnItem(Player player, ClickAction action, Slot slot, ItemStack target, ItemStack carried,
            CallbackInfoReturnable<Boolean> cir) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof ItemOnItemTrait itemOnItem && itemOnItem.matches(player, action, carried, target)) {
                itemOnItem.use(player, carried, target);
                slot.setChanged();
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
