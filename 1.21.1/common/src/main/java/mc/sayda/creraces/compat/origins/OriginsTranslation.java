package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns Origins data into races, abilities and item powers. The main layer's origins become races.
 * Each further layer adds sub-races for its origins to every race so far, which inherit from both.
 * A Backgrounds layer for example turns Kitsune into Kitsune, Kitsune (Acolyte) and Kitsune
 * (Farmer).
 */
final class OriginsTranslation {
    /** "%s (%s)", for combined names. */
    private static final String COMBINATION_KEY = "race.creraces.origins_bridge.combination";
    private static final String DEFAULT_ICON = "minecraft:player_head";
    /** The only race field that item powers have too. */
    private static final String OVERLAY_BARS = "creraces:overlay_bars";

    /** A race, with what its sub-races need. */
    private record Choice(ResourceLocation id, JsonElement name, @Nullable JsonElement passive, String icon,
            int difficulty) {
    }

    private final OriginsData data;
    private final Context context;
    private final Map<ResourceLocation, JsonObject> races = new LinkedHashMap<>();
    private final Map<ResourceLocation, JsonObject> abilities = new LinkedHashMap<>();
    private final Map<ResourceLocation, JsonObject> itemPowers = new LinkedHashMap<>();
    /** The translated origins by id. */
    private final Map<ResourceLocation, Choice> choices = new LinkedHashMap<>();

    OriginsTranslation(OriginsData data) {
        this.data = data;
        this.context = new Context(data);
    }

    OriginsBridge.Output run() {
        data.builtinAbilities.forEach((id, json) -> abilities.put(id, json.deepCopy()));

        OriginsData.Layer main = data.layers.get(OriginsData.MAIN_LAYER);
        List<OriginsData.Layer> extraLayers = data.layers.values().stream()
                .filter(layer -> layer != main && layer.enabled)
                .sorted(Comparator.comparingInt(layer -> layer.order))
                .toList();

        Set<ResourceLocation> wanted = new LinkedHashSet<>(main.origins);
        extraLayers.forEach(layer -> wanted.addAll(layer.origins));
        findPowerHolders(wanted);
        findItemPowers();

        List<Choice> picks = new ArrayList<>();
        for (ResourceLocation origin : main.origins) {
            Choice choice = translateOrigin(origin, true, main);
            if (choice != null) {
                picks.add(choice);
            }
        }
        for (OriginsData.Layer layer : extraLayers) {
            picks = addLayer(layer, picks);
        }
        translateItemPowers();

        CreRaces.LOGGER.info("Origins bridge: {} races, {} abilities and {} item powers from {} origin layers",
                races.size(), abilities.size(), itemPowers.size(), extraLayers.size() + 1);
        return new OriginsBridge.Output(Map.copyOf(races), Map.copyOf(abilities), Map.copyOf(itemPowers),
                Map.copyOf(context.trustedCommands));
    }

    /** Powers found on items. More can show up along the way. */
    private void translateItemPowers() {
        Set<ResourceLocation> done = new HashSet<>();
        boolean found = true;
        while (found) {
            found = false;
            for (ResourceLocation power : List.copyOf(context.itemPowers)) {
                if (done.add(power)) {
                    translateItemPower(power);
                    found = true;
                }
            }
        }
    }

