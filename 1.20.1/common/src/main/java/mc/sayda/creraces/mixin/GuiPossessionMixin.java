package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.PossessionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shows the spirit's own hotbar and bars while possessing, with the body's health in place of a
 * mount's. The HUD would follow the camera otherwise.
 */
@Mixin(Gui.class)
public abstract class GuiPossessionMixin {
    @Inject(method = "getCameraPlayer()Lnet/minecraft/world/entity/player/Player;", at = @At("HEAD"),
            cancellable = true)
    private void creraces$spiritsOwnHud(CallbackInfoReturnable<Player> cir) {
        if (PossessionClient.localHost() != null) {
            cir.setReturnValue(Minecraft.getInstance().player);
        }
    }

    @Inject(method = "getPlayerVehicleWithHealth()Lnet/minecraft/world/entity/LivingEntity;", at = @At("HEAD"),
            cancellable = true)
    private void creraces$bodysHealth(CallbackInfoReturnable<LivingEntity> cir) {
        LivingEntity host = PossessionClient.localHost();
        if (host != null) {
            cir.setReturnValue(host);
        }
    }
}
