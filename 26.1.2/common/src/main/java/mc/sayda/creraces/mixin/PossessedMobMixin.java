package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.Possession;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the AI of a possessed mob. */
@Mixin(Mob.class)
public abstract class PossessedMobMixin {
    @Inject(method = "serverAiStep()V", at = @At("HEAD"), cancellable = true)
    private void creraces$steerWhilePossessed(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (Possession.isPossessed(self)) {
            Possession.steer(self);
            ci.cancel();
        }
    }
}
