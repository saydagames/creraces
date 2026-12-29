package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Map;

/** A section of the modifiers, by id or #tag. Uses the id's own entry, then its first tag with one, then "default". */
@SuppressWarnings("null")
final class CostTable {
    private static final JsonObject NONE = new JsonObject();

    private final JsonObject section;
    @Nullable
    private final RegistryKind kind;

    CostTable(JsonObject section, @Nullable RegistryKind kind) {
        this.section = section;
        this.kind = kind;
    }

    JsonObject entry(String key) {
        JsonElement entry = section.get(key);
        return entry != null && entry.isJsonObject() ? entry.getAsJsonObject() : NONE;
    }

    JsonObject entry(ResourceLocation id) {
        JsonElement exact = section.get(id.toString());
        if (exact != null && exact.isJsonObject()) {
            return exact.getAsJsonObject();
        }
        if (kind != null) {
            for (Map.Entry<String, JsonElement> tagged : section.entrySet()) {
                if (!tagged.getKey().startsWith("#") || !tagged.getValue().isJsonObject()) {
                    continue;
                }
                ResourceLocation tag = ResourceLocation.tryParse(tagged.getKey().substring(1));
                if (tag != null && kind.isIn(id, tag)) {
                    return tagged.getValue().getAsJsonObject();
                }
            }
        }
        return entry("default");
    }

    /** Null if the entry doesn't have it. */
    @Nullable
    static Double number(JsonObject entry, String key) {
        JsonElement value = entry.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsDouble() : null;
    }

    static double number(JsonObject entry, String key, double fallback) {
        Double value = number(entry, key);
        return value != null ? value : fallback;
    }
}
