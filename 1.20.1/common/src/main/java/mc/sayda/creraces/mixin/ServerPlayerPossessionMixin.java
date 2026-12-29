package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.engine.Possession;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sneaking normally ends spectating, but shouldn't end a possession. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerPossessionMixin {
    @WrapOperation(method = "tick()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;wantsToStopRiding()Z"))
    private boolean creraces$keepLookingOut(ServerPlayer player, Operation<Boolean> original) {
        return !Possession.isPossessing(player) && original.call(player);
    }
}
