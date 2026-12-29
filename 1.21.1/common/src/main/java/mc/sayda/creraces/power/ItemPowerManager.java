package mc.sayda.creraces.power;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.architectury.utils.GameInstance;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.compat.origins.OriginsBridge;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncItemPowersPacket;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads item powers from data/<namespace>/item_powers/ and syncs them. A file has trait categories
 * like a race, and "creraces:name", "creraces:description" and "creraces:overlay_bars". The traits
 * only work while a worn or held item gives the power.
 */
public class ItemPowerManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final String FOLDER = "item_powers";
    /** Run when the power is gained or lost, so they can't check for it. */
    private static final Set<String> POWER_EVENTS = Set.of("creraces:on_power_gained", "creraces:on_power_lost");
    private static volatile Map<ResourceLocation, JsonElement> lastRawData = new HashMap<>();

    public static SyncItemPowersPacket createSyncPacket() {
        Map<ResourceLocation, String> data = new HashMap<>();
        lastRawData.forEach((id, element) -> data.put(id, element.toString()));
        return new SyncItemPowersPacket(data);
    }

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> files, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> data = OriginsBridge.withItemPowers(files);
        lastRawData = data;
        syncFromServer(data);

        MinecraftServer server = GameInstance.getServer();
        if (server != null) {
            SyncItemPowersPacket pkt = createSyncPacket();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BoundaryHandler.syncItemPowersToPlayer(player, pkt);
            }
        }
    }

    /** On the server after a reload, on clients when synced. */
    public static void syncFromServer(Map<ResourceLocation, JsonElement> data) {
        List<ItemPowerRegistry.ItemPower> powers = new ArrayList<>();
        data.forEach((id, element) -> {
            if (!element.isJsonObject()) {
                CreRaces.LOGGER.error("Item power {} is not a JSON object", id);
                return;
            }
            JsonObject json = element.getAsJsonObject();
            Component name = GsonHelper.getAsText(json, "creraces:name", id.getPath());
            Component description = GsonHelper.getAsText(json, "creraces:description", "");
            powers.add(new ItemPowerRegistry.ItemPower(id, name, description, traits(id, json),
                    OverlayBar.listFromJson(json)));
        });
        ItemPowerRegistry.replaceAll(powers);
        CreRaces.LOGGER.info("Loaded {} item powers.", powers.size());
    }

    /**
     * Trait ids get the power's id as a prefix, and their condition also checks for the power.
     * on_power_gained and on_power_lost use it as their "power" instead, unless they set one.
     */
    private static List<RaceTrait> traits(ResourceLocation power, JsonObject json) {
        JsonObject given = new JsonObject();
        given.addProperty("type", "creraces:has_power");
        given.addProperty("power", power.toString());
        List<RaceTrait> traits = new ArrayList<>();
        for (Map.Entry<String, JsonElement> category : json.entrySet()) {
            if (category.getKey().contains(":") || !category.getValue().isJsonArray()) {
                continue;
            }
            JsonArray list = category.getValue().getAsJsonArray();
            for (int index = 0; index < list.size(); index++) {
                if (!list.get(index).isJsonObject()) {
                    continue;
                }
                JsonObject trait = list.get(index).getAsJsonObject().deepCopy();
                String ownId = trait.has("id") ? trait.get("id").getAsString() : category.getKey() + "/" + index;
                trait.addProperty("id", power + "/" + ownId);
                if (!POWER_EVENTS.contains(GsonHelper.getAsString(trait, "type", ""))) {
                    trait.add("condition", withPower(given, trait.get("condition")));
                } else if (!trait.has("power")) {
                    trait.addProperty("power", power.toString());
                }
                traits.add(TraitRegistry.fromJson(trait, ownId));
            }
        }
        return traits;
    }

    /** Checks for the power, then the trait's own condition. */
    private static JsonObject withPower(JsonObject given, @Nullable JsonElement condition) {
        if (condition == null) {
            return given.deepCopy();
        }
        JsonArray both = new JsonArray();
        both.add(given.deepCopy());
        both.add(condition);
        JsonObject and = new JsonObject();
        and.addProperty("type", "creraces:and");
        and.add("conditions", both);
        return and;
    }
}
