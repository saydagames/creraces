package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.Possession;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A possessed mob is moved by the spirit's client, like a ridden horse. */
@Mixin(Entity.class)
public abstract class PossessedBodyControlMixin {
    @Inject(method = "isLocalInstanceAuthoritative()Z", at = @At("HEAD"), cancellable = true)
    private void creraces$movedBySpirit(CallbackInfoReturnable<Boolean> cir) {
        Boolean here = Possession.movedHere((Entity) (Object) this);
        if (here != null) {
            cir.setReturnValue(here);
        }
    }
}
