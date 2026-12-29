package mc.sayda.creraces.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.client.PhasingView;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Removes water and lava fog for races that can see in them (LiquidOverlayMixin removes the
 * overlay), and adds black fog inside blocks for creraces:phasing (see PhasingView).
 */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    @Inject(method = "setupFog", at = @At("HEAD"), cancellable = true)
    private static void creraces$clearLiquidFog(
            Camera camera, FogRenderer.FogMode fogMode, float fogDistance,
            boolean thickFog, float partialTick, CallbackInfo ci) {

        if (!(camera.getEntity() instanceof Player player))
            return;

        Race.Passives passives = RacePassives.of(player);
        FogType fogType = camera.getFluidInCamera();
        if ((fogType == FogType.WATER && (passives.waterVision() || passives.unaffectedByWater()))
                || (fogType == FogType.LAVA && (passives.lavaVision() || passives.unaffectedByLava()))) {
            ci.cancel();
        }
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void creraces$phasingFog(
            Camera camera, FogRenderer.FogMode fogMode, float fogDistance,
            boolean thickFog, float partialTick, CallbackInfo ci) {
        float view = PhasingView.fogDistance(camera.getEntity());
        if (view <= 0)
            return;
        boolean sky = fogMode == FogRenderer.FogMode.FOG_SKY;
        RenderSystem.setShaderFogStart(sky ? 0 : view * 0.25F);
        RenderSystem.setShaderFogEnd(sky ? view * 0.8F : view);
    }

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void creraces$blackPhasingFog(Camera camera, float partialTick, ClientLevel level,
            int renderDistance, float darkenWorld, CallbackInfo ci) {
        if (PhasingView.fogDistance(camera.getEntity()) <= 0)
            return;
        fogRed = 0;
        fogGreen = 0;
        fogBlue = 0;
        RenderSystem.clearColor(0, 0, 0, 0);
    }
}
