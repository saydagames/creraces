package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.ChalkInput;
import mc.sayda.creraces.client.GestureInput;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clicks for gestures and chalk, before they reach the held item. Right-click draws, left-click
 * removes candles or chalk without breaking the block below.
 */
@Mixin(Minecraft.class)
public abstract class GestureUseMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void creraces$drawInstead(CallbackInfo ci) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (GestureInput.isDrawing() || GestureInput.wouldStart(minecraft) || ChalkInput.onUse(minecraft)) {
            ci.cancel();
        }
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void creraces$eraseInstead(CallbackInfoReturnable<Boolean> cir) {
        if (ChalkInput.onAttack((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void creraces$keepFloor(boolean leftClick, CallbackInfo ci) {
        if (leftClick && ChalkInput.holdsAttack()) {
            ci.cancel();
        }
    }
}
