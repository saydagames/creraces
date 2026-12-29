package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The Origins data in the loaded packs, with layers merged like Origins does. Origins and powers
 * are read when needed. Also holds our own versions of Origins' built-in origins.
 */
final class OriginsData {
    static final ResourceLocation MAIN_LAYER = ResourceLocation.fromNamespaceAndPath("origins", "origin");
    static final String ORIGINS_NAMESPACE = "origins";
    /** Origins' Human, replaced by our own. */
    static final ResourceLocation ORIGINS_HUMAN = ResourceLocation.fromNamespaceAndPath(ORIGINS_NAMESPACE, "human");
    static final ResourceLocation CRERACES_HUMAN = CreRaces.id("human");

    private static final String BUILTIN_RACES = "origins_bridge/races";
    private static final String BUILTIN_ABILITIES = "origins_bridge/abilities";
    private static final String MATERIALS = "origins_bridge/materials";
    /** Apoli's material tags, like #apoli:material/wood. */
    static final String MATERIAL_TAG = "#apoli:material/";
    private static final ResourceLocation BUILTIN_POWER_TEXTS = CreRaces.id("origins_bridge/power_texts.json");

    /** An origin layer, something the player picks an origin for. */
    static final class Layer {
        final ResourceLocation id;
        int order;
        boolean enabled = true;
        boolean autoChoose;
        final Set<ResourceLocation> origins = new LinkedHashSet<>();

        Layer(ResourceLocation id) {
            this.id = id;
        }
    }

    private final ResourceManager resources;
    final Map<ResourceLocation, Layer> layers = new LinkedHashMap<>();
    /** The built-in origins as race JSON, by their Origins id. */
    final Map<ResourceLocation, JsonObject> builtinRaces = new LinkedHashMap<>();
    final Map<ResourceLocation, JsonObject> builtinAbilities = new LinkedHashMap<>();
    /** Names and descriptions of the built-in powers, by path. */
    final Map<String, JsonObject> builtinPowerTexts = new HashMap<>();
    /** Damage types by message id. */
    final Map<String, List<ResourceLocation>> damageTypesByMessage = new HashMap<>();
    /** Blocks by Apoli material. */
    private final Map<String, List<String>> materials = new HashMap<>();

    private final Map<ResourceLocation, Optional<JsonObject>> origins = new HashMap<>();
    private final Map<ResourceLocation, Optional<JsonObject>> powers = new HashMap<>();
    /** The "multiple" power of each sub-power. */
    private final Map<ResourceLocation, ResourceLocation> subPowerParents = new HashMap<>();

    private OriginsData(ResourceManager resources) {
        this.resources = resources;
    }

    /** Whether any pack has an origin layer. */
    static boolean hasAddons(ResourceManager resources) {
        return !resources.listResources("origin_layers", path -> path.getPath().endsWith(".json")).isEmpty();
    }

    static OriginsData load(ResourceManager resources) {
        OriginsData data = new OriginsData(resources);
        data.loadBuiltins();
        data.loadLayers();
        data.loadDamageMessages();
        data.loadMaterials();
        return data;
    }

    private void loadBuiltins() {
        GsonHelper.getJsonFiles(resources, BUILTIN_RACES).forEach((id, json) -> {
            if (json.isJsonObject()) {
                builtinRaces.put(ResourceLocation.fromNamespaceAndPath(ORIGINS_NAMESPACE, id.getPath()),
                        json.getAsJsonObject());
            }
        });
        GsonHelper.getJsonFiles(resources, BUILTIN_ABILITIES).forEach((id, json) -> {
            if (json.isJsonObject()) {
                builtinAbilities.put(ResourceLocation.fromNamespaceAndPath(ORIGINS_NAMESPACE, id.getPath()),
                        json.getAsJsonObject());
            }
        });
        JsonObject texts = read(BUILTIN_POWER_TEXTS);
        if (texts != null) {
            texts.entrySet().forEach(entry -> {
                if (entry.getValue().isJsonObject()) {
                    builtinPowerTexts.put(entry.getKey(), entry.getValue().getAsJsonObject());
                }
            });
        }
    }

    /**
     * Merges each layer in pack order, and starts over at a copy with "replace": true. The main
     * layer begins with our Human. Origins' other built-in origins are only added with
     * ORIGINS_BUILTINS_ALWAYS_SHOWN, otherwise an addon has to name them.
     */
    private void loadLayers() {
        Layer main = new Layer(MAIN_LAYER);
        main.origins.add(raceFor(ORIGINS_HUMAN));
        if (CreRacesConfig.ORIGINS_BUILTINS_ALWAYS_SHOWN.get()) {
            builtinRaces.entrySet().stream()
                    .sorted(Comparator.comparingDouble(entry -> entry.getValue().has("creraces:index")
                            ? entry.getValue().get("creraces:index").getAsDouble() : Double.MAX_VALUE))
                    .forEach(entry -> main.origins.add(entry.getKey()));
        }
        layers.put(MAIN_LAYER, main);

        for (ResourceLocation file : resources.listResources("origin_layers",
                path -> path.getPath().endsWith(".json")).keySet()) {
            ResourceLocation id = idFromFile(file, "origin_layers");
            Layer layer = layers.computeIfAbsent(id, Layer::new);
            for (Resource copy : resources.getResourceStack(file)) {
                JsonObject json = parse(file, copy);
                if (json != null) {
                    mergeLayer(layer, json);
                }
            }
        }
    }

