package mc.sayda.creraces.engine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads action templates from data/&lt;namespace&gt;/templates, lists of actions that the template
 * action runs with arguments. "$(name)" in a string is replaced by an argument. A string that is
 * only "$(name)" becomes the argument's JSON value, so it can also be a number or object.
 */
public class TemplateManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final String FOLDER = "templates";
    private static final Map<ResourceLocation, JsonObject> TEMPLATES = new HashMap<>();
    /** Goes up on reload, for template actions to update. */
    private static int generation;

    @Nullable
    public static JsonObject get(ResourceLocation id) {
        return TEMPLATES.get(id);
    }

    public static int generation() {
        return generation;
    }

    @Override
    @Nonnull
    protected Map<ResourceLocation, JsonElement> prepare(@Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        return GsonHelper.getJsonFiles(resourceManager, FOLDER);
    }

    @Override
    protected void apply(@Nonnull Map<ResourceLocation, JsonElement> data, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        TEMPLATES.clear();
        data.forEach((id, json) -> {
            if (json.isJsonObject() && json.getAsJsonObject().has("actions")) {
                TEMPLATES.put(id, json.getAsJsonObject());
            } else {
                CreRaces.LOGGER.error("Template {} needs an \"actions\" list", id);
            }
        });
        generation++;
        CreRaces.LOGGER.info("TemplateManager: loaded {} action templates", TEMPLATES.size());
    }
}
