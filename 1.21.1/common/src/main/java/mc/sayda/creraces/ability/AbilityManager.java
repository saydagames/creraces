package mc.sayda.creraces.ability;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.architectury.utils.GameInstance;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.compat.origins.OriginsBridge;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ActionRegistry.RaceAction;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncAbilitiesPacket;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.RemoteDocConfig;
import mc.sayda.creraces.util.RemoteDocFetcher;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads abilities from data/<namespace>/abilities/ and sends them on to connected clients. */
public class AbilityManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final String FOLDER = "abilities";
    private static final Map<ResourceLocation, JsonElement> RAW_DATA = new HashMap<>();

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        CreRaces.LOGGER.info("AbilityManager: Preparing data reload...");
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> files, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        CreRaces.LOGGER.info("AbilityManager: Applying data reload ({} files found)", files.size());
        Map<ResourceLocation, JsonElement> data = OriginsBridge.withAbilities(files);
        RAW_DATA.clear();
        RAW_DATA.putAll(data);
        RemoteDocFetcher.clearCache();
        internalApply(data);
        broadcastSync();
    }

    private static void internalApply(Map<ResourceLocation, JsonElement> data) {
        AbilityRegistry.clearRemoteDocs();
        List<Ability> abilities = new ArrayList<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : data.entrySet()) {
            try {
                abilities.add(parseAbility(entry.getKey(), entry.getValue().getAsJsonObject()));
            } catch (Exception e) {
                CreRaces.LOGGER.error("Failed to load ability {}: {}", entry.getKey(), e.getMessage());
            }
        }
        AbilityRegistry.replaceAll(abilities);

        CreRaces.LOGGER.info("Applied {} abilities.", abilities.size());
    }

    private static Ability parseAbility(ResourceLocation id, JsonObject json) {
        Component name = GsonHelper.getAsText(json, "creraces:name", id.getPath());
        Component description = GsonHelper.getAsText(json, "creraces:description", "");
        // Remote docs use the description key, which only string descriptions have
        String descStr = json.has("creraces:description") && json.get("creraces:description").isJsonPrimitive()
                ? json.get("creraces:description").getAsString()
                : "";
        String typeStr = GsonHelper.getAsString(json, "creraces:type", "ACTIVE");
        String iconStr = GsonHelper.getAsString(json, "creraces:icon", "minecraft:textures/item/barrier.png");

        int cooldown = GsonHelper.getAsInt(json, "creraces:cooldown", 0);
        int cost = GsonHelper.getAsInt(json, "creraces:cost", 0);
        boolean persistent = GsonHelper.getAsBoolean(json, "creraces:persistent", false);

        List<ResourceLocation> allowedRaces = parseAllowedRaces(id, json);
        List<RaceAction> onActivate = parseActions(json, "creraces:actions");
        List<RaceAction> onDeactivate = parseActions(json, "creraces:on_deactivate");

        registerRemoteDocs(id, descStr, json);

        ResourceLocation icon = ResourceLocation.tryParse(iconStr);
        if (icon == null) {
            CreRaces.LOGGER.warn("Ability {} has malformed icon: {}. Falling back to barrier.", id, iconStr);
            icon = ResourceLocation.tryParse("minecraft:textures/item/barrier.png");
        }

        AbilityType type = AbilityType.ACTIVE;
        try {
            type = AbilityType.valueOf(typeStr.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            CreRaces.LOGGER.warn("Ability {} has unknown type: {}", id, typeStr);
        }

        Condition condition = (player, target, slot, interactionPos) -> true;
        if (json.has("creraces:condition")) {
            condition = ConditionRegistry.fromJson(json.getAsJsonObject("creraces:condition"));
        }

        String conditionFailMessage = json.has("creraces:condition_fail_message")
                ? json.get("creraces:condition_fail_message").getAsString()
                : null;

        List<OverlayBar> overlayBars = OverlayBar.listFromJson(json);
        boolean copiedByClones = GsonHelper.getAsBoolean(json, "creraces:copied_by_clones", true);

        return new Ability(id, name, description, type, icon,
                cooldown, cost, persistent, allowedRaces, onActivate, onDeactivate, condition,
                conditionFailMessage, overlayBars, copiedByClones);
    }

    /** creraces:race can be one race id or an array. */
    private static List<ResourceLocation> parseAllowedRaces(ResourceLocation id, JsonObject json) {
        List<ResourceLocation> allowedRaces = new ArrayList<>();
        if (!json.has("creraces:race"))
            return allowedRaces;

        JsonElement raceElem = json.get("creraces:race");
        List<JsonElement> entries = new ArrayList<>();
        if (raceElem.isJsonArray()) {
            raceElem.getAsJsonArray().forEach(entries::add);
        } else {
            entries.add(raceElem);
        }

        for (JsonElement e : entries) {
            String raceStr = e.getAsString();
            ResourceLocation raceId = ResourceLocation.tryParse(raceStr);
            if (raceId != null)
                allowedRaces.add(raceId);
            else
                CreRaces.LOGGER.warn("Ability {} has malformed race ID: {}", id, raceStr);
        }
        return allowedRaces;
    }

    private static List<RaceAction> parseActions(JsonObject json, String key) {
        List<RaceAction> actions = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement e : json.getAsJsonArray(key)) {
                actions.add(ActionRegistry.fromJson(e.getAsJsonObject()));
            }
        }
        return actions;
    }

    private static void registerRemoteDocs(ResourceLocation id, String descStr, JsonObject json) {
        if (json.has("creraces:wiki_page") && !json.get("creraces:wiki_page").isJsonNull()) {
            String wikiPage = json.get("creraces:wiki_page").getAsString();
            AbilityRegistry.registerRemoteDoc(id,
                    RemoteDocConfig.fromWikiPage(wikiPage, RemoteDocConfig.INFODOC_SELECTOR, descStr));
            AbilityRegistry.registerRemoteFullDoc(id,
                    RemoteDocConfig.fromWikiPage(wikiPage, RemoteDocConfig.HEADERDOC_SELECTOR, descStr));
        }

        if (json.has("creraces:remote_description")) {
            RemoteDocConfig remoteConfig =
                    RemoteDocConfig.fromJson(json.getAsJsonObject("creraces:remote_description"));
            if (remoteConfig != null) {
                AbilityRegistry.registerRemoteDoc(id, remoteConfig);
            }
        }

        if (json.has("creraces:remote_full_description")) {
            RemoteDocConfig remoteConfig =
                    RemoteDocConfig.fromJson(json.getAsJsonObject("creraces:remote_full_description"));
            if (remoteConfig != null) {
                AbilityRegistry.registerRemoteFullDoc(id, remoteConfig);
            }
        }
    }

    public static void syncFromServer(Map<ResourceLocation, JsonElement> data) {
        internalApply(data);
    }

    /** Built from the raw JSON of the last reload. */
    public static SyncAbilitiesPacket createSyncPacket() {
        Map<ResourceLocation, String> stringData = new HashMap<>();
        RAW_DATA.forEach((id, element) -> stringData.put(id, element.toString()));
        return new SyncAbilitiesPacket(stringData);
    }

    public static void broadcastSync() {
        var server = GameInstance.getServer();
        if (server == null)
            return;

        SyncAbilitiesPacket pkt = createSyncPacket();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BoundaryHandler.syncAbilitiesToPlayer(player, pkt);
        }
    }
}
