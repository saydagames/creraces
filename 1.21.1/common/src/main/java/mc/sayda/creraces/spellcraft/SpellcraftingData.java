package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Everything from data/&lt;namespace&gt;/spellcrafting/: modifiers, blacklist, areas, functions and
 * premade spells. Synced to clients, for the composer.
 */
@SuppressWarnings("null")
public final class SpellcraftingData {
    private static final String MODIFIERS = "modifiers";
    private static final String BLACKLIST = "blacklist";
    private static final String AREAS = "areas";
    private static final String FUNCTIONS = "functions";
    private static final String SPELLS = "spells";

    private static volatile SpellcraftingData current = build(List.of(), List.of(), Map.of(), Map.of(), Map.of());

    private final JsonObject modifiers;
    private final Blacklist blacklist;
    private final Map<ResourceLocation, AreaDefinition> areas;
    private final Map<ResourceLocation, FunctionDefinition> functions;
    private final Map<ResourceLocation, JsonObject> spells;

    private SpellcraftingData(JsonObject modifiers, Blacklist blacklist, Map<ResourceLocation, AreaDefinition> areas,
            Map<ResourceLocation, FunctionDefinition> functions, Map<ResourceLocation, JsonObject> spells) {
        this.modifiers = modifiers;
        this.blacklist = blacklist;
        this.areas = areas;
        this.functions = functions;
        this.spells = spells;
    }

    public static SpellcraftingData current() {
        return current;
    }

    static void replace(SpellcraftingData data) {
        current = data;
    }

    /** {@code modifierFiles} is sorted from lowest to highest priority, see {@link #mergeModifiers}. */
    public static SpellcraftingData build(Collection<JsonElement> modifierFiles, Collection<JsonElement> blacklistFiles,
            Map<ResourceLocation, JsonElement> areaFiles, Map<ResourceLocation, JsonElement> functionFiles,
            Map<ResourceLocation, JsonElement> spellFiles) {
        Map<ResourceLocation, AreaDefinition> areas = new TreeMap<>();
        areaFiles.forEach((id, json) -> {
            try {
                areas.put(id, AreaDefinition.fromJson(id, json.getAsJsonObject()));
            } catch (RuntimeException e) {
                CreRaces.LOGGER.error("Spell area {} could not be loaded: {}", id, e.getMessage());
            }
        });

        Map<ResourceLocation, FunctionDefinition> functions = new TreeMap<>();
        functionFiles.forEach((id, json) -> {
            try {
                functions.put(id, FunctionDefinition.fromJson(id, json.getAsJsonObject()));
            } catch (RuntimeException e) {
                CreRaces.LOGGER.error("Spell function {} could not be loaded: {}", id, e.getMessage());
            }
        });

        Map<ResourceLocation, JsonObject> spells = new TreeMap<>();
        spellFiles.forEach((id, json) -> {
            if (json.isJsonObject()) {
                spells.put(id, json.getAsJsonObject());
            } else {
                CreRaces.LOGGER.error("Premade spell {} should be a JSON object", id);
            }
        });

        return new SpellcraftingData(mergeModifiers(modifierFiles), Blacklist.union(blacklistFiles),
                Collections.unmodifiableMap(areas), Collections.unmodifiableMap(functions),
                Collections.unmodifiableMap(spells));
    }

    /**
     * Combines the files. Later ones replace whole entries in each section (areas, effects,
     * triggers...) but keep the others.
     */
    static JsonObject mergeModifiers(Collection<JsonElement> files) {
        JsonObject merged = new JsonObject();
        for (JsonElement file : files) {
            if (!file.isJsonObject()) {
                CreRaces.LOGGER.error("A spellcrafting modifiers file should be a JSON object: {}", file);
                continue;
            }
            for (Map.Entry<String, JsonElement> section : file.getAsJsonObject().entrySet()) {
                JsonElement existing = merged.get(section.getKey());
                if (existing != null && existing.isJsonObject() && section.getValue().isJsonObject()) {
                    section.getValue().getAsJsonObject().entrySet()
                            .forEach(entry -> existing.getAsJsonObject()
                                    .add(entry.getKey(), entry.getValue().deepCopy()));
                } else {
                    merged.add(section.getKey(), section.getValue().deepCopy());
                }
            }
        }
        return merged;
    }

    public Blacklist blacklist() {
        return blacklist;
    }

