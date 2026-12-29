package mc.sayda.creraces.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.client.PhasingView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// No block overlay while phasing (see PhasingView)
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {

    @Inject(method = "renderTex", at = @At("HEAD"), cancellable = true)
    private static void creraces$hidePhasedBlock(TextureAtlasSprite sprite, PoseStack poseStack,
            MultiBufferSource bufferSource, CallbackInfo ci) {
        if (PhasingView.insidePhasedBlock(Minecraft.getInstance().player)) {
            ci.cancel();
        }
    }
}
