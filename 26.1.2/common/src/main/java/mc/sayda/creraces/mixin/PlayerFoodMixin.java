package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RacePassives;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Applies exhaustion_multiplier. */
@Mixin(Player.class)
public abstract class PlayerFoodMixin {

    // Only the server uses exhaustion
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float creraces$scaleExhaustion(float exhaustion) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide()) {
            return exhaustion;
        }
        double multiplier = RacePassives.of(player).exhaustionMultiplier().evaluate(player);
        return (float) (exhaustion * Math.max(0, multiplier));
    }
}
