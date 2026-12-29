package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Ids and #tags that can't be used in spells, for effects, blocks, entities, particles, sounds,
 * items, areas and functions. All blacklist files are combined.
 */
@SuppressWarnings("null")
public final class Blacklist {
    private final Map<String, Set<String>> entries;

    private Blacklist(Map<String, Set<String>> entries) {
        this.entries = entries;
    }

    public static Blacklist union(Collection<JsonElement> files) {
        Map<String, Set<String>> entries = new TreeMap<>();
        for (JsonElement file : files) {
            if (!file.isJsonObject()) {
                CreRaces.LOGGER.error("A spellcrafting blacklist file should be an object of lists: {}", file);
                continue;
            }
            for (Map.Entry<String, JsonElement> section : file.getAsJsonObject().entrySet()) {
                if (!section.getValue().isJsonArray()) {
                    CreRaces.LOGGER.error("Blacklist section '{}' should be a list of ids", section.getKey());
                    continue;
                }
                Set<String> list = entries.computeIfAbsent(section.getKey(), key -> new TreeSet<>());
                for (JsonElement id : section.getValue().getAsJsonArray()) {
                    list.add(id.getAsString());
                }
            }
        }
        return new Blacklist(entries);
    }

    /** Checks the id and its tags. */
    public boolean denies(String section, ResourceLocation id) {
        Set<String> list = entries.get(section);
        if (list == null) {
            return false;
        }
        if (list.contains(id.toString())) {
            return true;
        }
        RegistryKind kind = RegistryKind.bySection(section);
        if (kind == null) {
            return false;
        }
        for (String entry : list) {
            if (entry.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(entry.substring(1));
                if (tag != null && kind.isIn(id, tag)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** All ids and #tags of a section. */
    JsonArray list(String section) {
        JsonArray list = new JsonArray();
        entries.getOrDefault(section, Set.of()).forEach(list::add);
        return list;
    }

    JsonObject toJson() {
        JsonObject json = new JsonObject();
        entries.forEach((section, ids) -> {
            JsonArray list = new JsonArray();
            ids.forEach(list::add);
            json.add(section, list);
        });
        return json;
    }
}
