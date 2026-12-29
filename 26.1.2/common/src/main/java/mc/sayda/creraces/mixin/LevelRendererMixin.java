package mc.sayda.creraces.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.client.ChalkGuide;
import mc.sayda.creraces.client.ChalkInput;
import mc.sayda.creraces.client.GestureInput;
import mc.sayda.creraces.client.render.BeamRenderer;
import mc.sayda.creraces.client.render.LightRebuilds;
import mc.sayda.creraces.client.render.TetherRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws beams, tethers and chalk previews after block entities, for depth, fog and translucency.
 * Also updates light for mini and large blocks (LightRebuilds).
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "extractLevel(Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/Camera;F)V",
            at = @At("HEAD"))
    private void creraces$rebuildForLight(DeltaTracker deltaTracker, Camera camera, float partialTick,
            CallbackInfo ci) {
        LightRebuilds.frameStarted(camera.position());
    }

    @Inject(method = "submitBlockEntities", at = @At("TAIL"))
    private void creraces$submitOverlays(PoseStack poseStack, LevelRenderState levelRenderState,
            SubmitNodeStorage collector, CallbackInfo ci) {
        if (this.minecraft.level != null) {
            CameraRenderState camera = levelRenderState.cameraRenderState;
            float partialTick = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            BeamRenderer.submit(poseStack, collector, camera, partialTick, this.minecraft.level);
            TetherRenderer.submit(poseStack, collector, camera, partialTick, this.minecraft.level);
            ChalkInput.submit(poseStack, collector, camera);
            ChalkGuide.submit(poseStack, collector, camera);
            GestureInput.follow(this.minecraft);
        }
    }
}
