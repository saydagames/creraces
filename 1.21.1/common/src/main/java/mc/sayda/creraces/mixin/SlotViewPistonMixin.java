package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pistons in slots can't move real blocks. See SlotViewWorldBorderMixin for the world border. */
@Mixin(PistonBaseBlock.class)
public abstract class SlotViewPistonMixin {

    @Inject(method = "isPushable(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;ZLnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$realBlocksStay(BlockState state, Level level, BlockPos pos, Direction direction,
            boolean allowDestroy, Direction pistonFacing, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos) && SlotView.realBlockAt(level, pos) != null) {
            cir.setReturnValue(false);
        }
    }
}
