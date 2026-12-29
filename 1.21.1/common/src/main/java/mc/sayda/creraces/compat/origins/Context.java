package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * State shared by the translators: the Origins data, the current origin and power, and what is
 * collected along the way.
 */
final class Context {
    /** Apoli's default for execute_command.permission_level. Addons can't change it. */
    static final int COMMAND_LEVEL = 2;

    final OriginsData data;
    /** Commands from the addons and the permission level they run at. */
    final Map<String, Integer> trustedCommands = new HashMap<>();
    /** The origins that have each power, including sub-powers. */
    final Map<ResourceLocation, Set<ResourceLocation>> originsWithPower = new HashMap<>();

    Report report;
    RaceDraft draft;
    ResourceLocation origin;
    /** The current origin's powers, including sub-powers. */
    final Set<ResourceLocation> originPowers = new LinkedHashSet<>();
    /** Powers granted or revoked by the current origin. Their traits check a state (see grantState). */
    final Set<ResourceLocation> grantedPowers = new LinkedHashSet<>();
    ResourceLocation power;
    /** True for actions that run on selection or respawn. */
    boolean inSelectionCallback;
    /** Powers on items, which become CreRaces item powers. */
    final Set<ResourceLocation> itemPowers = new LinkedHashSet<>();
    /** Item powers have no ability slots, so their keys become on_key traits. */
    boolean forItem;

    Context(OriginsData data) {
        this.data = data;
    }

    void trustCommand(String command) {
        trustedCommands.put(command, COMMAND_LEVEL);
    }

    ResourceLocation resolvePower(String reference) {
        return resolvePower(reference, power);
    }

    /**
     * Resolves an id like Origins does. A '*' stands for the file's own namespace or path, so
     * "*:*_marks" in ns:kit means ns:kit_marks. Sub-powers use the file of their "multiple" parent.
     */
    ResourceLocation resolvePower(String reference, @Nullable ResourceLocation from) {
        String id = reference;
        if (reference.contains("*")) {
            if (from == null) {
                throw Unsupported.unknown("'" + reference + "' has a '*' outside a power file");
            }
            ResourceLocation file = data.powerFile(from);
            int colon = reference.indexOf(':');
            String namespace = colon < 0 ? "minecraft" : reference.substring(0, colon);
            String path = reference.substring(colon + 1);
            id = namespace.replace("*", file.getNamespace()) + ":" + path.replace("*", file.getPath());
        }
        ResourceLocation resolved = ResourceLocation.tryParse(id);
        if (resolved == null) {
            throw Unsupported.unknown("malformed power id '" + reference + "'");
        }
        return resolved;
    }

    /** Named after the entity_set power. */
    String entitySet(JsonObject json) {
        return resolvePower(Json.string(json, "set", "")).toString();
    }

    /**
     * The powers granted with this "source" by the origin's powers and the ones they grant. The
     * origin itself is the source of its own powers.
     */
    Set<ResourceLocation> powersFrom(ResourceLocation source) {
        if (source.equals(origin)) {
            return new LinkedHashSet<>(originPowers);
        }
        Set<ResourceLocation> found = new LinkedHashSet<>();
        Set<ResourceLocation> read = new HashSet<>();
        Deque<ResourceLocation> toRead = new ArrayDeque<>(originPowers);
        while (!toRead.isEmpty()) {
            ResourceLocation id = toRead.pop();
            JsonObject json = read.add(id) ? power(id) : null;
            if (json != null) {
                findGrants(json, id, source, found, toRead);
            }
        }
        return found;
    }

    /** Finds grant_power actions anywhere in the JSON. */
    private void findGrants(JsonElement element, ResourceLocation from, ResourceLocation source,
            Set<ResourceLocation> found, Deque<ResourceLocation> toRead) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(part -> findGrants(part, from, source, found, toRead));
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }
        JsonObject json = element.getAsJsonObject();
        if (Json.type(json).equals("grant_power")) {
            try {
                ResourceLocation power = resolvePower(Json.string(json, "power", ""), from);
                toRead.add(power);
                if (source.equals(ResourceLocation.tryParse(Json.string(json, "source", "")))) {
                    found.add(power);
                }
            } catch (Unsupported e) {
                // Reported when the grant is translated
            }
        }
        json.entrySet().forEach(entry -> findGrants(entry.getValue(), from, source, found, toRead));
    }

    /** Null for Origins' own powers (see OriginsData). */
    @Nullable
    JsonObject power(ResourceLocation id) {
        return data.power(id);
    }

    /** The particle's id, or with options all of it in vanilla's format. */
    JsonElement particle(@Nullable JsonElement particle) {
        if (particle == null || !particle.isJsonObject()) {
            return Json.element(Json.id(particle != null && particle.isJsonPrimitive() ? particle.getAsString() : ""));
        }
        JsonObject object = particle.getAsJsonObject();
        String id = Json.id(Json.string(object, "type", ""));
        if (object.size() == 1) {
            return Json.element(id);
        }
        JsonObject full = VersionBits.particle(id, object);
        if (full == null) {
            report.approximated("the particle's options, such as its colour, are left off");
            return Json.element(id);
        }
        return full;
    }

    /** For the value of toggles, resources and stacking effects. */
    static String state(ResourceLocation power) {
        return power.toString();
    }

    /** 1 is granted, -1 revoked and 0 unchanged. */
    static String grantState(ResourceLocation power) {
        return power + "/granted";
    }

    /** Strings with spaces are plain text, others are treated as translation keys. */
    static JsonElement text(@Nullable JsonElement origins, String fallbackKey, String fallbackText) {
        if (origins == null || origins.isJsonNull()) {
            return Json.obj("translate", fallbackKey, "fallback", fallbackText);
        }
        if (origins.isJsonPrimitive()) {
            String text = origins.getAsString();
            return text.contains(" ") ? Json.obj("text", text) : Json.obj("translate", text, "fallback", text);
        }
        return origins;
    }

    /** The power's name, or its translation key with the path as a fallback. */
    static JsonElement powerName(ResourceLocation power, JsonObject json) {
        return text(json.get("name"), "power." + power.getNamespace() + "." + power.getPath() + ".name",
                Json.pretty(power.getPath()));
    }

    static JsonElement powerDescription(ResourceLocation power, JsonObject json) {
        return text(json.get("description"),
                "power." + power.getNamespace() + "." + power.getPath() + ".description", "");
    }
}
