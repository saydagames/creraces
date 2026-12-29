package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Changes mining for blocks that pass "condition". "speed" is a multiplier, "harvest" sets whether
 * the block drops items regardless of the tool. See MiningRules.
 */
public class MiningTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;
    private final ScalingValue speed;
    @Nullable
    private final Boolean harvest;

    MiningTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
        this.speed = ScalingValue.fromJson(json, "speed", 1.0);
        this.harvest = json.has("harvest") ? json.get("harvest").getAsBoolean() : null;
    }

    public boolean applies(Player player, BlockPos pos) {
        return condition == null || condition.evaluate(player, null, null, pos);
    }

    public double speed(Player player, BlockPos pos) {
        return speed.evaluate(player, null, null, pos);
    }

    /** Null to leave it to the tool. */
    @Nullable
    public Boolean harvest() {
        return harvest;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("mining"), MiningTrait::new);
    }
}
