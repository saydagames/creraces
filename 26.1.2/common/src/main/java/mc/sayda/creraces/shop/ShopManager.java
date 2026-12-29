package mc.sayda.creraces.shop;

import com.google.gson.JsonElement;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Loads shops from data/&lt;namespace&gt;/shops/. Not synced, clients get the offers when they open one. */
public class ShopManager extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> {
    private static volatile Map<Identifier, Shop> shops = Map.of();

    @Nullable
    public static Shop get(Identifier id) {
        return shops.get(id);
    }

    /** Sorted, for cycling through them on a Shop block. */
    public static List<Identifier> ids() {
        return new ArrayList<>(shops.keySet());
    }

    @Override
    @Nonnull
    protected Map<Identifier, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, "shops");
    }

    @Override
    protected void apply(@Nonnull Map<Identifier, JsonElement> data, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        Map<Identifier, Shop> loaded = new TreeMap<>();
        data.forEach((id, json) -> {
            try {
                loaded.put(id, Shop.fromJson(id, json.getAsJsonObject()));
            } catch (RuntimeException e) {
                // Skip broken shops
                CreRaces.LOGGER.error("Failed to load shop {}: {}", id, e.getMessage());
            }
        });
        shops = loaded;
        CreRaces.LOGGER.info("Loaded {} shops.", loaded.size());
    }
}
