package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.PossessionClient;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uses the spirit's keys for a possessed player. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputPossessionMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void creraces$spiritsKeys(CallbackInfo ci) {
        PossessionClient.overrideInput((ClientInput) (Object) this);
    }
}
