package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.ShaderView;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla resets the shader when the camera changes, ShaderView adds it again next tick
@Mixin(GameRenderer.class)
public abstract class GameRendererShaderMixin {

    @Inject(method = "checkEntityPostEffect", at = @At("TAIL"))
    private void creraces$reapplyShader(Entity camera, CallbackInfo ci) {
        ShaderView.forget();
    }
}