    private void mergeLayer(Layer layer, JsonObject json) {
        if (Json.bool(json, "replace", false)) {
            layer.origins.clear();
        }
        layer.order = (int) Json.number(json, layer.order, "order");
        if (json.has("enabled")) {
            layer.enabled = Json.bool(json, "enabled", true);
        }
        if (json.has("auto_choose")) {
            layer.autoChoose = Json.bool(json, "auto_choose", false);
        }
        JsonElement entries = json.get("origins");
        if (entries == null || !entries.isJsonArray()) {
            return;
        }
        for (JsonElement entry : entries.getAsJsonArray()) {
            if (entry.isJsonPrimitive()) {
                addOrigin(layer, entry.getAsString());
            } else if (entry.isJsonObject()) {
                // Has a condition, which we ignore
                Json.strings(entry.getAsJsonObject().get("origins")).forEach(id -> addOrigin(layer, id));
                CreRaces.LOGGER.info("Origins bridge: layer {} offers some origins only under a condition; "
                        + "they are always offered here", layer.id);
            }
        }
    }

    private void addOrigin(Layer layer, String id) {
        ResourceLocation origin = ResourceLocation.tryParse(id);
        if (origin != null) {
            layer.origins.add(raceFor(origin));
        } else {
            CreRaces.LOGGER.error("Origins bridge: layer {} lists a malformed origin id '{}'", layer.id, id);
        }
    }

    private void loadDamageMessages() {
        resources.listResources("damage_type", path -> path.getPath().endsWith(".json")).forEach((file, resource) -> {
            JsonObject json = parse(file, resource);
            String message = json != null ? Json.string(json, "message_id", "") : "";
            if (!message.isEmpty()) {
                damageTypesByMessage.computeIfAbsent(message, key -> new ArrayList<>())
                        .add(idFromFile(file, "damage_type"));
            }
        });
    }

    /** Apoli's material block lists by apace100, copied under the MIT licence (see license.txt next to them). */
    private void loadMaterials() {
        GsonHelper.getJsonFiles(resources, MATERIALS).forEach((id, json) -> {
            List<String> blocks = new ArrayList<>();
            if (json.isJsonObject() && json.getAsJsonObject().get("values") instanceof JsonArray values) {
                for (JsonElement entry : values) {
                    blocks.add(entry.isJsonObject() ? entry.getAsJsonObject().get("id").getAsString()
                            : entry.getAsString());
                }
            }
            materials.put(id.getPath(), blocks);
        });
    }

    /** Resolves Origins' own tags. Material tags become their list plus the tag itself, in case an addon adds to it. */
    List<String> blocks(String idOrTag) {
        if (!idOrTag.startsWith(MATERIAL_TAG)) {
            return OriginsTags.blocks(idOrTag);
        }
        List<String> blocks = new ArrayList<>(materials.getOrDefault(idOrTag.substring(MATERIAL_TAG.length()),
                List.of()));
        blocks.add(idOrTag);
        return blocks;
    }

    /**
     * Powers that loot tables, item modifiers, recipes and functions put on items. Only checks
     * packs with Origins data.
     */
    Set<ResourceLocation> itemPowers() {
        Set<String> addonPacks = new HashSet<>();
        for (String folder : List.of("origin_layers", "origins", "powers")) {
            resources.listResources(folder, path -> path.getPath().endsWith(".json"))
                    .values().forEach(resource -> addonPacks.add(resource.sourcePackId()));
        }
        Set<ResourceLocation> found = new LinkedHashSet<>();
        for (String folder : VersionBits.ITEM_DATA_FOLDERS) {
            resources.listResources(folder, path -> path.getPath().endsWith(".json")
                    || path.getPath().endsWith(".mcfunction"))
                    .forEach((file, resource) -> {
                        if (addonPacks.contains(resource.sourcePackId())) {
                            findItemPowers(file, resource, found);
                        }
                    });
        }
        return found;
    }

    private static void findItemPowers(ResourceLocation file, Resource resource, Set<ResourceLocation> into) {
        String text = text(file, resource);
        if (!file.getPath().endsWith(".json")) {
            OriginsItemPowers.findPowers(text, into);
            return;
        }
        try {
            OriginsItemPowers.findPowers(JsonParser.parseString(text), into);
        } catch (JsonParseException e) {
            // The game logs broken files itself, so find what we can
            OriginsItemPowers.findPowers(text, into);
        }
    }

