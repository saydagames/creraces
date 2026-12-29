package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.client.ChalkGuide;
import mc.sayda.creraces.client.ChalkInput;
import mc.sayda.creraces.client.GestureInput;
import mc.sayda.creraces.client.PhasingView;
import mc.sayda.creraces.client.render.BeamRenderer;
import mc.sayda.creraces.client.render.LightRebuilds;
import mc.sayda.creraces.client.render.SpiritRealmRenderer;
import mc.sayda.creraces.client.render.TetherRenderer;
import mc.sayda.creraces.client.render.WaypointRenderer;
import mc.sayda.creraces.engine.WorldState;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The spirit realm's sky, the overworld's spirit moon, our own world renderers, and light updates
 * for mini and large blocks (LightRebuilds).
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Unique
    private PoseStack creraces$currentPoseStack;
    @Unique
    private float creraces$currentDelta;
    // True after the sun's or moon's texture was skipped, to replace its draw call too
    @Unique
    private boolean creraces$moonPass;
    @Unique
    private boolean creraces$sunPass;

    @Inject(method = "renderSky", at = @At("HEAD"))
    private void creraces$storeLocals(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick,
            Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        // Same matrix as in vanilla's renderSky, which doesn't get a PoseStack in 1.21
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(frustumMatrix);
        this.creraces$currentPoseStack = poseStack;
        this.creraces$currentDelta = partialTick;
        this.creraces$moonPass = false;
        this.creraces$sunPass = false;
    }

    // Wrapped, not redirected, to work with other mods
    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V"))
    private void creraces$overrideCelestialTexture(int unit, ResourceLocation location, Operation<Void> original) {
        if (creraces$viewerInSpiritRealm()) {
            // creraces$hijackCelestialDraw draws ours instead
            if (location.getPath().contains("moon")) {
                this.creraces$moonPass = true;
                return;
            }
            if (location.getPath().contains("sun")) {
                this.creraces$sunPass = true;
                return;
            }
        } else if (location.getPath().contains("moon") && WorldState.isSpiritMoon(this.minecraft.level)) {
            original.call(unit, SpiritRealmRenderer.SPIRIT_MOON_ATLAS);
            return;
        }
        original.call(unit, location);
    }

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"))
    private void creraces$hijackCelestialDraw(MeshData buffer, Operation<Void> original) {
        if (this.creraces$moonPass) {
            this.creraces$moonPass = false;
            buffer.close();
            SpiritRealmRenderer.renderSecondMoon(this.creraces$currentPoseStack, this.creraces$currentDelta, false);
            return;
        }
        if (this.creraces$sunPass) {
            this.creraces$sunPass = false;
            buffer.close();
            SpiritRealmRenderer.renderSecondMoon(this.creraces$currentPoseStack, this.creraces$currentDelta, true);
            return;
        }
        original.call(buffer);
    }

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 creraces$spiritSkyColor(ClientLevel level, Vec3 pos, float partialTick, Operation<Vec3> original) {
        return creraces$viewerInSpiritRealm() ? Vec3.ZERO : original.call(level, pos, partialTick);
    }

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"))
    private float creraces$spiritStarBrightness(ClientLevel level, float partialTick, Operation<Float> original) {
        return creraces$viewerInSpiritRealm() ? 1.0f : original.call(level, partialTick);
    }

    @Unique
    private boolean creraces$viewerInSpiritRealm() {
        return this.minecraft.player != null
                && DataUtils.getVariables(this.minecraft.player).map(vars -> vars.isInSpiritRealm()).orElse(false);
    }

    // Update some of the blocks waiting for light
    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At("HEAD"))
    private void creraces$rebuildForLight(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix,
            Matrix4f projectionMatrix, CallbackInfo ci) {
        LightRebuilds.frameStarted(camera.getPosition());
    }

    /** After the entities and before the first endLastBatch, for depth, fog and translucency. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endLastBatch()V", ordinal = 0))
    private void creraces$renderBeams(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix,
            Matrix4f projectionMatrix, CallbackInfo ci) {
        if (this.minecraft.level != null) {
            // Identity, as the camera's rotation is already in RenderSystem's matrix
            PoseStack poseStack = new PoseStack();
            float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
            BeamRenderer.render(poseStack, this.renderBuffers.bufferSource(), camera, partialTick,
                    this.minecraft.level);
            TetherRenderer.render(poseStack, this.renderBuffers.bufferSource(), camera, partialTick,
                    this.minecraft.level);
            ChalkInput.render(poseStack, this.renderBuffers.bufferSource(), camera);
            ChalkGuide.render(poseStack, this.renderBuffers.bufferSource(), camera);
            GestureInput.follow(this.minecraft);
        }
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void creraces$captureMatrices(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix,
            Matrix4f projectionMatrix, CallbackInfo ci) {
        // Saved for the waypoints on the HUD
        WaypointRenderer.captureMatrices(frustumMatrix, projectionMatrix);
    }

    // Hides the sky while phasing, like blindness does
    @Inject(method = "doesMobEffectBlockSky", at = @At("HEAD"), cancellable = true)
    private void creraces$hideSkyInPhasingFog(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        if (PhasingView.fogDistance(camera.getEntity()) > 0) {
            cir.setReturnValue(true);
        }
    }
}
