package mc.sayda.creraces.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    /** Adds a post effect, like when spectating a creeper. */
    @Invoker("setPostEffect")
    void creraces$setPostEffect(Identifier id);

    /** The tilt from damage and dying. */
    @Invoker("bobHurt")
    void creraces$bobHurt(CameraRenderState camera, PoseStack poseStack);

    /** View bobbing. */
    @Invoker("bobView")
    void creraces$bobView(CameraRenderState camera, PoseStack poseStack);
}
