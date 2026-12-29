package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.GrindstoneTrait;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// creraces:grindstone
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
    @Shadow
    @Final
    private Container resultSlots;
    @Shadow
    @Final
    Container repairSlots;

    @Unique
    @Nullable
    private Player creraces$user;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void creraces$noteUser(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        creraces$user = inventory.player;
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void creraces$raceResult(CallbackInfo ci) {
        if (creraces$user == null) {
            return;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(creraces$user)) {
            if (trait instanceof GrindstoneTrait grindstone
                    && grindstone.matches(creraces$user, repairSlots.getItem(0), repairSlots.getItem(1))) {
                resultSlots.setItem(0, grindstone.result());
                return;
            }
        }
    }
}
