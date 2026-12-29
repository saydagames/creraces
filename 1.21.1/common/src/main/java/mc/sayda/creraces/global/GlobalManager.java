package mc.sayda.creraces.global;

import com.google.gson.JsonElement;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.TreeMap;

/** Loads global event handlers from data/<namespace>/globals/. Only needed on the server. */
public class GlobalManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final String FOLDER = "globals";

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> data, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        GlobalRegistry.clear();
        GlobalDispatcher.clearFailureLog();

        // They run in this order, so sort them by id
        int count = 0;
        for (Map.Entry<ResourceLocation, JsonElement> entry : new TreeMap<>(data).entrySet()) {
            try {
                GlobalHandler handler = GlobalHandler.fromJson(entry.getKey(), entry.getValue().getAsJsonObject());
                GlobalRegistry.register(handler);
                count++;
            } catch (Exception e) {
                CreRaces.LOGGER.error("Failed to load global handler {}: {}", entry.getKey(), e.getMessage());
            }
        }

        CreRaces.LOGGER.info("GlobalManager: loaded {} global handlers", count);
    }
}
