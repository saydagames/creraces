package mc.sayda.creraces.mixin;

import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.registry.ModGameRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Clients need to know spirit_flame_visible
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerGameRuleMixin {

    @Inject(method = "onGameRuleChanged", at = @At("HEAD"))
    private void creraces$syncSpiritFlameRule(GameRule<?> rule, Object value, CallbackInfo ci) {
        if (rule == ModGameRules.SPIRIT_FLAME_VISIBLE.get()) {
            BoundaryHandler.broadcastSpiritFlameGamerule((Boolean) value);
        }
    }
}
