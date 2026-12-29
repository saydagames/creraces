package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pistons in slots don't move entities, which would go a whole block. */
@Mixin(PistonMovingBlockEntity.class)
public abstract class SlotViewMovingPistonMixin {

    @Inject(method = "moveCollidedEntities(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;FLnet/minecraft/world/level/block/piston/PistonMovingBlockEntity;)V",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$slotPushesNoEntities(Level level, BlockPos pos, float progress,
            PistonMovingBlockEntity piston, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "moveStuckEntities(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;FLnet/minecraft/world/level/block/piston/PistonMovingBlockEntity;)V",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$slotCarriesNoEntities(Level level, BlockPos pos, float progress,
            PistonMovingBlockEntity piston, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
        }
    }
}
