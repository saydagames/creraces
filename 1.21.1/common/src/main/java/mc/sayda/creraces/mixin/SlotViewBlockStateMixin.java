package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Real blocks next to mini or large ones, as seen by a slot. Their signal and neighbour updates use
 * the real position, and shape updates from slots are ignored.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class SlotViewBlockStateMixin {

    @Inject(method = "getSignal(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I",
            at = @At("HEAD"), cancellable = true)
    private void creraces$realSignal(BlockGetter getter, BlockPos pos, Direction direction,
            CallbackInfoReturnable<Integer> cir) {
        if (SlotView.isVirtual(pos) && getter instanceof Level level) {
            int largeCell = SlotView.largeCellSignal(level, pos, direction, false);
            BlockPos real = largeCell < 0 ? SlotView.realBlockAt(level, pos) : null;
            if (largeCell >= 0) {
                cir.setReturnValue(largeCell);
            } else if (real != null) {
                cir.setReturnValue(((BlockState) (Object) this).getSignal(level, real, direction));
            }
        }
    }

    @Inject(method = "getDirectSignal(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I",
            at = @At("HEAD"), cancellable = true)
    private void creraces$realDirectSignal(BlockGetter getter, BlockPos pos, Direction direction,
            CallbackInfoReturnable<Integer> cir) {
        if (SlotView.isVirtual(pos) && getter instanceof Level level) {
            int largeCell = SlotView.largeCellSignal(level, pos, direction, true);
            BlockPos real = largeCell < 0 ? SlotView.realBlockAt(level, pos) : null;
            if (largeCell >= 0) {
                cir.setReturnValue(largeCell);
            } else if (real != null) {
                cir.setReturnValue(((BlockState) (Object) this).getDirectSignal(level, real, direction));
            }
        }
    }

    @Inject(method = "handleNeighborChanged(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/BlockPos;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$realNeighbourChanged(Level level, BlockPos pos, Block block, BlockPos from, boolean moving,
            CallbackInfo ci) {
        if (SlotView.isVirtual(pos) && SlotView.relayNeighbourUpdate(level, pos, from)) {
            ci.cancel();
        }
    }

    @Inject(method = "updateShape(Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$realShapeStays(Direction direction, BlockState neighbour, LevelAccessor accessor,
            BlockPos pos, BlockPos neighbourPos, CallbackInfoReturnable<BlockState> cir) {
        if (SlotView.isVirtual(pos) && accessor instanceof Level level && SlotView.realBlockAt(level, pos) != null) {
            cir.setReturnValue((BlockState) (Object) this);
        }
    }
}
