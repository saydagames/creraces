package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hides the water and fire overlays for races that can see in water or lava (waterVision,
 * lavaVision, and unaffectedByWater or unaffectedByLava). See FogRendererMixin for the fog.
 */
@Mixin(ScreenEffectRenderer.class)
public class LiquidOverlayMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    // Checked before each of the overlays, on both loaders
    @ModifyExpressionValue(method = "renderScreenEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z"))
    private boolean creraces$suppressLiquidOverlay(boolean spectator) {
        Player player = minecraft.player;
        if (spectator || player == null) {
            return spectator;
        }

        Race.Passives passives = RacePassives.of(player);
        boolean inWater = player.isEyeInFluid(FluidTags.WATER);
        boolean inLava = player.isEyeInFluid(FluidTags.LAVA);
        return inWater && (passives.waterVision() || passives.unaffectedByWater())
                || inLava && (passives.lavaVision() || passives.unaffectedByLava());
    }
}
