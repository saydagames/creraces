package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * creraces:fov_multiplier. Vanilla uses Mth.lerp for the FOV Effects setting, NeoForge replaces
 * that with its event. Only one of the two exists, hence the group.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerFovMixin {

    @Group(name = "creraces$fovMultiplier", min = 1, max = 1)
    @ModifyArg(method = "getFieldOfViewModifier",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"),
            index = 2)
    private float creraces$fovMultiplier(float fov) {
        return multiplied(fov);
    }

    @Group(name = "creraces$fovMultiplier", min = 1, max = 1)
    @ModifyArg(method = "getFieldOfViewModifier", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;getFieldOfViewModifier(Lnet/minecraft/world/entity/player/Player;FF)F", remap = false), index = 1)
    private float creraces$fovMultiplierHooked(float fov) {
        return multiplied(fov);
    }

    private float multiplied(float fov) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        return fov * (float) Math.max(0, RacePassives.of(player).fovMultiplier().evaluate(player));
    }
}
