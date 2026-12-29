package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Changes the damage the player takes, or deals with "dealt". "add" goes first, then "multiplier",
 * then "at_least" and "at_most", or "set" replaces it. The other entity is the target.
 */
public class DamageMultiplierTrait implements TraitRegistry.RaceTrait {
    private final ScalingValue multiplier;
    private final ScalingValue add;
    private final boolean dealt;
    @Nullable
    private final ScalingValue atLeast;
    @Nullable
    private final ScalingValue atMost;
    @Nullable
    private final ScalingValue set;
    @Nullable
    private final Condition condition;

    DamageMultiplierTrait(JsonObject json) {
        this.multiplier = ScalingValue.fromJson(json, "multiplier", 1.0);
        this.add = ScalingValue.fromJson(json, "add", 0.0);
        this.dealt = GsonHelper.getAsBoolean(json, "dealt", false);
        this.atLeast = json.has("at_least") ? ScalingValue.fromJson(json, "at_least", 0.0) : null;
        this.atMost = json.has("at_most") ? ScalingValue.fromJson(json, "at_most", 0.0) : null;
        this.set = json.has("set") ? ScalingValue.fromJson(json, "set", 0.0) : null;
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    @Override
    public float modifyDamageTaken(Player player, DamageSource source, float amount) {
        if (dealt) {
            return amount;
        }
        return change(player, source.getEntity() instanceof LivingEntity attacker ? attacker : null, source, amount);
    }

    @Override
    public float modifyDamageDealt(Player player, LivingEntity target, DamageSource source, float amount) {
        return dealt ? change(player, target, source, amount) : amount;
    }

    private float change(Player player, @Nullable LivingEntity other, DamageSource source, float amount) {
        return EventContext.ofDamage(source, amount).call(() -> {
            if (condition != null && !condition.evaluate(player, other, null, null)) {
                return amount;
            }
            if (set != null) {
                return (float) Math.max(0, set.evaluate(player, other, null, null));
            }
            double changed = (amount + add.evaluate(player, other, null, null))
                    * multiplier.evaluate(player, other, null, null);
            if (atLeast != null) {
                changed = Math.max(changed, atLeast.evaluate(player, other, null, null));
            }
            if (atMost != null) {
                changed = Math.min(changed, atMost.evaluate(player, other, null, null));
            }
            return (float) Math.max(0, changed);
        });
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("damage_multiplier"), DamageMultiplierTrait::new);
    }
}