    /** The traits only work if the player doesn't already have the power some other way. */
    private void translateItemPower(ResourceLocation id) {
        JsonObject json = data.power(id);
        JsonObject builtinTexts = data.builtinPowerTexts.get(id.getPath());
        if (json == null && !data.isBuiltinPower(id)) {
            if (data.nativeItemPower(id) == null) {
                CreRaces.LOGGER.error("Origins bridge: an item carries the power {}, which no installed pack has", id);
            }
            return;
        }
        context.origin = id;
        context.draft = new RaceDraft(id);
        context.report = new Report("item power " + id);
        context.forItem = true;
        context.originPowers.clear();
        context.originPowers.addAll(PowerTranslator.withSubPowers(id, json));
        context.grantedPowers.clear();
        try {
            PowerTranslator translator = new PowerTranslator(context);
            translator.translate(id);
            translator.finishGrants();
        } finally {
            context.forItem = false;
        }
        ConditionTranslator conditions = new ConditionTranslator(context);
        for (ResourceLocation power : context.originPowers) {
            JsonObject otherwise = conditions.heldWithoutItems(power, ConditionTranslator.SELF);
            context.draft.gate(Set.of(power), ConditionTranslator.not(otherwise));
        }

        JsonObject itemPower = new JsonObject();
        if (json != null) {
            itemPower.add("creraces:name", Context.powerName(id, json));
            itemPower.add("creraces:description", Context.powerDescription(id, json));
        } else if (builtinTexts != null && builtinTexts.has("name")) {
            itemPower.add("creraces:name", builtinTexts.get("name"));
            if (builtinTexts.has("description")) {
                itemPower.add("creraces:description", builtinTexts.get("description"));
            }
        }
        for (Map.Entry<String, JsonElement> entry : context.draft.json.entrySet()) {
            if (!entry.getKey().contains(":") || entry.getKey().equals(OVERLAY_BARS)) {
                itemPower.add(entry.getKey(), entry.getValue());
            } else {
                CreRaces.LOGGER.warn("Origins bridge: item power {}: {} only works on a race, so it is left out",
                        id, entry.getKey());
            }
        }
        context.report.summary();
        itemPowers.put(id, itemPower);
    }

    /**
     * Finds the powers on items before translating, since power_type conditions count them. The
     * translation adds any others it finds.
     */
    private void findItemPowers() {
        context.itemPowers.addAll(data.itemPowers());
        Set<ResourceLocation> scanned = new HashSet<>();
        List<ResourceLocation> toScan = new ArrayList<>(context.originsWithPower.keySet());
        toScan.addAll(context.itemPowers);
        while (!toScan.isEmpty()) {
            ResourceLocation power = toScan.remove(toScan.size() - 1);
            JsonObject json = data.power(power);
            if (scanned.add(power) && json != null) {
                Set<ResourceLocation> found = new LinkedHashSet<>();
                OriginsItemPowers.findPowers(json, found);
                found.removeAll(context.itemPowers);
                context.itemPowers.addAll(found);
                toScan.addAll(found);
            }
        }
    }

    /** Finds which origins have each power. The "power" condition becomes a check for these races. */
    private void findPowerHolders(Set<ResourceLocation> origins) {
        for (ResourceLocation origin : origins) {
            JsonObject json = data.origin(origin);
            if (json != null) {
                for (String power : Json.strings(json.get("powers"))) {
                    ResourceLocation id = ResourceLocation.tryParse(power);
                    if (id != null) {
                        for (ResourceLocation each : PowerTranslator.withSubPowers(id, data.power(id))) {
                            context.originsWithPower.computeIfAbsent(each, key -> new LinkedHashSet<>()).add(origin);
                        }
                    }
                }
            } else if (data.builtinRaces.containsKey(origin)) {
                JsonObject race = data.builtinRaces.get(origin);
                for (String key : race.keySet()) {
                    if (!key.contains(":")) {
                        context.originsWithPower.computeIfAbsent(
                                ResourceLocation.fromNamespaceAndPath(OriginsData.ORIGINS_NAMESPACE, key),
                                id -> new LinkedHashSet<>()).add(origin);
                    }
                }
                // Powers with only an ability don't have a category
                for (String ability : Json.strings(race.get("creraces:starting_abilities"))) {
                    ResourceLocation id = ResourceLocation.tryParse(ability);
                    if (id != null) {
                        context.originsWithPower.computeIfAbsent(id, key -> new LinkedHashSet<>()).add(origin);
                    }
                }
            }
        }
    }

