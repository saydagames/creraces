package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The race being built from an origin. */
final class RaceDraft {
    /** In the order they take ability slots. */
    static final List<String> KEY_ORDER = List.of("key.origins.primary_active", "key.origins.secondary_active",
            "key.origins.ternary_active", "key.origins.quaternary_active");

    /** A power's part of an ability, since several powers can share a key. */
    record AbilityPart(ResourceLocation power, @Nullable JsonElement name, @Nullable JsonElement description,
            int cooldown, JsonArray actions, @Nullable JsonObject condition, boolean persistent) {
    }

    final ResourceLocation id;
    final JsonObject json = new JsonObject();
    final Map<String, List<AbilityPart>> abilityParts = new LinkedHashMap<>();
    /** Abilities reused from our built-in origins. */
    final List<ResourceLocation> builtinAbilities = new ArrayList<>();
    private final JsonArray passiveText = new JsonArray();
    private final Map<ResourceLocation, Integer> traitCounts = new LinkedHashMap<>();

    RaceDraft(ResourceLocation id) {
        this.id = id;
    }

    /** The power's id plus a number. */
    String traitId(ResourceLocation power) {
        int index = traitCounts.merge(power, 1, Integer::sum) - 1;
        return power + "/" + index;
    }

    void trait(String category, JsonObject trait) {
        JsonElement list = json.get(category);
        if (list == null || !list.isJsonArray()) {
            list = new JsonArray();
            json.add(category, list);
        }
        list.getAsJsonArray().add(trait);
    }

    /** Adds passives as a trait, to give them a condition. */
    void passives(String category, ResourceLocation power, JsonObject passives, @Nullable JsonObject condition) {
        JsonObject trait = Json.obj("id", traitId(power), "type", "creraces:passives");
        passives.entrySet().forEach(entry -> trait.add(entry.getKey(), entry.getValue()));
        if (condition != null) {
            trait.add("condition", condition);
        }
        trait(category, trait);
    }

    /**
     * Adds a condition to everything from these powers, for the ones that can be granted and
     * revoked. Finds traits by their id (see traitId).
     */
    void gate(Set<ResourceLocation> powers, JsonObject condition) {
        Set<String> prefixes = new HashSet<>();
        powers.forEach(power -> prefixes.add(power + "/"));
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (!entry.getValue().isJsonArray()) {
                continue;
            }
            for (JsonElement element : entry.getValue().getAsJsonArray()) {
                if (!element.isJsonObject() || !element.getAsJsonObject().has("id")) {
                    continue;
                }
                JsonObject trait = element.getAsJsonObject();
                String id = trait.get("id").getAsString();
                if (prefixes.contains(id.substring(0, id.lastIndexOf('/') + 1))) {
                    JsonElement own = trait.get("condition");
                    trait.add("condition", own != null && own.isJsonObject()
                            ? ConditionTranslator.and(List.of(condition, own.getAsJsonObject()))
                            : condition);
                }
            }
        }
        for (List<AbilityPart> parts : abilityParts.values()) {
            parts.replaceAll(part -> !powers.contains(part.power()) ? part
                    : new AbilityPart(part.power(), part.name(), part.description(), part.cooldown(), part.actions(),
                            ConditionTranslator.both(condition, part.condition()), part.persistent()));
        }
    }

    void listEntry(String key, JsonElement value) {
        JsonElement list = json.get(key);
        if (list == null || !list.isJsonArray()) {
            list = new JsonArray();
            json.add(key, list);
        }
        list.getAsJsonArray().add(value);
    }

    void scale(String field, double value) {
        JsonElement scale = json.get("creraces:scale");
        if (scale == null || !scale.isJsonObject()) {
            scale = new JsonObject();
            json.add("creraces:scale", scale);
        }
        scale.getAsJsonObject().addProperty(field, value);
    }

    void ability(String key, AbilityPart part) {
        abilityParts.computeIfAbsent(key, k -> new ArrayList<>()).add(part);
    }

    /** Adds a power to the Passive page. */
    void describe(JsonElement name, @Nullable JsonElement description) {
        if (!passiveText.isEmpty()) {
            passiveText.add("\n\n");
        }
        JsonObject title = name.isJsonObject() ? name.getAsJsonObject().deepCopy() : Json.obj("text", name);
        title.addProperty("bold", true);
        passiveText.add(title);
        if (description != null) {
            passiveText.add("\n");
            passiveText.add(description);
        }
    }

    /** Null if no power is visible. */
    @Nullable
    JsonElement passiveText() {
        if (passiveText.isEmpty()) {
            return null;
        }
        return Json.obj("text", "", "extra", passiveText.deepCopy());
    }
}
