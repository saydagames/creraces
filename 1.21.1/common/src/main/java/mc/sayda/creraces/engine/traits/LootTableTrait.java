package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Replaces loot tables for blocks, chests, mobs and fishing. "replace" has regular expressions for
 * the table's id and the new table. See LootTableRules.
 */
public class LootTableTrait implements TraitRegistry.RaceTrait {
    private final Map<Pattern, ResourceLocation> replace = new LinkedHashMap<>();
    @Nullable
    private final Condition condition;

    LootTableTrait(JsonObject json) {
        JsonObject entries = json.getAsJsonObject("replace");
        if (entries == null) {
            throw new IllegalArgumentException("needs \"replace\"");
        }
        for (String pattern : entries.keySet()) {
            ResourceLocation table = ResourceLocation.tryParse(entries.get(pattern).getAsString());
            if (table != null) {
                replace.put(Pattern.compile(pattern), table);
            }
        }
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    /** Null to keep the table. */
    @Nullable
    public ResourceLocation replacement(Player player, ResourceLocation table) {
        if (condition != null && !condition.evaluate(player, null, null, null)) {
            return null;
        }
        for (Map.Entry<Pattern, ResourceLocation> entry : replace.entrySet()) {
            if (entry.getKey().matcher(table.toString()).matches()) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("loot_table"), LootTableTrait::new);
    }
}