    private static String text(ResourceLocation file, Resource resource) {
        try (BufferedReader reader = resource.openAsReader()) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            CreRaces.LOGGER.error("Origins bridge: can't read {} in {}: {}", file, resource.sourcePackId(),
                    e.getMessage());
            return "";
        }
    }

    /** Our Human for Origins' Human, unless an addon replaces it. */
    ResourceLocation raceFor(ResourceLocation origin) {
        return origin.equals(ORIGINS_HUMAN) && origin(ORIGINS_HUMAN) == null ? CRERACES_HUMAN : origin;
    }

    /** One of our own races, or null. */
    @Nullable
    JsonObject nativeRace(ResourceLocation id) {
        return read(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "races/" + id.getPath() + ".json"));
    }

    /** One of our own item powers, or null. */
    @Nullable
    JsonObject nativeItemPower(ResourceLocation id) {
        return read(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "item_powers/" + id.getPath() + ".json"));
    }

    @Nullable
    JsonObject origin(ResourceLocation id) {
        Optional<JsonObject> cached = origins.get(id);
        if (cached == null) {
            cached = Optional.ofNullable(readPrioritized(
                    ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "origins/" + id.getPath() + ".json")));
            origins.put(id, cached);
        }
        return cached.orElse(null);
    }

    /** Finds sub-powers by the id of their "multiple" power plus "_" and their key. */
    @Nullable
    JsonObject power(ResourceLocation id) {
        // Not computeIfAbsent, since finding a sub-power also caches its parent
        Optional<JsonObject> cached = powers.get(id);
        if (cached == null) {
            cached = Optional.ofNullable(findPower(id));
            powers.put(id, cached);
        }
        return cached.orElse(null);
    }

    @Nullable
    private JsonObject findPower(ResourceLocation id) {
        JsonObject power = readPrioritized(
                ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "powers/" + id.getPath() + ".json"));
        if (power != null) {
            return power;
        }
        String path = id.getPath();
        for (int split = path.lastIndexOf('_'); split > 0; split = path.lastIndexOf('_', split - 1)) {
            ResourceLocation parentId = ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                    path.substring(0, split));
            JsonObject parent = power(parentId);
            if (parent != null && Json.type(parent).equals("multiple")) {
                JsonElement sub = parent.get(path.substring(split + 1));
                if (sub != null && sub.isJsonObject()) {
                    subPowerParents.put(id, parentId);
                    return sub.getAsJsonObject();
                }
            }
        }
        return null;
    }

    /** The power's own id, or that of its "multiple" power. */
    ResourceLocation powerFile(ResourceLocation power) {
        power(power);
        return subPowerParents.getOrDefault(power, power);
    }

    /** Whether we have our own version of this Origins power. */
    boolean isBuiltinPower(ResourceLocation id) {
        return id.getNamespace().equals(ORIGINS_NAMESPACE)
                && (builtinCategory(id.getPath()) != null || builtinAbilities.containsKey(id));
    }

    /** The trait category of a built-in power. */
    @Nullable
    JsonElement builtinCategory(String path) {
        for (JsonObject race : builtinRaces.values()) {
            if (race.has(path)) {
                return race.get(path);
            }
        }
        return null;
    }

    /** The copy with the highest "loading_priority", or the last pack's in a tie. */
    @Nullable
    private JsonObject readPrioritized(ResourceLocation file) {
        JsonObject best = null;
        int bestPriority = Integer.MIN_VALUE;
        for (Resource copy : resources.getResourceStack(file)) {
            JsonObject json = parse(file, copy);
            if (json == null) {
                continue;
            }
            int priority = (int) Json.number(json, 0, "loading_priority");
            if (priority >= bestPriority) {
                best = json;
                bestPriority = priority;
            }
        }
        return best;
    }

    @Nullable
    private JsonObject read(ResourceLocation file) {
        return resources.getResource(file).map(resource -> parse(file, resource)).orElse(null);
    }

    @Nullable
    private static JsonObject parse(ResourceLocation file, Resource resource) {
        try (Reader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
            JsonElement json = JsonParser.parseReader(reader);
            if (json.isJsonObject()) {
                return json.getAsJsonObject();
            }
            CreRaces.LOGGER.error("Origins bridge: {} in {} is not a JSON object", file, resource.sourcePackId());
        } catch (Exception e) {
            CreRaces.LOGGER.error("Origins bridge: can't read {} in {}: {}", file, resource.sourcePackId(),
                    e.getMessage());
        }
        return null;
    }

    /** Turns "ns:folder/a/b.json" into "ns:a/b". */
    private static ResourceLocation idFromFile(ResourceLocation file, String folder) {
        String path = file.getPath();
        return ResourceLocation.fromNamespaceAndPath(file.getNamespace(),
                path.substring(folder.length() + 1, path.length() - ".json".length()));
    }
}
