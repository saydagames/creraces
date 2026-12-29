package mc.sayda.creraces.client;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.ShaderTrait;
import mc.sayda.creraces.mixin.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Objects;

/** Applies the first active creraces:shader trait of the player. */
public final class ShaderView {
    private static final FileToIdConverter POST_EFFECTS = FileToIdConverter.json("post_effect");

    @Nullable
    private static Identifier applied;

    private ShaderView() {
    }

    public static void tick(Minecraft minecraft) {
        Identifier wanted = null;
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
        if (wanted != null && exists(minecraft, wanted)) {
            ((GameRendererAccessor) minecraft.gameRenderer).creraces$setPostEffect(wanted);
        } else {
            minecraft.gameRenderer.clearPostEffect();
        }
        applied = wanted;
    }

    /** Vanilla crashes or drops all resource packs over a missing effect. */
    private static boolean exists(Minecraft minecraft, Identifier effect) {
        boolean found = minecraft.getResourceManager().getResource(POST_EFFECTS.idToFile(effect)).isPresent();
        if (!found) {
            CreRaces.LOGGER.warn("There is no post effect {}, so the view stays as it is", effect);
        }
        return found;
    }

    /** Vanilla replaced the shader, for example when spectating a creeper. Ours is applied again next tick. */
    public static void forget() {
        applied = null;
    }
}
