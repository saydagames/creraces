package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Changes what food gives the player: "add" is added to its food points, "multiplier" also affects
 * saturation. The food is the event's item. Several of these multiply (see
 * RaceUtils.getFoodMultiplier).
 */
public class FoodMultiplierTrait implements TraitRegistry.RaceTrait {
    private final ScalingValue add;
    private final ScalingValue multiplier;
    @Nullable
    private final Condition condition;

    FoodMultiplierTrait(JsonObject json) {
        this.add = ScalingValue.fromJson(json, "add", 0.0);
        this.multiplier = ScalingValue.fromJson(json, "multiplier", 1.0);
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    /** "add" does nothing for food worth 0. */
    public double factor(Player player, int foodPoints) {
        double factor = multiplier.evaluate(player);
        return foodPoints > 0 ? factor * Math.max(0, foodPoints + add.evaluate(player)) / foodPoints : factor;
    }

    public boolean applies(Player player) {
        return condition == null || condition.evaluate(player, null, null, null);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("food_multiplier"), FoodMultiplierTrait::new);
    }
}
