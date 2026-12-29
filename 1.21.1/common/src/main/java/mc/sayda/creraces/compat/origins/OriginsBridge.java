package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.architectury.platform.Platform;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.TrustedCommands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;

/**
 * Turns Origins addons into CreRaces races when Origins isn't installed. Runs before the ability,
 * race and item power managers, which load the result like any other files. Real files with the
 * same id take priority.
 */
public final class OriginsBridge extends SimplePreparableReloadListener<OriginsBridge.Output> {
    /** The translated files, and the commands they may run. */
    public record Output(Map<ResourceLocation, JsonObject> races, Map<ResourceLocation, JsonObject> abilities,
            Map<ResourceLocation, JsonObject> itemPowers, Map<String, Integer> commands) {
        static final Output EMPTY = new Output(Map.of(), Map.of(), Map.of(), Map.of());
    }

    private static volatile Output current = Output.EMPTY;

    /** Enabled in the config, and Origins isn't installed. */
    public static boolean isAllowed() {
        return CreRacesConfig.ORIGINS_BRIDGE_ENABLED.get() && !Platform.isModLoaded("origins");
    }

    @Override
    @Nonnull
    protected Output prepare(@Nonnull ResourceManager resources, @Nonnull ProfilerFiller profiler) {
        if (!CreRacesConfig.ORIGINS_BRIDGE_ENABLED.get()) {
            CreRaces.LOGGER.info("Origins bridge: switched off in the config");
            return Output.EMPTY;
        }
        if (Platform.isModLoaded("origins")) {
            CreRaces.LOGGER.info("Origins bridge: Origins is installed, so its addons are left to it");
            return Output.EMPTY;
        }
        if (!OriginsData.hasAddons(resources)) {
            return Output.EMPTY;
        }
        try {
            return translate(resources);
        } catch (RuntimeException e) {
            CreRaces.LOGGER.error("Origins bridge: translating the Origins addons failed", e);
            return Output.EMPTY;
        }
    }

    /** Translates the Origins data, even if the bridge is off. */
    public static Output translate(ResourceManager resources) {
        return new OriginsTranslation(OriginsData.load(resources)).run();
    }

    @Override
    protected void apply(@Nonnull Output output, @Nonnull ResourceManager resources,
            @Nonnull ProfilerFiller profiler) {
        current = output;
        TrustedCommands.replaceAll(output.commands());
    }

    public static Map<ResourceLocation, JsonElement> withRaces(Map<ResourceLocation, JsonElement> files) {
        return merged(files, current.races(), "race");
    }

    public static Map<ResourceLocation, JsonElement> withAbilities(Map<ResourceLocation, JsonElement> files) {
        return merged(files, current.abilities(), "ability");
    }

    public static Map<ResourceLocation, JsonElement> withItemPowers(Map<ResourceLocation, JsonElement> files) {
        return merged(files, current.itemPowers(), "item power");
    }

    private static Map<ResourceLocation, JsonElement> merged(Map<ResourceLocation, JsonElement> files,
            Map<ResourceLocation, JsonObject> translated, String kind) {
        if (translated.isEmpty()) {
            return files;
        }
        Map<ResourceLocation, JsonElement> all = new HashMap<>(files);
        translated.forEach((id, json) -> {
            if (all.containsKey(id)) {
                CreRaces.LOGGER.info("Origins bridge: the {} file {} is used instead of the translated one", kind, id);
            } else {
                // The managers may change these
                all.put(id, json.deepCopy());
            }
        });
        return all;
    }
}