    /**
     * Adds a sub-race to every pick for each origin in the layer. If the layer picks for the
     * player, they all inherit its origin instead.
     */
    private List<Choice> addLayer(OriginsData.Layer layer, List<Choice> picks) {
        List<Choice> options = new ArrayList<>();
        for (ResourceLocation origin : layer.origins) {
            Choice choice = choices.containsKey(origin) ? choices.get(origin) : translateOrigin(origin, false, layer);
            if (choice != null && isChoosable(origin)) {
                options.add(choice);
            }
        }
        if (options.isEmpty()) {
            return picks;
        }
        if (layer.autoChoose && options.size() == 1) {
            for (Choice pick : picks) {
                JsonObject race = races.get(pick.id());
                if (race != null) {
                    race.getAsJsonArray("creraces:parent_races").add(options.get(0).id().toString());
                } else {
                    CreRaces.LOGGER.info("Origins bridge: layer {} gives every race {}, "
                            + "but CreRaces' own {} is left as it is", layer.id, options.get(0).id(), pick.id());
                }
            }
            return picks;
        }
        List<Choice> combined = new ArrayList<>();
        for (Choice pick : picks) {
            int index = 0;
            for (Choice option : options) {
                combined.add(combine(pick, option, index++));
            }
        }
        return combined;
    }

    private boolean isChoosable(ResourceLocation origin) {
        JsonObject json = data.origin(origin);
        return json == null || !Json.bool(json, "unchoosable", false);
    }

    /** The sub-race of {@code pick} with {@code option}. */
    private Choice combine(Choice pick, Choice option, int index) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(pick.id().getNamespace(),
                pick.id().getPath() + "/" + option.id().getNamespace() + "/" + option.id().getPath());
        JsonElement name = Json.obj("translate", COMBINATION_KEY, "fallback", "%s (%s)",
                "with", Json.array(pick.name(), option.name()));
        JsonElement passive = joinText(pick.passive(), option.passive());
        int difficulty = Math.max(pick.difficulty(), option.difficulty());

