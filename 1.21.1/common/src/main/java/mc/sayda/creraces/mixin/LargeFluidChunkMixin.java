package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes the fluid in large blocks visible to everything that looks for one: swimming, the camera,
 * buckets, boats and pathfinding.
 */
@Mixin(LevelChunk.class)
public abstract class LargeFluidChunkMixin {

    // Vanilla only reads the block's fluid here as well
    @WrapOperation(method = "getFluidState(III)Lnet/minecraft/world/level/material/FluidState;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;getFluidState(III)Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState creraces$largeBlockFluid(LevelChunkSection section, int x, int y, int z,
            Operation<FluidState> original, @Local(argsOnly = true, ordinal = 0) int worldX,
            @Local(argsOnly = true, ordinal = 1) int worldY, @Local(argsOnly = true, ordinal = 2) int worldZ) {
        BlockState state = section.getBlockState(x, y, z);
        return state.getBlock() instanceof LargeBlock
                ? LargeBuild.fluidIn((LevelChunk) (Object) this, new BlockPos(worldX, worldY, worldZ))
                : state.getFluidState();
    }
}
