package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Applies a post-processing "shader" to the player's view, e.g.
 * "minecraft:shaders/post/invert.json". The first one that holds is used. See ShaderView.
 */
public class ShaderTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;
    private final ResourceLocation shader;

    ShaderTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
        ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "shader"));
        if (id == null) {
            throw new IllegalArgumentException("\"shader\" must be an id");
        }
        this.shader = id;
    }

    public boolean holds(Player player) {
        return condition == null || condition.evaluate(player, null, null, null);
    }

    public ResourceLocation shader() {
        return shader;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("shader"), ShaderTrait::new);
    }
}
