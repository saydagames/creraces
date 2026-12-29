package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fluids go around blocks in slots with mini_block_water_resistant on. Slabs and stairs can still be waterlogged. */
@Mixin(FlowingFluid.class)
public abstract class SlotViewFluidMixin {

    // All checks for flowing go through here
    @Inject(method = "canHoldSpecificFluid(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/Fluid;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$slotsResistFlow(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid,
            CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos) && CreRacesConfig.MINI_BLOCK_WATER_RESISTANT.get() && !state.isAir()
                && !(state.getBlock() instanceof LiquidBlock) && !(state.getBlock() instanceof LiquidBlockContainer)) {
            cir.setReturnValue(false);
        }
    }
}
