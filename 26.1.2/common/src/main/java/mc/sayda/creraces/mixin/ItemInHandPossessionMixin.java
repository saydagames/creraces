package mc.sayda.creraces.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.client.PossessionClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the spirit's hand and item in first person while possessing. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandPossessionMixin {
    @Inject(method = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/player/LocalPlayer;I)V", at = @At("HEAD"), cancellable = true)
    private void creraces$noHandInABody(float partialTick, PoseStack poseStack, SubmitNodeCollector collector,
            LocalPlayer player, int light, CallbackInfo ci) {
        if (PossessionClient.hidesHand()) {
            ci.cancel();
        }
    }
}
