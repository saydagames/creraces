package mc.sayda.creraces.worldgen;

import com.google.gson.JsonElement;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which essences can form vortexes in each dimension, from
 * data/<namespace>/worldgen/vortex_blacklist/:
 * <pre>{ "minecraft:the_end": ["void", "arcane"], "creraces:fairy_realm": [] }</pre>
 * These are the allowed ones, so an empty list means none. Dimensions that aren't listed allow all.
 * Lists from several files are combined.
 */
public class VortexBlacklist extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> {
    private static final String FOLDER = "worldgen/vortex_blacklist";
    private static Map<Identifier, Set<EssenceType>> allowed = Map.of();

    @Override
    @Nonnull
    protected Map<Identifier, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<Identifier, JsonElement> data, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        Map<Identifier, Set<EssenceType>> loaded = new HashMap<>();
        for (Map.Entry<Identifier, JsonElement> file : data.entrySet()) {
            try {
                for (Map.Entry<String, JsonElement> entry : file.getValue().getAsJsonObject().entrySet()) {
                    Set<EssenceType> essences = loaded.computeIfAbsent(Identifier.parse(entry.getKey()),
                            dimension -> EnumSet.noneOf(EssenceType.class));
                    for (JsonElement essence : entry.getValue().getAsJsonArray()) {
                        essences.add(EssenceType.byId(essence.getAsString()));
                    }
                }
            } catch (RuntimeException e) {
                CreRaces.LOGGER.warn("VortexBlacklist: failed to parse {}: {}", file.getKey(), e.getMessage());
            }
        }
        allowed = Map.copyOf(loaded);
    }

    /** Empty if there are none. */
    public static List<EssenceType> allowedIn(ResourceKey<Level> dimension) {
        Set<EssenceType> listed = allowed.get(dimension.identifier());
        return listed == null ? List.of(EssenceType.values()) : List.copyOf(listed);
    }
}
