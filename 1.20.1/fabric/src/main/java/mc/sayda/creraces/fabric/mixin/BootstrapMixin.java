package mc.sayda.creraces.fabric.mixin;

import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.worldgen.ModWorldgen;
import net.minecraft.server.Bootstrap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bootstrap.class)
public class BootstrapMixin {
    @Inject(method = "bootStrap", at = @At("RETURN"))
    private static void creraces$bootStrap(CallbackInfo ci) {
        // Before the player's default attributes are created. Calling it again in CreRaces.init() does nothing
        ModAttributes.init();

        // Before the registries are frozen
        ModWorldgen.registerCodecs();
    }
}
