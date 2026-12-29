package mc.sayda.creraces.race;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.platform.Mod;
import dev.architectury.platform.Platform;
import dev.architectury.utils.GameInstance;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.compat.origins.OriginsBridge;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncRacesPacket;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.RemoteDocConfig;
import mc.sayda.creraces.util.RemoteDocFetcher;
import mc.sayda.creraces.util.WikiUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Pose;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Loads races from data/<namespace>/races/. Keys with a namespace are properties, ones without are
 * trait categories.
 */
public class RaceManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final String FOLDER = "races";
    /** Only a parent for other races, doesn't load itself. */
    private static final String PARENT_ONLY = "creraces:parent_only";
    /** For the selection screen. */
    private static final int MAX_DIFFICULTY = 4;
    private static final Set<String> FOOD_CATEGORIES = Set.of(
            "meat", "vegetable", "fruit", "grain", "sweet", "dairy", "seafood", "fishes");

    private static volatile Map<ResourceLocation, JsonElement> lastRawData = new HashMap<>();

    public static SyncRacesPacket createSyncPacket() {
        Map<ResourceLocation, String> data = new HashMap<>();
        lastRawData.forEach((id, element) -> data.put(id, element.toString()));
        return new SyncRacesPacket(data);
    }

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        CreRaces.LOGGER.info("RaceManager: Preparing data reload...");
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> files, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        CreRaces.LOGGER.info("RaceManager: Applying data reload ({} files found)", files.size());
        Map<ResourceLocation, JsonElement> data = OriginsBridge.withRaces(withoutBuiltinRaces(files));
        data = withoutDisabledRaces(data);
        lastRawData = data;
        RemoteDocFetcher.clearCache();
        syncFromServer(data);

        var server = GameInstance.getServer();
        if (server != null) {
            var pkt = createSyncPacket();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BoundaryHandler.syncRacesToPlayer(player, pkt);
            }
        }
    }

    public static void syncFromServer(Map<ResourceLocation, JsonElement> data) {
        RaceRegistry.clearRemoteDocs();

        Map<ResourceLocation, JsonObject> resolvedData = new HashMap<>();
        data.forEach((id, element) -> {
            if (element.isJsonObject()) {
                try {
                    resolvedData.put(id, resolveInheritance(id, data, new HashSet<>()));
                } catch (Exception e) {
                    CreRaces.LOGGER.error("Failed to resolve inheritance for race {}: {}", id, e.getMessage());
                    resolvedData.put(id, element.getAsJsonObject());
                }
            }
        });

        Set<ResourceLocation> parentOnly = new HashSet<>();
        data.forEach((id, element) -> {
            if (element.isJsonObject() && GsonHelper.getAsBoolean(element.getAsJsonObject(), PARENT_ONLY, false)) {
                parentOnly.add(id);
            }
        });

        List<Race> races = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonObject> entry : resolvedData.entrySet()) {
            if (parentOnly.contains(entry.getKey())) {
                continue;
            }
            try {
                dropParents(entry.getValue(), parentOnly);
                races.add(parseRace(entry.getKey(), entry.getValue()));
            } catch (Exception e) {
                CreRaces.LOGGER.error("Failed to load race {}", entry.getKey(), e);
            }
        }
        RaceRegistry.replaceAll(races);

        CreRaces.LOGGER.info("Loaded {} races.", races.size());
    }

    /**
     * With built-in races off, makes all unchanged ones parent only. Datapacks can still use them
     * as parents, and ones they replaced stay.
     */
    private static Map<ResourceLocation, JsonElement> withoutBuiltinRaces(Map<ResourceLocation, JsonElement> files) {
        if (CreRacesConfig.BUILTIN_RACES_ENABLED.get()) {
            return files;
        }
        Mod mod = Platform.getMod(CreRaces.MODID);
        Map<ResourceLocation, JsonElement> marked = new LinkedHashMap<>(files);
        files.forEach((id, element) -> {
            if (id.getNamespace().equals(CreRaces.MODID) && element.isJsonObject()
                    && element.equals(shippedRace(mod, id))) {
                JsonObject copy = element.getAsJsonObject().deepCopy();
                copy.addProperty(PARENT_ONLY, true);
                marked.put(id, copy);
            }
        });
        return marked;
    }

    /** Makes races disabled in the config parent only, their sub-races still load. */
    private static Map<ResourceLocation, JsonElement> withoutDisabledRaces(Map<ResourceLocation, JsonElement> files) {
        List<String> disabled = CreRacesConfig.DISABLED_RACES.get();
        if (disabled.isEmpty()) {
            return files;
        }
        Map<ResourceLocation, JsonElement> marked = new LinkedHashMap<>(files);
        files.forEach((id, element) -> {
            if (disabled.contains(id.toString()) && element.isJsonObject()) {
                JsonObject copy = element.getAsJsonObject().deepCopy();
                copy.addProperty(PARENT_ONLY, true);
                marked.put(id, copy);
            }
        });
        return marked;
    }

    /** The original JSON in our jar, or null. */
    @Nullable
    private static JsonElement shippedRace(Mod mod, ResourceLocation id) {
        Optional<Path> path = mod.findResource("data", id.getNamespace(), FOLDER, id.getPath() + ".json");
        if (path.isEmpty()) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(path.get(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        } catch (IOException | JsonParseException e) {
            return null;
        }
    }

    /** Removes parent-only races from a race's parents, or it wouldn't be listed anywhere. */
    private static void dropParents(JsonObject json, Set<ResourceLocation> parentOnly) {
        List<ResourceLocation> parents = parseParentRaces(json);
        if (parents.removeIf(parentOnly::contains)) {
            JsonArray kept = new JsonArray();
            parents.forEach(parent -> kept.add(parent.toString()));
            json.add("creraces:parent_races", kept);
        }
    }

    private static Race parseRace(ResourceLocation id, JsonObject json) {
        Component name = GsonHelper.getAsText(json, "creraces:name", id.getPath());
        Component description = GsonHelper.getAsText(json, "creraces:description", "");
        // Plain text for the wiki address in remote_description
        String nameStr = json.has("creraces:name") && json.get("creraces:name").isJsonPrimitive()
                ? json.get("creraces:name").getAsString()
                : name.getString();
        Component passive = json.has("creraces:passive") ? GsonHelper.getAsText(json, "creraces:passive", "") : null;

        ResourceLocation icon = parseLocation(json, "creraces:icon", "minecraft:textures/item/barrier.png");
        ResourceLocation portrait = parseLocation(json, "creraces:portrait", "creraces:textures/screens/race.png");
        ResourceLocation splash = parseLocation(json, "creraces:splash",
                "creraces:textures/screens/unknown_splash.png");
        String nameTextureStr = GsonHelper.getNullableString(json, "creraces:name_texture", null);
        ResourceLocation nameTexture = nameTextureStr != null ? ResourceLocation.tryParse(nameTextureStr) : null;
        ResourceLocation bgTexture = parseLocation(json, "creraces:bg_texture",
                "creraces:textures/screens/selection_bg.png");

        double index = GsonHelper.getAsDouble(json, "creraces:index", Double.MAX_VALUE);
        int baseAp = GsonHelper.getAsInt(json, "creraces:base_ap", 0);
        int baseAd = GsonHelper.getAsInt(json, "creraces:base_ad", 0);
        int baseAh = GsonHelper.getAsInt(json, "creraces:base_ah", 0);
        // Same as the crit_rate attribute's default
        int baseCr = GsonHelper.getAsInt(json, "creraces:base_cr", 5);
        ResourceType resourceType = parseResourceType(id, json);
        RaceScale scale = RaceScale.fromJson(json.get("creraces:scale"));
        Map<ResourceLocation, RaceScale> dimensionScales = parseDimensionScales(id, json);
        int difficulty = parseDifficulty(id, json);

        int splashX = GsonHelper.getAsInt(json, "creraces:splash_x", Race.SPLASH_X);
        int splashY = GsonHelper.getAsInt(json, "creraces:splash_y", Race.SPLASH_Y);
        int splashW = GsonHelper.getAsInt(json, "creraces:splash_w", Race.SPLASH_SIZE);
        int splashH = GsonHelper.getAsInt(json, "creraces:splash_h", Race.SPLASH_SIZE);

        int nameTexX = GsonHelper.getAsInt(json, "creraces:name_tex_x", Race.NAME_TEX_X);
        int nameTexY = GsonHelper.getAsInt(json, "creraces:name_tex_y", Race.NAME_TEX_Y);
        int nameTexW = GsonHelper.getAsInt(json, "creraces:name_tex_w", Race.NAME_TEX_W);
        int nameTexH = GsonHelper.getAsInt(json, "creraces:name_tex_h", Race.NAME_TEX_H);

        List<RaceCustomization> customizations = parseCustomizations(json);
        List<ResourceLocation> startingAbilities = parseIdList(json, "creraces:starting_abilities");
        List<ResourceLocation> startingItems = parseIdList(json, "creraces:starting_items");
        List<RaceTrait> traits = parseTraits(json);

        GState gState = GState.BOTH;
        String gStateStr = GsonHelper.getNullableString(json, "creraces:gstate", null);
        if (gStateStr != null) {
            gState = GState.fromString(gStateStr);
        }

        registerRemoteDocs(id, nameStr, json);

        String selectionDimStr = GsonHelper.getNullableString(json, "creraces:selection_dimension", null);
        ResourceLocation selectionDim = selectionDimStr != null ? ResourceLocation.tryParse(selectionDimStr) : null;
        double[] selectionPos = parsePosition(json, "creraces:selection_pos");

        // Used without a bed or anchor
        String respawnDimStr = GsonHelper.getNullableString(json, "creraces:respawn_dimension", null);
        ResourceLocation respawnDim = respawnDimStr != null ? ResourceLocation.tryParse(respawnDimStr) : null;
        double[] respawnPos = parsePosition(json, "creraces:respawn_pos");

        return new Race.Builder(id, name)
                .description(description)
                .passive(passive)
                .icon(icon)
                .portrait(portrait)
                .splash(splash)
                .nameTexture(nameTexture)
                .parentRaces(parseParentRaces(json))
                .index(index)
                .stats(baseAp, baseAd, baseAh, baseCr)
                .scale(scale)
                .dimensionScales(dimensionScales)
                .resource(resourceType)
                .bgTexture(bgTexture)
                .difficulty(difficulty)
                .ratings(RaceRatings.fromJson(id, json))
                .splashDimensions(splashX, splashY, splashW, splashH)
                .nameBoxDimensions(nameTexX, nameTexY, nameTexW, nameTexH)
                .customizations(customizations)
                .startingAbilities(startingAbilities)
                .startingItems(startingItems)
                .passives(parsePassives(json))
                .traits(traits)
                .overlayBars(OverlayBar.listFromJson(json))
                .isSpirit(GsonHelper.getAsBoolean(json, "creraces:is_spirit", false))
                .isAquatic(GsonHelper.getAsBoolean(json, "creraces:is_aquatic", false))
                .isArthropod(GsonHelper.getAsBoolean(json, "creraces:is_arthropod", false))
                .isUndead(GsonHelper.getAsBoolean(json, "creraces:is_undead", false))
                .selectable(GsonHelper.getAsBoolean(json, "creraces:selectable", true))
                .gState(gState)
                .state(Race.RaceState.fromString(GsonHelper.getNullableString(json, "creraces:state", "FINISHED")))
                .selectionDimension(selectionDim)
                .selectionPos(selectionPos)
                .respawnDimension(respawnDim)
                .respawnPos(respawnPos)
                .faith(RaceFaith.fromJson(json.get("creraces:faith")))
                .biomePreview(GsonHelper.getAsBoolean(json, "creraces:territory_biome_preview", false))
                .claimValidBiomes(parseStringList(json, "creraces:territory_valid_biomes"))
                .claimBiomeThreshold(GsonHelper.getAsFloat(json, "creraces:territory_biome_threshold", 0.5f))
                .enableTerritory(GsonHelper.getAsBoolean(json, "creraces:enable_territory", false))
                .build();
    }

    /** creraces:dimension_scale, a creraces:scale per dimension id. */
    public static Map<ResourceLocation, RaceScale> parseDimensionScales(ResourceLocation id, JsonObject json) {
        Map<ResourceLocation, RaceScale> scales = new HashMap<>();
        if (json.has("creraces:dimension_scale")) {
            for (Map.Entry<String, JsonElement> entry
                    : json.getAsJsonObject("creraces:dimension_scale").entrySet()) {
                ResourceLocation dimension = ResourceLocation.tryParse(entry.getKey());
                if (dimension == null) {
                    CreRaces.LOGGER.warn("Race {} has a dimension_scale for '{}', which is not a dimension ID",
                            id, entry.getKey());
                    continue;
                }
                scales.put(dimension, RaceScale.fromJson(entry.getValue()));
            }
        }
        return scales;
    }

    /** 0 to 4, others are logged and become 0. */
    private static int parseDifficulty(ResourceLocation id, JsonObject json) {
        int difficulty = GsonHelper.getAsInt(json, "creraces:difficulty", 0);
        if (difficulty < 0 || difficulty > MAX_DIFFICULTY) {
            CreRaces.LOGGER.warn("Race {} has difficulty {}, but it must be 0 to {}; showing 0", id, difficulty,
                    MAX_DIFFICULTY);
            return 0;
        }
        return difficulty;
    }

    /** Uses the fallback if it's missing or invalid. */
    private static ResourceLocation parseLocation(JsonObject json, String key, String fallback) {
        ResourceLocation location = ResourceLocation.tryParse(GsonHelper.getAsString(json, key, fallback));
        return location != null ? location : ResourceLocation.tryParse(fallback);
    }

    private static ResourceType parseResourceType(ResourceLocation id, JsonObject json) {
        String typeStr = GsonHelper.getAsString(json, "creraces:resource_type", "NONE");
        if (typeStr.contains(":"))
            typeStr = typeStr.substring(typeStr.indexOf(':') + 1);
        try {
            return ResourceType.valueOf(typeStr.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            CreRaces.LOGGER.warn("Race {} has unknown resource type: {}", id, typeStr);
            return ResourceType.NONE;
        }
    }

    /** creraces:race_defaults has defaults per race and customization id. Each customization gets its own. */
    private static List<RaceCustomization> parseCustomizations(JsonObject json) {
        Map<String, Map<String, String>> defaultsByRace = new HashMap<>();
        JsonElement defaultsElem = json.get("creraces:race_defaults");
        if (defaultsElem != null && defaultsElem.isJsonObject()) {
            for (Map.Entry<String, JsonElement> raceEntry : defaultsElem.getAsJsonObject().entrySet()) {
                if (raceEntry.getValue().isJsonObject()) {
                    Map<String, String> defaults = new HashMap<>();
                    for (Map.Entry<String, JsonElement> defEntry : raceEntry.getValue().getAsJsonObject().entrySet()) {
                        defaults.put(defEntry.getKey(), defEntry.getValue().getAsString());
                    }
                    defaultsByRace.put(raceEntry.getKey(), defaults);
                }
            }
        }

        List<RaceCustomization> customizations = new ArrayList<>();
        if (json.has("creraces:customization")) {
            for (JsonElement custElem : json.getAsJsonArray("creraces:customization")) {
                JsonObject custObj = custElem.getAsJsonObject();
                String custId = GsonHelper.getAsString(custObj, "id", "unknown");

                Map<String, String> custDefaults = new HashMap<>();
                defaultsByRace.forEach((raceId, defaults) -> {
                    if (defaults.containsKey(custId)) {
                        custDefaults.put(raceId, defaults.get(custId));
                    }
                });

                customizations.add(RaceCustomization.fromJson(custObj, custDefaults));
            }
        }
        return customizations;
    }

    /** From all keys without a namespace, and creraces:traits. */
    private static List<RaceTrait> parseTraits(JsonObject json) {
        List<RaceTrait> traits = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String key = entry.getKey();
            if (key.contains(":"))
                continue;

            JsonElement value = entry.getValue();
            if (value.isJsonArray()) {
                JsonArray array = value.getAsJsonArray();
                for (int i = 0; i < array.size(); i++) {
                    JsonElement e = array.get(i);
                    if (e.isJsonObject()) {
                        traits.add(TraitRegistry.fromJson(e.getAsJsonObject(), key + ":" + i));
                    }
                }
            } else if (value.isJsonObject()) {
                JsonObject obj = value.getAsJsonObject();
                if (obj.has("type")) {
                    traits.add(TraitRegistry.fromJson(obj, key + ":0"));
                }
            }
        }

        if (json.has("creraces:traits") && json.get("creraces:traits").isJsonArray()) {
            JsonArray coreTraits = json.getAsJsonArray("creraces:traits");
            for (int i = 0; i < coreTraits.size(); i++) {
                JsonElement e = coreTraits.get(i);
                if (e.isJsonObject()) {
                    traits.add(TraitRegistry.fromJson(e.getAsJsonObject(), "creraces:traits:" + i));
                }
            }
        }
        return traits;
    }

    private static void registerRemoteDocs(ResourceLocation id, String nameStr, JsonObject json) {
        String descriptionKey = "race.creraces." + id.getPath() + ".description";
        if (json.has("creraces:wiki_page")) {
            String wikiPage = GsonHelper.getAsString(json, "creraces:wiki_page", "");
            RaceRegistry.registerRemoteDoc(id, RemoteDocConfig.fromWikiPage(wikiPage,
                    RemoteDocConfig.INFODOC_SELECTOR, descriptionKey));
            RaceRegistry.registerRemotePassive(id, RemoteDocConfig.fromWikiPage(wikiPage,
                    RemoteDocConfig.PASSIVE_SELECTOR, "race.creraces." + id.getPath() + ".passive"));
        }

        if (json.has("creraces:remote_description")) {
            RaceRegistry.registerRemoteDoc(id, new RemoteDocConfig(
                    WikiUtils.getRaceUrl(Component.literal(nameStr)),
                    RemoteDocConfig.RACE_DESCRIPTION_SELECTOR, descriptionKey));
        }

        if (json.has("creraces:remote_passive") && json.get("creraces:remote_passive").isJsonObject()) {
            RemoteDocConfig remoteConfig = RemoteDocConfig.fromJson(json.getAsJsonObject("creraces:remote_passive"));
            if (remoteConfig != null) {
                RaceRegistry.registerRemotePassive(id, remoteConfig);
            }
        }
    }

    /** Null if the key is missing. */
    @Nullable
    private static double[] parsePosition(JsonObject json, String key) {
        JsonElement elem = json.get(key);
        if (elem == null || !elem.isJsonObject())
            return null;
        JsonObject pos = elem.getAsJsonObject();
        return new double[] { pos.get("x").getAsDouble(), pos.get("y").getAsDouble(), pos.get("z").getAsDouble() };
    }

    /** creraces:parent_races without duplicates. */
    private static List<ResourceLocation> parseParentRaces(JsonObject json) {
        List<ResourceLocation> parentRaces = new ArrayList<>();
        for (ResourceLocation parentId : parseIdList(json, "creraces:parent_races")) {
            if (!parentRaces.contains(parentId))
                parentRaces.add(parentId);
        }
        return parentRaces;
    }

    /** Adds the parents' JSON below the race's own. */
    private static JsonObject resolveInheritance(ResourceLocation id, Map<ResourceLocation, JsonElement> data,
            Set<ResourceLocation> visited) {
        if (!visited.add(id)) {
            // A cycle or shared parent, its traits would be added twice
            return new JsonObject();
        }

        JsonObject current = data.get(id).getAsJsonObject().deepCopy();

        for (ResourceLocation parentId : parseParentRaces(current)) {
            if (data.containsKey(parentId)) {
                current = mergeRaces(resolveInheritance(parentId, data, visited), current);
            } else {
                CreRaces.LOGGER.warn("Race {} references missing parent race: {}", id, parentId);
            }
        }

        return current;
    }

    /** Replaced as a whole. Merged, a parent's {"text": ...} would win over the child's {"translate": ...}. */
    private static final Set<String> TEXT_FIELDS = Set.of("creraces:name", "creraces:description", "creraces:passive");

    private static JsonObject mergeRaces(JsonObject parent, JsonObject child) {
        JsonObject merged = parent.deepCopy();

        // Not inherited
        merged.remove("creraces:selectable");
        merged.remove("creraces:parent_races");
        merged.remove(PARENT_ONLY);
        merged.remove("creraces:index");

        for (Map.Entry<String, JsonElement> entry : child.entrySet()) {
            String key = entry.getKey();
            JsonElement childVal = entry.getValue();
            JsonElement parentVal = merged.get(key);

            if (parentVal != null && childVal.isJsonObject() && parentVal.isJsonObject()
                    && !TEXT_FIELDS.contains(key)) {
                // Objects like creraces:scale are merged by key
                JsonObject parentObj = parentVal.getAsJsonObject();
                for (Map.Entry<String, JsonElement> childEntry : childVal.getAsJsonObject().entrySet()) {
                    parentObj.add(childEntry.getKey(), childEntry.getValue());
                }
            } else if (parentVal != null && childVal.isJsonArray() && parentVal.isJsonArray()
                    && isAppendedList(key)) {
                parentVal.getAsJsonArray().addAll(childVal.getAsJsonArray());
            } else if (parentVal != null && childVal.isJsonArray() && parentVal.isJsonArray()
                    && key.equals("creraces:customization")) {
                mergeCustomizationsById(parentVal.getAsJsonArray(), childVal.getAsJsonArray());
            } else {
                merged.add(key, childVal);
            }
        }

        return merged;
    }

    /** Trait categories (keys without a namespace) and some properties add to the parent's list. */
    private static boolean isAppendedList(String key) {
        return !key.contains(":") || key.endsWith("traits")
                || key.equals("creraces:starting_abilities") || key.equals("creraces:starting_items")
                || key.equals("creraces:race_addons") || key.equals("creraces:overlay_bars");
    }

    /** Replaces entries with the same id. */
    private static void mergeCustomizationsById(JsonArray parentArray, JsonArray childArray) {
        for (JsonElement childElem : childArray) {
            if (!childElem.isJsonObject())
                continue;
            JsonObject childObj = childElem.getAsJsonObject();
            String childId = GsonHelper.getNullableString(childObj, "id", null);
            if (childId == null) {
                parentArray.add(childElem);
                continue;
            }

            boolean replaced = false;
            for (int i = 0; i < parentArray.size(); i++) {
                JsonElement parentElem = parentArray.get(i);
                if (parentElem.isJsonObject()
                        && childId.equals(GsonHelper.getNullableString(parentElem.getAsJsonObject(), "id", null))) {
                    parentArray.set(i, childObj);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                parentArray.add(childElem);
            }
        }
    }

    private static List<String> parseStringList(JsonObject json, String key) {
        List<String> result = new ArrayList<>();
        if (json.has(key) && json.get(key).isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray(key)) {
                result.add(e.getAsString());
            }
        }
        return result;
    }

    /** Skips invalid ids. */
    private static List<ResourceLocation> parseIdList(JsonObject json, String key) {
        List<ResourceLocation> result = new ArrayList<>();
        for (String entry : parseStringList(json, key)) {
            ResourceLocation id = ResourceLocation.tryParse(entry);
            if (id != null)
                result.add(id);
        }
        return result;
    }

    private static List<String> parseStandardizedIdList(JsonObject json, String key) {
        List<String> result = new ArrayList<>();
        for (String entry : parseStringList(json, key)) {
            result.add(standardizeId(entry));
        }
        return result;
    }

    /** All keys of parsePassives, to find typos in creraces:passives traits. */
    public static final Set<String> PASSIVE_KEYS = Set.of(
            "creraces:can_breathe_underwater", "creraces:can_breathe_in_water", "creraces:can_breathe_in_lava",
            "creraces:can_breathe_on_land", "creraces:burns_in_sunlight", "creraces:immune_to_damage",
            "creraces:negate_effects", "creraces:water_vision", "creraces:lava_vision",
            "creraces:liquid_speed_multiplier", "creraces:unaffected_by_water", "creraces:unaffected_by_lava",
            "creraces:cannot_sprint", "creraces:bouncy", "creraces:regeneration_multiplier",
            "creraces:immune_to_knockback",
            "creraces:no_hunger", "creraces:no_hunger_drain", "creraces:fixed_hunger",
            "creraces:blocked_food_types", "creraces:allowed_food_types", "creraces:can_eat_when_full",
            "creraces:hated_by_entities", "creraces:respected_by_entities", "creraces:defended_by_entities",
            "creraces:spawn_on_death", "creraces:can_command_socials", "creraces:is_mini", "creraces:is_large",
            "creraces:can_control_turrets", "creraces:can_tinker",
            "creraces:exhaustion_multiplier", "creraces:keep_inventory", "creraces:blocked_armor",
            "creraces:max_armor", "creraces:phasing", "creraces:air_speed_multiplier",
            "creraces:experience_multiplier", "creraces:blocked_game_events", "creraces:unselectable_blocks",
            "creraces:conduit_power_on_land", "creraces:cannot_glide", "creraces:grounded", "creraces:swimming",
            "creraces:shaking", "creraces:hidden_render_layers", "creraces:insomnia_multiplier",
            "creraces:allowed_effects", "creraces:pose", "creraces:fov_multiplier", "creraces:movement_multiplier",
            "creraces:walk_on_fluids", "creraces:climbing", "creraces:falling");

    public static Race.Passives parsePassives(JsonObject p) {
        // true is once a second, a number is in ticks
        int sunlightBurnInterval = parseInterval(p, "creraces:burns_in_sunlight", 20, -1);
        // false is every tick, a number is in ticks
        int landSuffocationInterval = parseInterval(p, "creraces:can_breathe_on_land", -1, 1);

        Race.EntitySpawnData spawnOnDeath = null;
        JsonElement spawnElement = p.get("creraces:spawn_on_death");
        if (spawnElement != null && spawnElement.isJsonObject()) {
            JsonObject spawn = spawnElement.getAsJsonObject();
            spawnOnDeath = new Race.EntitySpawnData(
                    GsonHelper.getAsString(spawn, "entity_type", ""),
                    GsonHelper.getAsString(spawn, "nbt", "{}"),
                    GsonHelper.getAsInt(spawn, "count", 1));
        }

        return new Race.Passives(
                GsonHelper.getAsBoolean(p, "creraces:can_breathe_underwater", false),
                GsonHelper.getAsBoolean(p, "creraces:can_breathe_in_water", false),
                GsonHelper.getAsBoolean(p, "creraces:can_breathe_in_lava", false),
                landSuffocationInterval,
                sunlightBurnInterval,
                parseStandardizedIdList(p, "creraces:immune_to_damage"),
                parseStandardizedIdList(p, "creraces:negate_effects"),
                GsonHelper.getAsBoolean(p, "creraces:water_vision", false),
                GsonHelper.getAsBoolean(p, "creraces:lava_vision", false),
                ScalingValue.fromJson(p, "creraces:liquid_speed_multiplier", 1.0),
                GsonHelper.getAsBoolean(p, "creraces:unaffected_by_water", false),
                GsonHelper.getAsBoolean(p, "creraces:unaffected_by_lava", false),
                GsonHelper.getAsBoolean(p, "creraces:cannot_sprint", false),
                // Minimum fall in blocks, -1 for none
                GsonHelper.getAsDouble(p, "creraces:bouncy", -1),
                // 0 for none
                ScalingValue.fromJson(p, "creraces:regeneration_multiplier", 1.0),
                GsonHelper.getAsBoolean(p, "creraces:immune_to_knockback", false),
                GsonHelper.getAsBoolean(p, "creraces:no_hunger", false),
                GsonHelper.getAsBoolean(p, "creraces:no_hunger_drain", false),
                ScalingValue.fromJson(p, "creraces:fixed_hunger", 0.0),
                parseStandardizedIdList(p, "creraces:blocked_food_types"),
                parseStandardizedIdList(p, "creraces:allowed_food_types"),
                GsonHelper.getAsBoolean(p, "creraces:can_eat_when_full", false),
                parseStandardizedIdList(p, "creraces:hated_by_entities"),
                parseStandardizedIdList(p, "creraces:respected_by_entities"),
                parseStandardizedIdList(p, "creraces:defended_by_entities"),
                spawnOnDeath,
                GsonHelper.getAsBoolean(p, "creraces:can_command_socials", false),
                GsonHelper.getAsBoolean(p, "creraces:can_control_turrets", false),
                GsonHelper.getAsBoolean(p, "creraces:can_tinker", false),
                GsonHelper.getAsBoolean(p, "creraces:is_mini", false),
                GsonHelper.getAsBoolean(p, "creraces:is_large", false),
                ScalingValue.fromJson(p, "creraces:exhaustion_multiplier", 1.0),
                GsonHelper.getAsBoolean(p, "creraces:keep_inventory", false),
                parseStandardizedIdList(p, "creraces:blocked_armor"),
                parseArmorCaps(p),
                parsePhasing(p),
                ScalingValue.fromJson(p, "creraces:air_speed_multiplier", 1.0),
                ScalingValue.fromJson(p, "creraces:experience_multiplier", 1.0),
                parseStandardizedIdList(p, "creraces:blocked_game_events"),
                parseStandardizedIdList(p, "creraces:unselectable_blocks"),
                GsonHelper.getAsBoolean(p, "creraces:conduit_power_on_land", false),
                GsonHelper.getAsBoolean(p, "creraces:cannot_glide", false),
                GsonHelper.getAsBoolean(p, "creraces:grounded", false),
                GsonHelper.getAsBoolean(p, "creraces:swimming", false),
                GsonHelper.getAsBoolean(p, "creraces:shaking", false),
                parseStringList(p, "creraces:hidden_render_layers"),
                ScalingValue.fromJson(p, "creraces:insomnia_multiplier", 1.0),
                parseStandardizedIdList(p, "creraces:allowed_effects"),
                parsePose(p),
                ScalingValue.fromJson(p, "creraces:fov_multiplier", 1.0),
                parseMovement(p),
                parseStandardizedIdList(p, "creraces:walk_on_fluids"),
                parseClimbing(p),
                parseFalling(p));
    }

    /** E.g. "swimming", "crouching" or "sleeping". */
    @Nullable
    private static Pose parsePose(JsonObject p) {
        if (!p.has("creraces:pose")) {
            return null;
        }
        String name = GsonHelper.getAsString(p, "creraces:pose", "");
        try {
            return Pose.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            CreRaces.LOGGER.error("Unknown pose '{}' in creraces:pose", name);
            return null;
        }
    }

    /** {x, y, z} with 1 as the default, or one value for all. */
    private static Race.Movement parseMovement(JsonObject p) {
        JsonElement element = p.get("creraces:movement_multiplier");
        if (element == null) {
            return Race.Movement.NONE;
        }
        if (element.isJsonObject() && (element.getAsJsonObject().has("x") || element.getAsJsonObject().has("y")
                || element.getAsJsonObject().has("z"))) {
            JsonObject axes = element.getAsJsonObject();
            return new Race.Movement(ScalingValue.fromJson(axes, "x", 1.0), ScalingValue.fromJson(axes, "y", 1.0),
                    ScalingValue.fromJson(axes, "z", 1.0));
        }
        ScalingValue all = ScalingValue.fromJson(p, "creraces:movement_multiplier", 1.0);
        return new Race.Movement(all, all, all);
    }

    /** {head, chest, legs, feet}, no limit if missing. */
    private static Race.ArmorCaps parseArmorCaps(JsonObject p) {
        JsonElement element = p.get("creraces:max_armor");
        if (element == null || !element.isJsonObject()) {
            return Race.ArmorCaps.NONE;
        }
        JsonObject caps = element.getAsJsonObject();
        return new Race.ArmorCaps(GsonHelper.getAsDouble(caps, "head", -1), GsonHelper.getAsDouble(caps, "chest", -1),
                GsonHelper.getAsDouble(caps, "legs", -1), GsonHelper.getAsDouble(caps, "feet", -1));
    }

    @Nullable
    private static Race.Phasing parsePhasing(JsonObject p) {
        JsonElement element = p.get("creraces:phasing");
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject phasing = element.getAsJsonObject();
        return new Race.Phasing(parseStandardizedIdList(phasing, "blocks"),
                GsonHelper.getAsBoolean(phasing, "blacklist", false),
                ConditionRegistry.optional(phasing, "phase_down"),
                GsonHelper.getAsDouble(phasing, "view_distance", 0));
    }

    /** true, or {condition, hold, hold_condition}. */
    @Nullable
    private static Race.Climbing parseClimbing(JsonObject p) {
        JsonElement element = p.get("creraces:climbing");
        if (element != null && element.isJsonObject()) {
            JsonObject climbing = element.getAsJsonObject();
            return new Race.Climbing(ConditionRegistry.optional(climbing, "condition"),
                    GsonHelper.getAsBoolean(climbing, "hold", true),
                    ConditionRegistry.optional(climbing, "hold_condition"));
        }
        return GsonHelper.getAsBoolean(p, "creraces:climbing", false) ? new Race.Climbing(null, true, null) : null;
    }

    /** {condition, gravity, fall_damage} */
    @Nullable
    private static Race.Falling parseFalling(JsonObject p) {
        JsonElement element = p.get("creraces:falling");
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject falling = element.getAsJsonObject();
        return new Race.Falling(ConditionRegistry.optional(falling, "condition"),
                falling.has("gravity") ? ScalingValue.fromJson(falling, "gravity", 0.08) : null,
                GsonHelper.getAsBoolean(falling, "fall_damage", true));
    }

    /** A boolean or a number of ticks, -1 is off. */
    private static int parseInterval(JsonObject json, String key, int whenTrue, int whenFalse) {
        JsonElement el = json.get(key);
        if (el == null || !el.isJsonPrimitive())
            return -1;
        if (el.getAsJsonPrimitive().isBoolean())
            return el.getAsBoolean() ? whenTrue : whenFalse;
        if (el.getAsJsonPrimitive().isNumber())
            return el.getAsInt();
        return -1;
    }

    /**
     * Adds the minecraft namespace if there is none. Food categories, also written as #keyword or
     * #creraces:keyword, are returned without one.
     */
    private static String standardizeId(String id) {
        if (id.isEmpty())
            return "";
        String stripped = id.startsWith("#") ? id.substring(1) : id;
        String keyword = stripped.startsWith("creraces:") ? stripped.substring("creraces:".length()) : stripped;
        if (FOOD_CATEGORIES.stream().anyMatch(keyword::equalsIgnoreCase))
            return keyword.toLowerCase(Locale.ROOT);

        if (id.startsWith("#")) {
            return "#" + (stripped.contains(":") ? stripped : "minecraft:" + stripped);
        }
        return id.contains(":") ? id : "minecraft:" + id;
    }
}
