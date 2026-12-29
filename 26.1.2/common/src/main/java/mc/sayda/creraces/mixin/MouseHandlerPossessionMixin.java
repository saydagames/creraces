package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import mc.sayda.creraces.client.PossessionClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Possessed players can't turn. The mouse movement still has to be used up, or it would all apply afterwards. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerPossessionMixin {
    @WrapWithCondition(method = "turnPlayer(D)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private boolean creraces$lookWithSpirit(LocalPlayer player, double yaw, double pitch) {
        return !PossessionClient.isLocalPossessed();
    }
}
