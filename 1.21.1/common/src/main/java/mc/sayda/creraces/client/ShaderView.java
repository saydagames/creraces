package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.ShaderTrait;
import mc.sayda.creraces.mixin.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Objects;

/** Applies the first active creraces:shader trait of the player. */
public final class ShaderView {
    @Nullable
    private static ResourceLocation applied;

    private ShaderView() {
    }

    public static void tick(Minecraft minecraft) {
        ResourceLocation wanted = null;
        if (minecraft.player != null) {
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(minecraft.player)) {
                if (trait instanceof ShaderTrait shader && shader.holds(minecraft.player)) {
                    wanted = shader.shader();
                    break;
                }
            }
        }
        if (Objects.equals(wanted, applied)) {
            return;
        }
        if (wanted != null) {
            ((GameRendererAccessor) minecraft.gameRenderer).creraces$loadEffect(wanted);
        } else {
            minecraft.gameRenderer.shutdownEffect();
        }
        applied = wanted;
    }

    /** Vanilla replaced the shader, for example when spectating a creeper. Ours is applied again next tick. */
    public static void forget() {
        applied = null;
    }
}
