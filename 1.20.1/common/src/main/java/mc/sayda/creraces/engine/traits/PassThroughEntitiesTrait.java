package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** The player and entities that pass "condition" don't push or block each other. */
public class PassThroughEntitiesTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;

    PassThroughEntitiesTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    public boolean passesThrough(Player player, LivingEntity other) {
        return condition == null || condition.evaluate(player, other, null, null);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("pass_through_entities"), PassThroughEntitiesTrait::new);
    }
}
