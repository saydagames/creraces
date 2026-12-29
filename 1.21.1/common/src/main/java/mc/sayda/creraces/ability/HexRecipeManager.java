package mc.sayda.creraces.ability;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.utils.GameInstance;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncResearchRecipesPacket;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Loads the research recipes from data/<namespace>/research_recipes/ and syncs them to clients. */
public class HexRecipeManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final String FOLDER = "research_recipes";
    // Replaced whole on every load or sync, other threads read these
    private static volatile List<HexRecipe> recipes = List.of();
    /** Each recipe's JSON, as sent to clients. */
    private static volatile Map<ResourceLocation, String> sources = Map.of();
    private static final List<Runnable> SYNC_LISTENERS = new CopyOnWriteArrayList<>();

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> data, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        Map<ResourceLocation, String> json = new HashMap<>();
        data.forEach((id, element) -> json.put(id, element.toString()));
        replace(json);
        CreRaces.LOGGER.info("HexRecipeManager: loaded {} hex recipes", recipes.size());

        MinecraftServer server = GameInstance.getServer();
        if (server != null) {
            SyncResearchRecipesPacket packet = createSyncPacket();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BoundaryHandler.syncResearchRecipesToPlayer(player, packet);
            }
        }
    }

    public static SyncResearchRecipesPacket createSyncPacket() {
        return new SyncResearchRecipesPacket(sources);
    }

    /** Replaces the client's recipes with the server's. */
    public static void syncFromServer(Map<ResourceLocation, String> json) {
        replace(json);
        SYNC_LISTENERS.forEach(Runnable::run);
    }

    /** Runs after every sync from a server, on the client thread. */
    public static void addSyncListener(Runnable listener) {
        SYNC_LISTENERS.add(listener);
    }

    private static void replace(Map<ResourceLocation, String> json) {
        Map<ResourceLocation, HexRecipe> parsed = parseAll(json);
        Map<ResourceLocation, String> kept = new HashMap<>(json);
        kept.keySet().retainAll(parsed.keySet());
        recipes = List.copyOf(parsed.values());
        sources = Map.copyOf(kept);
    }

    /** Parses the recipes, sorted by id. Broken ones are logged and skipped. */
    public static Map<ResourceLocation, HexRecipe> parseAll(Map<ResourceLocation, String> json) {
        Map<ResourceLocation, HexRecipe> parsed = new TreeMap<>();
        json.forEach((id, text) -> {
            try {
                HexRecipe recipe = parse(JsonParser.parseString(text).getAsJsonObject());
                parsed.put(id, recipe);
                CreRaces.LOGGER.debug("HexRecipeManager: loaded recipe for {}", recipe.result());
            } catch (Exception e) {
                CreRaces.LOGGER.warn("HexRecipeManager: failed to parse {}: {}", id, e.getMessage());
            }
        });
        return parsed;
    }

    private static HexRecipe parse(JsonObject obj) {
        HexRecipe.Result result = parseResult(obj);

        JsonArray patternArr = obj.getAsJsonArray("pattern");
        Map<HexPos, EssenceType> rawPattern = new HashMap<>();
        for (JsonElement el : patternArr) {
            JsonObject cell = el.getAsJsonObject();
            int q = cell.get("q").getAsInt();
            int r = cell.get("r").getAsInt();
            EssenceType essence = EssenceType.byId(cell.get("essence").getAsString());
            rawPattern.put(new HexPos(q, r), essence);
        }

        boolean positioned = obj.has("positioned") && obj.get("positioned").getAsBoolean();
        Map<HexPos, EssenceType> storedPattern = positioned ? rawPattern : HexRecipe.normalize(rawPattern);
        return new HexRecipe(result, storedPattern, positioned);
    }

    private static HexRecipe.Result parseResult(JsonObject obj) {
        for (ComponentKind kind : ComponentKind.values()) {
            if (obj.has(kind.id())) {
                return new HexRecipe.ComponentResult(kind,
                        ResourceLocation.parse(GsonHelper.getAsString(obj, kind.id())));
            }
        }
        ResourceLocation ability = ResourceLocation.parse(GsonHelper.getAsString(obj, "ability"));
        int level = obj.has("level") ? obj.get("level").getAsInt() : 1;
        return new HexRecipe.AbilityResult(ability, level);
    }

    /** Every recipe, sorted by id. */
    public static List<HexRecipe> recipes() {
        return recipes;
    }

    public static Map<ResourceLocation, String> sources() {
        return sources;
    }

    /** The recipe on the grid that can be written onto {@code blank}. */
    public static Optional<HexRecipe> match(Map<HexPos, EssenceType> grid, ItemStack blank) {
        if (grid.isEmpty()) return Optional.empty();
        return recipes.stream().filter(r -> r.result().fits(blank) && r.matches(grid)).findFirst();
    }

    /** The recipe that made {@code written}. */
    public static Optional<HexRecipe> findFor(ItemStack written) {
        return recipes.stream().filter(r -> r.result().wrote(written)).findFirst();
    }
}
