package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.MiniFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shows fog when the camera is in slot fluids, which vanilla doesn't see. */
@Mixin(Camera.class)
public abstract class CameraMiniFluidsMixin {

    @Inject(method = "getFluidInCamera()Lnet/minecraft/world/level/material/FogType;", at = @At("RETURN"),
            cancellable = true)
    private void creraces$slotFluidFog(CallbackInfoReturnable<FogType> cir) {
        Camera camera = (Camera) (Object) this;
        Level level = Minecraft.getInstance().level;
        if (cir.getReturnValue() != FogType.NONE || level == null || !camera.isInitialized()) {
            return;
        }
        FluidState fluid = MiniFluids.fluidAt(level, camera.getPosition());
        if (fluid.is(FluidTags.WATER)) {
            cir.setReturnValue(FogType.WATER);
        } else if (fluid.is(FluidTags.LAVA)) {
            cir.setReturnValue(FogType.LAVA);
        }
    }
}
