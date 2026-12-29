package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Applies a post-processing "shader" to the player's view, e.g. "minecraft:invert". The first one
 * that holds is used. See ShaderView.
 */
public class ShaderTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;
    private final Identifier shader;

    ShaderTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
        Identifier id = Identifier.tryParse(GsonHelper.getAsString(json, "shader"));
        if (id == null) {
            throw new IllegalArgumentException("\"shader\" must be an id");
        }
        this.shader = id;
    }

    public boolean holds(Player player) {
        return condition == null || condition.evaluate(player, null, null, null);
    }

    public Identifier shader() {
        return shader;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("shader"), ShaderTrait::new);
    }
}
