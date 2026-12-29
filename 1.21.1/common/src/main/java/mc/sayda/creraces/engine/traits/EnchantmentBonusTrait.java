package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Adds "levels" of "enchantment" to the player. Only works for enchantments that are checked on the
 * wearer, like Respiration or Depth Strider.
 */
public class EnchantmentBonusTrait implements TraitRegistry.RaceTrait {
    private final ResourceLocation enchantment;
    private final ScalingValue levels;
    @Nullable
    private final Condition condition;

    EnchantmentBonusTrait(JsonObject json) {
        ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "enchantment"));
        if (id == null) {
            throw new IllegalArgumentException("\"enchantment\" must be an id");
        }
        this.enchantment = id;
        this.levels = ScalingValue.fromJson(json, "levels", 1.0);
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    /** 0 for other enchantments or if the condition fails. */
    public int bonus(Player player, ResourceLocation asked) {
        if (!enchantment.equals(asked) || (condition != null && !condition.evaluate(player, null, null, null))) {
            return 0;
        }
        return (int) Math.round(levels.evaluate(player));
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("enchantment_bonus"), EnchantmentBonusTrait::new);
    }
}
