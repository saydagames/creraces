package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.LargeLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Updates the light of large blocks when a block in its way changes (see LargeLight). */
@Mixin(LevelChunk.class)
public abstract class LargeLightChunkMixin {
    @Shadow
    public abstract Level getLevel();

    @Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("RETURN"))
    private void creraces$largeLightInTheWay(BlockPos pos, BlockState state, boolean moved,
            CallbackInfoReturnable<BlockState> cir) {
        BlockState before = cir.getReturnValue();
        if (before != null) {
            LargeLight.blockChanged(getLevel(), pos, before, state);
        }
    }
}
