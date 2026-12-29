package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Removes the whole large block when any of its blocks is replaced. Before the block entity at the
 * corner is gone, since only that one can remove the rest.
 */
@Mixin(LevelChunk.class)
public abstract class LargeBlockRemovalMixin {
    @Shadow
    public abstract Level getLevel();

    // hasBlockEntity() is only called if the block changed
    @WrapOperation(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z",
                    ordinal = 0))
    private boolean creraces$removeWholeLargeBlock(BlockState old, Operation<Boolean> original,
            @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) BlockState replacement) {
        if (old.getBlock() instanceof LargeBlock && !getLevel().isClientSide()
                && getLevel().getBlockEntity(LargeBuild.cornerOf(pos)) instanceof LargeBlockEntity large) {
            large.replacedAt(replacement);
        }
        return original.call(old);
    }
}
