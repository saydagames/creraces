package mc.sayda.creraces.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    /** Adds a post-processing shader, like when spectating a creeper. */
    @Invoker("loadEffect")
    void creraces$loadEffect(ResourceLocation shader);
}
