package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.client.render.BeamRenderer;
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

/**
 * Spirit realm sky (black sky, permanent stars, SpiritRealmRenderer's moons in place of the vanilla
 * sun and moon), the overworld spirit moon texture, and the world-space overlay renderers.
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
    // Set when the texture redirect swallows the sun/moon texture, so the next draw is replaced too.
    @Unique
    private boolean creraces$moonPass;
    @Unique
    private boolean creraces$sunPass;

    @Inject(method = "renderSky", at = @At("HEAD"))
    private void creraces$storeLocals(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick,
            Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        // 1.21 stopped handing renderSky a PoseStack and builds one from the frustum matrix itself.
        // Mirror that so the celestial redirects below draw against the same transform as vanilla.
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(frustumMatrix);
        this.creraces$currentPoseStack = poseStack;
        this.creraces$currentDelta = partialTick;
        this.creraces$moonPass = false;
        this.creraces$sunPass = false;
    }

    // The sky hooks wrap vanilla's calls rather than replace them, so other mods hooking the same calls still work.
    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V"))
    private void creraces$overrideCelestialTexture(int unit, ResourceLocation location, Operation<Void> original) {
        if (creraces$viewerInSpiritRealm()) {
            // Skip vanilla's sun and moon; creraces$hijackCelestialDraw draws ours instead.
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

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"))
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

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"))
    private float creraces$spiritStarBrightness(ClientLevel level, float partialTick, Operation<Float> original) {
        return creraces$viewerInSpiritRealm() ? 1.0f : original.call(level, partialTick);
    }

    @Unique
    private boolean creraces$viewerInSpiritRealm() {
        return this.minecraft.player != null
                && DataUtils.getVariables(this.minecraft.player).map(vars -> vars.isInSpiritRealm()).orElse(false);
    }

    /**
     * Beams and tethers go in right after entities, before the first endLastBatch flushes them, so
     * they share the world's buffers and get its depth test, fog and translucency.
     */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endLastBatch()V", ordinal = 0))
    private void creraces$renderBeams(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix,
            Matrix4f projectionMatrix, CallbackInfo ci) {
        if (this.minecraft.level != null) {
            // Entities here draw with an identity pose: the camera rotation is on RenderSystem's model-view stack.
            PoseStack poseStack = new PoseStack();
            float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
            BeamRenderer.render(poseStack, this.renderBuffers.bufferSource(), camera, partialTick, this.minecraft.level);
            TetherRenderer.render(poseStack, this.renderBuffers.bufferSource(), camera, partialTick, this.minecraft.level);
        }
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void creraces$captureMatrices(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix,
            Matrix4f projectionMatrix, CallbackInfo ci) {
        // frustumMatrix is the world-to-view transform here; stash it for this frame's waypoint HUD pass.
        WaypointRenderer.captureMatrices(frustumMatrix, projectionMatrix);
    }
}
