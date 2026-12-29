package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.client.BlockRenderRules;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// creraces:block_render (see BlockRenderRules)
@Mixin(RenderSectionRegion.class)
public abstract class RenderSectionRegionMixin {

    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState creraces$shownBlock(BlockState state) {
        return BlockRenderRules.active() ? BlockRenderRules.shown(state) : state;
    }

    // Fluids come from their block
    @ModifyReturnValue(method = "getFluidState", at = @At("RETURN"))
    private FluidState creraces$shownFluid(FluidState fluid, BlockPos pos) {
        return BlockRenderRules.active()
                ? ((RenderSectionRegion) (Object) this).getBlockState(pos).getFluidState() : fluid;
    }
}
