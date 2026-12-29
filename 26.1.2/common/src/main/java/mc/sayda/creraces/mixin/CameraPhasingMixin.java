package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.PhasingView;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hides the sky while phasing, like blindness does
@Mixin(Camera.class)
public abstract class CameraPhasingMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void creraces$hideSkyInPhasingFog(CameraRenderState cameraState, float cameraEntityPartialTicks,
            CallbackInfo ci) {
        if (PhasingView.fogDistance(((Camera) (Object) this).entity()) > 0) {
            cameraState.entityRenderState.doesMobEffectBlockSky = true;
        }
    }
}
