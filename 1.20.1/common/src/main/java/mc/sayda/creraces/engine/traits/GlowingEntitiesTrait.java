package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Makes entities that pass "condition" glow, only for this player. */
public class GlowingEntitiesTrait implements TraitRegistry.RaceTrait {
    private final Condition condition;

    GlowingEntitiesTrait(JsonObject json) {
        this.condition = ConditionRegistry.fromJson(json.getAsJsonObject("condition"));
    }

    public boolean glows(Player viewer, LivingEntity entity) {
        return entity != viewer && condition.evaluate(viewer, entity, null, null);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("glowing_entities"), GlowingEntitiesTrait::new);
    }
}
