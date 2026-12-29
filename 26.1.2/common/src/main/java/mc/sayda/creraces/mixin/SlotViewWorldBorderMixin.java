package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Slots count as inside the world border, for beds, pistons and dismounting. Virtual space is past
 * 30,000,000, where nothing real can be.
 */
@Mixin(WorldBorder.class)
public abstract class SlotViewWorldBorderMixin {

    @Inject(method = "isWithinBounds(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$slotsInBounds(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isWithinBounds(Lnet/minecraft/world/phys/AABB;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$slotBoxesInBounds(AABB box, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(box.minX)) {
            cir.setReturnValue(true);
        }
    }
}
