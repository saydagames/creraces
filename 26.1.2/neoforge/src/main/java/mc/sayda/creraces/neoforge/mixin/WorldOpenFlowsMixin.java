package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.neoforge.migration.LegacyWorldLoadGate;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** See LegacyWorldLoadGate. */
@Mixin(WorldOpenFlows.class)
public class WorldOpenFlowsMixin {

    @Inject(method = "openWorld", at = @At("HEAD"), cancellable = true)
    private void creraces$interceptOpenWorld(String levelId, Runnable onFail, CallbackInfo ci) {
        if (LegacyWorldLoadGate.interceptOpenWorld(levelId, onFail)) {
            ci.cancel();
        }
    }
}
