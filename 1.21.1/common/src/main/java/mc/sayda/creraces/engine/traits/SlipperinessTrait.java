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
 * Multiplies how slippery blocks are for the player. Most are 0.6 and ice is 0.98. The "block"
 * position is the block below.
 */
public class SlipperinessTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;
    private final ScalingValue multiplier;

    SlipperinessTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
        this.multiplier = ScalingValue.fromJson(json, "multiplier", 1.0);
    }

    public float apply(Player player, BlockPos ground, float slipperiness) {
        if (condition != null && !condition.evaluate(player, null, null, ground)) {
            return slipperiness;
        }
        // Above 1 the player would speed up on their own
        double changed = slipperiness * multiplier.evaluate(player, null, null, ground);
        return (float) Math.max(0, Math.min(1, changed));
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("slipperiness"), SlipperinessTrait::new);
    }
}
