package mc.sayda.creraces.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the water and fire overlays for races that can see in water or lava (waterVision,
 * lavaVision, and unaffectedByWater or unaffectedByLava).
 * {@link ScreenEffectRenderer#renderScreenEffect} draws both. See FogRendererMixin for the fog.
 */
@Mixin(ScreenEffectRenderer.class)
public class LiquidOverlayMixin {

    @Inject(method = "renderScreenEffect", at = @At("HEAD"), cancellable = true)
    private static void creraces$suppressLiquidOverlay(Minecraft minecraft, PoseStack poseStack, CallbackInfo ci) {
        Player player = minecraft.player;
        if (player == null)
            return;

        Race.Passives passives = RacePassives.of(player);
        boolean inWater = player.isEyeInFluid(FluidTags.WATER);
        boolean inLava = player.isEyeInFluid(FluidTags.LAVA);
        if ((inWater && (passives.waterVision() || passives.unaffectedByWater()))
                || (inLava && (passives.lavaVision() || passives.unaffectedByLava()))) {
            ci.cancel();
        }
    }
}
