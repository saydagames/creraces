package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.client.PhasingView;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Removes water and lava fog for races that can see in them (LiquidOverlayMixin removes the
 * overlay), and adds black fog inside blocks for creraces:phasing (see PhasingView).
 */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @ModifyReturnValue(method = "getFogType", at = @At("RETURN"))
    private FogType creraces$clearLiquidFog(FogType fogType, Camera camera) {
        if (!(camera.entity() instanceof Player player)) {
            return fogType;
        }
        Race.Passives passives = RacePassives.of(player);
        if ((fogType == FogType.WATER && (passives.waterVision() || passives.unaffectedByWater()))
                || (fogType == FogType.LAVA && (passives.lavaVision() || passives.unaffectedByLava()))) {
            return FogType.ATMOSPHERIC;
        }
        return fogType;
    }

    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData creraces$phasingFog(FogData fog, Camera camera, int renderDistance, DeltaTracker deltaTracker,
            float darkenWorld, ClientLevel level) {
        float view = PhasingView.fogDistance(camera.entity());
        if (view > 0) {
            fog.environmentalStart = view * 0.25F;
            fog.environmentalEnd = view;
            fog.skyEnd = view * 0.8F;
            fog.cloudEnd = view * 0.8F;
            fog.color.set(0, 0, 0, 1);
        }
        return fog;
    }
}