        // Later parents get the first ability slots, so the pick goes last
        JsonObject race = Json.obj("creraces:parent_races", Json.array(option.id().toString(), pick.id().toString()),
                "creraces:name", name, "creraces:icon", pick.icon(), "creraces:portrait", option.icon(),
                "creraces:difficulty", difficulty, "creraces:index", index, "creraces:selectable", true);
        JsonObject optionRace = races.get(option.id());
        if (optionRace != null && optionRace.has("creraces:description")) {
            race.add("creraces:description", optionRace.get("creraces:description").deepCopy());
        }
        if (passive != null) {
            race.add("creraces:passive", passive);
        }
        races.put(id, race);
        return new Choice(id, name, passive, pick.icon(), difficulty);
    }

    @Nullable
    private static JsonElement joinText(@Nullable JsonElement first, @Nullable JsonElement second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return Json.obj("text", "", "extra", Json.array(first, "\n\n", second));
    }

    /** Null if no pack has it. */
    @Nullable
    private Choice translateOrigin(ResourceLocation id, boolean selectable, OriginsData.Layer layer) {
        if (id.equals(OriginsData.CRERACES_HUMAN)) {
            return nativeChoice(id);
        }
        JsonObject json = data.origin(id);
        if (json == null && data.builtinRaces.containsKey(id)) {
            return builtinOrigin(id);
        }
        if (json == null) {
            CreRaces.LOGGER.error("Origins bridge: layer {} lists the origin {}, which no installed pack has",
                    layer.id, id);
            return null;
        }

        JsonElement name = Context.text(json.get("name"), "origin." + id.getNamespace() + "." + id.getPath() + ".name",
                Json.pretty(id.getPath()));
        String icon = icon(json.get("icon"));
        int impact = (int) Json.number(json, 0, "impact");

        context.origin = id;
        context.draft = new RaceDraft(id);
        context.report = new Report(id.toString());
        context.originPowers.clear();
        context.grantedPowers.clear();
        List<ResourceLocation> powers = powers(id, json);
        PowerTranslator translator = new PowerTranslator(context);
        powers.forEach(translator::translate);
        translator.finishGrants();
        context.report.summary();
        if (json.has("upgrades")) {
            CreRaces.LOGGER.warn("Origins bridge: {} has upgrades to other origins, which are not supported", id);
        }

        JsonObject race = context.draft.json;
        race.add("creraces:name", name);
        race.add("creraces:description", Context.text(json.get("description"),
                "origin." + id.getNamespace() + "." + id.getPath() + ".description", ""));
        race.addProperty("creraces:icon", icon);
        race.addProperty("creraces:portrait", icon);
        race.addProperty("creraces:difficulty", impact);
        race.addProperty("creraces:index", 1000 + impact * 100 + Json.number(json, 0, "order"));
        race.addProperty("creraces:selectable", selectable && !Json.bool(json, "unchoosable", false));
        race.addProperty("creraces:gstate", "BOTH");
        race.addProperty("creraces:resource_type", "NONE");
        race.add("creraces:parent_races", new JsonArray());
        race.add("creraces:starting_abilities", Json.array(buildAbilities(icon)));
        JsonElement passive = context.draft.passiveText();
        if (passive != null) {
            race.add("creraces:passive", passive);
        }
        races.put(id, race);

        Choice choice = new Choice(id, name, passive, icon, impact);
        choices.put(id, choice);
        return choice;
    }

    /** One of our own races used as an origin, so that later layers can add sub-races to it. */
    @Nullable
    private Choice nativeChoice(ResourceLocation id) {
        JsonObject json = data.nativeRace(id);
        if (json == null) {
            CreRaces.LOGGER.error("Origins bridge: no pack has the race {}, which stands in for an origin", id);
            return null;
        }
        Choice choice = new Choice(id, raceName(id, json), null, Json.string(json, "creraces:icon", DEFAULT_ICON),
                (int) Json.number(json, 0, "creraces:difficulty"));
        choices.put(id, choice);
        return choice;
    }

    /** The origin's powers in order. Also adds them to the context, with their sub-powers. */
    private List<ResourceLocation> powers(ResourceLocation origin, JsonObject json) {
        List<ResourceLocation> powers = new ArrayList<>();
        for (String power : Json.strings(json.get("powers"))) {
            ResourceLocation id = ResourceLocation.tryParse(power);
            if (id == null) {
                CreRaces.LOGGER.error("Origins bridge: {} lists a malformed power id '{}'", origin, power);
                continue;
            }
            powers.add(id);
            context.originPowers.addAll(PowerTranslator.withSubPowers(id, data.power(id)));
        }
        return powers;
    }

    /**
     * The abilities in slot order: Origins' keys, then the built-in ones. Powers on the same key
     * share an ability but keep their own cooldowns.
     */
    private List<String> buildAbilities(String icon) {
        List<String> ids = new ArrayList<>();
        for (String key : RaceDraft.KEY_ORDER) {
            List<RaceDraft.AbilityPart> parts = context.draft.abilityParts.get(key);
            if (parts == null || parts.isEmpty()) {
                continue;
            }
            ResourceLocation id;
            JsonObject ability;
            if (parts.size() == 1) {
                RaceDraft.AbilityPart part = parts.get(0);
                id = part.power();
                ability = abilityJson(part.name(), part.description(), icon, part.cooldown(), part.persistent());
                if (part.condition() != null) {
                    ability.add("creraces:condition", part.condition());
                }
                ability.add("creraces:actions", part.actions());
            } else {
                id = ResourceLocation.fromNamespaceAndPath(context.origin.getNamespace(),
                        context.origin.getPath() + "/" + key.substring(key.lastIndexOf('.') + 1));
                ability = sharedAbility(parts, icon);
            }
            abilities.putIfAbsent(id, ability);
            ids.add(id.toString());
        }
        context.draft.builtinAbilities.forEach(id -> ids.add(id.toString()));
        return ids;
    }

    private static JsonObject abilityJson(@Nullable JsonElement name, @Nullable JsonElement description, String icon,
            int cooldown, boolean persistent) {
        JsonObject ability = Json.obj("creraces:type", "ACTIVE", "creraces:icon", icon,
                "creraces:cooldown", cooldown, "creraces:persistent", persistent);
        if (name != null) {
            ability.add("creraces:name", name);
        }
        if (description != null) {
            ability.add("creraces:description", description);
        }
        return ability;
    }

    /** Each power runs if its own condition and cooldown allow it. */
    private static JsonObject sharedAbility(List<RaceDraft.AbilityPart> parts, String icon) {
        JsonArray names = new JsonArray();
        JsonArray actions = new JsonArray();
        boolean persistent = false;
        for (RaceDraft.AbilityPart part : parts) {
            if (!names.isEmpty()) {
                names.add(" / ");
            }
            if (part.name() != null) {
                names.add(part.name());
            }
            persistent |= part.persistent();

            String cooldown = part.power().toString();
            List<JsonObject> checks = new ArrayList<>();
            checks.add(ConditionTranslator.compare(Json.element("cooldown:" + cooldown), "<=", 0));
            if (part.condition() != null) {
                checks.add(part.condition());
            }
            JsonArray run = part.actions().deepCopy();
            if (part.cooldown() > 0) {
                run.add(Json.obj("type", "creraces:modify_value", "cooldown", cooldown, "value", part.cooldown()));
            }
            actions.add(Json.obj("type", "creraces:conditional", "condition", ConditionTranslator.and(checks),
                    "if_true", run));
        }
        JsonObject ability = abilityJson(Json.obj("text", "", "extra", names), null, icon, 0, persistent);
        ability.add("creraces:actions", actions);
        return ability;
    }

    /** One of our built-in origins, with its Passive page made from the texts of its powers. */
    private Choice builtinOrigin(ResourceLocation id) {
        JsonObject race = data.builtinRaces.get(id).deepCopy();
        if (!race.has("creraces:passive")) {
            Set<String> powers = new LinkedHashSet<>();
            for (String ability : Json.strings(race.get("creraces:starting_abilities"))) {
                ResourceLocation abilityId = ResourceLocation.tryParse(ability);
                if (abilityId != null) {
                    powers.add(abilityId.getPath());
                }
            }
            race.keySet().stream().filter(key -> !key.contains(":")).forEach(powers::add);
            RaceDraft texts = new RaceDraft(id);
            for (String power : powers) {
                JsonObject text = data.builtinPowerTexts.get(power);
                if (text != null && text.has("name")) {
                    texts.describe(text.get("name"), text.get("description"));
                }
            }
            JsonElement passive = texts.passiveText();
            if (passive != null) {
                race.add("creraces:passive", passive);
            }
        }
        if (!race.has("creraces:parent_races")) {
            race.add("creraces:parent_races", new JsonArray());
        }
        races.put(id, race);

        String icon = Json.string(race, "creraces:icon", DEFAULT_ICON);
        Choice choice = new Choice(id, raceName(id, race), race.get("creraces:passive"), icon,
                (int) Json.number(race, 0, "creraces:difficulty"));
        choices.put(id, choice);
        return choice;
    }

    /**
     * As a component. A plain string in a race file is a translation key, which wouldn't be
     * translated inside other text.
     */
    private static JsonElement raceName(ResourceLocation id, JsonObject race) {
        JsonElement name = race.get("creraces:name");
        if (name == null) {
            return Json.obj("translate", "race." + id.getNamespace() + "." + id.getPath() + ".name",
                    "fallback", Json.pretty(id.getPath()));
        }
        return name.isJsonPrimitive() ? Json.obj("translate", name.getAsString()) : name;
    }

    /** Takes an id, or an item stack with "item" or "id". */
    private static String icon(@Nullable JsonElement icon) {
        if (icon != null && icon.isJsonPrimitive()) {
            return Json.id(icon.getAsString());
        }
        if (icon != null && icon.isJsonObject()) {
            String item = Json.string(icon.getAsJsonObject(), "item", Json.string(icon.getAsJsonObject(), "id", ""));
            if (!item.isEmpty()) {
                return Json.id(item);
            }
        }
        return DEFAULT_ICON;
    }
}
