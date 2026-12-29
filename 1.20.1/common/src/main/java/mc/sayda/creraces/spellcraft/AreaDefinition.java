package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * A spell area from data/&lt;namespace&gt;/spellcrafting/areas/:
 * <ul>
 * <li>{@code preview}: how the composer draws it</li>
 * <li>{@code size}: its number, usually a radius or length</li>
 * <li>{@code origin_height}: moves the start up, for example to the caster's chest.
 * {@code aim_height} is the same for aimed spots, and defaults to it</li>
 * <li>{@code placement}: "relative" for a spot around the caster, "aimed" for where they look. Just
 * "relative" by default, if empty it always starts on the caster</li>
 * <li>{@code needs_caster}: only for the caster, like "self". Spell Stones can't cast these</li>
 * <li>{@code actions}: the actions to find what it hits, with "$(entity_functions)" and
 * "$(block_functions)" for the functions to run there</li>
 * <li>{@code geometry}: the shape for block and area functions</li>
 * <li>{@code particles}: the actions for each particle, with "$(particle)"</li>
 * </ul>
 * All of them can use "$(size)" and "$(origin)".
 */
public record AreaDefinition(ResourceLocation id, String name, String preview, StepRange size, double originHeight,
        double aimHeight, boolean relative, boolean aimed, boolean needsCaster, JsonArray actions, JsonObject geometry,
        @Nullable JsonObject particles, JsonObject json) {
    public static AreaDefinition fromJson(ResourceLocation id, JsonObject json) {
        boolean relative = !json.has("placement");
        boolean aimed = false;
        if (json.has("placement")) {
            for (JsonElement mode : json.getAsJsonArray("placement")) {
                switch (mode.getAsString()) {
                    case "relative" -> relative = true;
                    case "aimed" -> aimed = true;
                    default -> throw new JsonParseException("unknown placement '" + mode.getAsString()
                            + "' (relative, aimed)");
                }
            }
        }
        double originHeight = GsonHelper.getAsDouble(json, "origin_height", 0);
        return new AreaDefinition(id,
                GsonHelper.getAsString(json, "name", id.toString()),
                GsonHelper.getAsString(json, "preview", "sphere"),
                StepRange.fromJson(json, "size"),
                originHeight,
                GsonHelper.getAsDouble(json, "aim_height", originHeight),
                relative,
                aimed,
                GsonHelper.getAsBoolean(json, "needs_caster", false),
                json.has("actions") ? json.getAsJsonArray("actions") : new JsonArray(),
                json.has("geometry") ? json.getAsJsonObject("geometry") : new JsonObject(),
                json.has("particles") ? json.getAsJsonObject("particles") : null,
                json);
    }

    /** Whether it can start somewhere else than on the caster. */
    public boolean movable() {
        return relative || aimed;
    }
}
