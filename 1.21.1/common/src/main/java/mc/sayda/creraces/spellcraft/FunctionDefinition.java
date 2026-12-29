package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A spell function from data/&lt;namespace&gt;/spellcrafting/functions/:
 * <ul>
 * <li>{@code registry}: the spell picks an entry from it, like an effect or entity. Its price is in
 * the modifiers section with the same name</li>
 * <li>{@code strength}: its number</li>
 * <li>{@code timed}: lasts for the spell's duration, which can be forever with
 * {@code can_last_forever}</li>
 * <li>{@code toggles}: settings to turn on or off, as buttons in the composer</li>
 * <li>{@code coordinates}: the spell has a destination, as "$(x)", "$(y)" and "$(z)" (the block's
 * centre, at its bottom)</li>
 * <li>{@code target}: "entities" (default) runs it on everything the area hits, "area" once with
 * the area's geometry, for example to break blocks</li>
 * <li>{@code actions}: can use "$(entry)", "$(strength)", "$(duration)" in seconds,
 * "$(duration_ticks)", "$(blacklisted_blocks)" and the toggles' ids</li>
 * </ul>
 */
public record FunctionDefinition(ResourceLocation id, String name, @Nullable RegistryKind registry,
        StepRange strength, boolean timed, boolean canLastForever, List<Toggle> toggles, boolean coordinates,
        boolean onArea, JsonArray actions, JsonObject json) {

    /**
     * {@code label} is on the button, {@code name} is the lang key for its tooltip. "$(id)" becomes
     * {@code on} or {@code off}, true and false by default. Turning it on turns off the ones in
     * {@code excludes}.
     */
    public record Toggle(String id, String name, String label, JsonElement on, JsonElement off, List<String> excludes) {
        static Toggle fromJson(String id, JsonObject json) {
            List<String> excludes = new ArrayList<>();
            if (json.has("excludes")) {
                json.getAsJsonArray("excludes").forEach(other -> excludes.add(other.getAsString()));
            }
            return new Toggle(id,
                    GsonHelper.getAsString(json, "name", id),
                    GsonHelper.getAsString(json, "label", id.substring(0, 1)),
                    json.has("on") ? json.get("on") : new JsonPrimitive(true),
                    json.has("off") ? json.get("off") : new JsonPrimitive(false),
                    List.copyOf(excludes));
        }
    }

    public static FunctionDefinition fromJson(ResourceLocation id, JsonObject json) {
        RegistryKind registry = null;
        if (json.has("registry")) {
            String section = json.get("registry").getAsString();
            registry = RegistryKind.bySection(section);
            if (registry == null) {
                throw new IllegalArgumentException("unknown registry '" + section + "'");
            }
        }
        String target = GsonHelper.getAsString(json, "target", "entities");
        if (!target.equals("entities") && !target.equals("area")) {
            throw new IllegalArgumentException("unknown target '" + target + "' (entities, area)");
        }
        List<Toggle> toggles = new ArrayList<>();
        if (json.has("toggles")) {
            for (Map.Entry<String, JsonElement> toggle : json.getAsJsonObject("toggles").entrySet()) {
                toggles.add(Toggle.fromJson(toggle.getKey(), toggle.getValue().getAsJsonObject()));
            }
        }
        return new FunctionDefinition(id,
                GsonHelper.getAsString(json, "name", id.toString()),
                registry,
                StepRange.fromJson(json, "strength"),
                GsonHelper.getAsBoolean(json, "timed", false),
                GsonHelper.getAsBoolean(json, "can_last_forever", false),
                List.copyOf(toggles),
                GsonHelper.getAsBoolean(json, "coordinates", false),
                target.equals("area"),
                json.has("actions") ? json.getAsJsonArray("actions") : new JsonArray(),
                json);
    }

    @Nullable
    public Toggle toggle(String id) {
        for (Toggle toggle : toggles) {
            if (toggle.id().equals(id)) {
                return toggle;
            }
        }
        return null;
    }
}
