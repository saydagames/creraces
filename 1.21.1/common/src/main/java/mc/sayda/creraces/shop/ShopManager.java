package mc.sayda.creraces.shop;

import com.google.gson.JsonElement;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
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
public class ShopManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static volatile Map<ResourceLocation, Shop> shops = Map.of();

    @Nullable
    public static Shop get(ResourceLocation id) {
        return shops.get(id);
    }

    /** Sorted, for cycling through them on a Shop block. */
    public static List<ResourceLocation> ids() {
        return new ArrayList<>(shops.keySet());
    }

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, "shops");
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> data, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        Map<ResourceLocation, Shop> loaded = new TreeMap<>();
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