    @Nullable
    public AreaDefinition area(ResourceLocation id) {
        return areas.get(id);
    }

    @Nullable
    public FunctionDefinition function(ResourceLocation id) {
        return functions.get(id);
    }

    public Collection<AreaDefinition> areas() {
        return areas.values();
    }

    public Collection<FunctionDefinition> functions() {
        return functions.values();
    }

    public Collection<ResourceLocation> premadeSpellIds() {
        return spells.keySet();
    }

    /** JSON of a premade spell, or null. */
    @Nullable
    public JsonObject premadeSpell(ResourceLocation id) {
        return spells.get(id);
    }

    CostTable table(String section) {
        return new CostTable(object(modifiers, section), RegistryKind.bySection(section));
    }

    /** "items" or "tamed" from "sacrifices". */
    CostTable sacrificeTable(String section) {
        RegistryKind kind = section.equals("tamed") ? RegistryKind.ENTITIES : RegistryKind.ITEMS;
        return new CostTable(sacrifice(section), kind);
    }

    JsonObject sacrifice(String key) {
        return object(object(modifiers, "sacrifices"), key);
    }

    /** Blacklisted ids and tags, e.g. for "exclude" in break_blocks. */
    public JsonArray blacklisted(String section) {
        return blacklist.list(section);
    }

    /** Conduits by id or tag, "empty" for the hand. */
    CostTable conduitTable() {
        return new CostTable(object(modifiers, "conduits"), RegistryKind.ITEMS);
    }

    /** Default, step size and limits of a setting (duration, time, mana or origin distance). */
    public StepRange steps(SpellPool pool) {
        return StepRange.fromJson(object(modifiers, "steps"), pool.key());
    }

    /** Cost of one step. Duration has none, timed functions set it. */
    double stepCost(SpellPool pool) {
        return CostTable.number(object(object(modifiers, "steps"), pool.key()), "cost", 0);
    }

    double stacking(String part) {
        return CostTable.number(object(modifiers, "stacking"), part, 1);
    }

    JsonObject trigger(String type) {
        return object(object(modifiers, "triggers"), type);
    }

    /** As JSON for the client, see {@link #fromSync}. */
    public Map<ResourceLocation, String> toSync() {
        Map<ResourceLocation, String> sync = new LinkedHashMap<>();
        sync.put(CreRaces.id(MODIFIERS), modifiers.toString());
        sync.put(CreRaces.id(BLACKLIST), blacklist.toJson().toString());
        areas.forEach((id, area) -> sync.put(prefixed(AREAS, id), area.json().toString()));
        functions.forEach((id, function) -> sync.put(prefixed(FUNCTIONS, id), function.json().toString()));
        spells.forEach((id, spell) -> sync.put(prefixed(SPELLS, id), spell.toString()));
        return sync;
    }

    public static SpellcraftingData fromSync(Map<ResourceLocation, String> sync) {
        List<JsonElement> modifiers = new ArrayList<>();
        List<JsonElement> blacklist = new ArrayList<>();
        Map<ResourceLocation, JsonElement> areas = new TreeMap<>();
        Map<ResourceLocation, JsonElement> functions = new TreeMap<>();
        Map<ResourceLocation, JsonElement> spells = new TreeMap<>();
        sync.forEach((key, text) -> {
            JsonElement json;
            try {
                json = JsonParser.parseString(text);
            } catch (JsonParseException e) {
                CreRaces.LOGGER.error("Failed to parse synced spellcrafting entry {}: {}", key, e.getMessage());
                return;
            }
            String path = key.getPath();
            int slash = path.indexOf('/');
            String kind = slash < 0 ? path : path.substring(0, slash);
            ResourceLocation id = slash < 0 ? key
                    : ResourceLocation.fromNamespaceAndPath(key.getNamespace(), path.substring(slash + 1));
            switch (kind) {
                case MODIFIERS -> modifiers.add(json);
                case BLACKLIST -> blacklist.add(json);
                case AREAS -> areas.put(id, json);
                case FUNCTIONS -> functions.put(id, json);
                case SPELLS -> spells.put(id, json);
                default -> CreRaces.LOGGER.warn("Unknown synced spellcrafting entry {}", key);
            }
        });
        return build(modifiers, blacklist, areas, functions, spells);
    }

    private static ResourceLocation prefixed(String kind, ResourceLocation id) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), kind + "/" + id.getPath());
    }

    private static JsonObject object(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }
}
