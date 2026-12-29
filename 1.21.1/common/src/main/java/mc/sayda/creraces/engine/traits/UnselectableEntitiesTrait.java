package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** The player can't aim at entities that pass "condition", only at what is behind them. */
public class UnselectableEntitiesTrait implements TraitRegistry.RaceTrait {
    private final Condition condition;

    UnselectableEntitiesTrait(JsonObject json) {
        this.condition = ConditionRegistry.fromJson(json.getAsJsonObject("condition"));
    }

    public boolean unselectable(Player viewer, LivingEntity entity) {
        return entity != viewer && condition.evaluate(viewer, entity, null, null);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("unselectable_entities"), UnselectableEntitiesTrait::new);
    }
}
