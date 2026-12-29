package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Translates Origins conditions. Entity conditions check "self", the player, or "target", the other
 * entity in a hit, kill or use. Conditions that can't be translated throw {@link Unsupported}, and
 * their power is left out.
 */
final class ConditionTranslator {
    static final String SELF = "self";
    static final String TARGET = "target";
    /** Vanilla's highest is 25, for the age of kelp and vines. */
    private static final int HIGHEST_BLOCK_STATE_NUMBER = 31;

    /** Always true: an empty "and". */
    static JsonObject always() {
        return Json.obj("type", "creraces:and", "conditions", new JsonArray());
    }

    /** Always false: an empty "or". */
    static JsonObject never() {
        return Json.obj("type", "creraces:or", "conditions", new JsonArray());
    }

    private final Context context;

    ConditionTranslator(Context context) {
        this.context = context;
    }

    static JsonObject not(JsonObject condition) {
        return Json.obj("type", "creraces:not", "condition", condition);
    }

    static JsonObject and(List<JsonObject> conditions) {
        if (conditions.size() == 1) {
            return conditions.get(0);
        }
        return Json.obj("type", "creraces:and", "conditions", Json.array(conditions));
    }

    static JsonObject or(List<JsonObject> conditions) {
        if (conditions.size() == 1) {
            return conditions.get(0);
        }
        return Json.obj("type", "creraces:or", "conditions", Json.array(conditions));
    }

    /** Either one can be null. */
    @Nullable
    static JsonObject both(@Nullable JsonObject first, @Nullable JsonObject second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return and(List.of(first, second));
    }

    static JsonObject compare(JsonElement value, String operator, Object to) {
        return Json.obj("type", "creraces:compare", "value", value, "operator", operator, "to", Json.element(to));
    }

    static JsonElement stat(String stat, String entity) {
        return entity.equals(SELF) ? Json.element(stat) : Json.obj("scales_with", stat, "entity", entity);
    }

    /** Checks the event's item. Null if any item passes. */
    @Nullable
    JsonObject eventItem(@Nullable JsonElement itemCondition) {
        ItemMatch match = ItemMatch.of(itemCondition, context);
        if (match.matchesAnything()) {
            return null;
        }
        return match.condition(keys -> Json.merge(Json.obj("type", "creraces:event_item"), keys),
                Json.obj("type", "creraces:smeltable", "event_item", true));
    }

    // ---- Entity conditions ----

    @Nullable
    JsonObject entity(@Nullable JsonElement condition, String entity) {
        if (condition == null || !condition.isJsonObject()) {
            return null;
        }
        JsonObject json = condition.getAsJsonObject();
        JsonObject result = entityCondition(json, entity);
        return Json.bool(json, "inverted", false) ? not(result) : result;
    }

    private JsonObject entityCondition(JsonObject json, String entity) {
        String type = Json.type(json);
        JsonObject meta = meta(type, json, entity, this::entity);
        if (meta != null) {
            return meta;
        }
        return switch (type) {
            case "sneaking" -> flag("creraces:sneaking", entity);
            case "on_fire" -> flag("creraces:burning", entity);
            case "in_rain" -> flag("creraces:exposed_to_rain", entity);
            case "exposed_to_sun" -> flag("creraces:in_sunlight", entity);
            case "moving" -> {
                if (!Json.bool(json, "horizontally", true) || !Json.bool(json, "vertically", true)) {
                    context.report.approximated("moving any way counts");
                }
                yield flag("creraces:moving", entity);
            }
            case "sprinting" -> flag("creraces:sprinting", entity);
            case "creative_flying" -> flag("creraces:flying", entity);
            case "fall_flying" -> {
                context.report.approximated("gliding with an elytra is checked as flying");
                yield flag("creraces:flying", entity);
            }
            case "in_thunderstorm" -> and(List.of(Json.obj("type", "creraces:weather", "weather", "thunder"),
                    flag("creraces:exposed_to_rain", entity)));
            case "daytime" -> Json.obj("type", "creraces:time", "min", 0, "max", 12999);
            case "time_of_day" -> timeOfDay(json);
            case "swimming" -> {
                context.report.approximated("\"swimming\" is checked as being in water");
                yield flag("creraces:in_water", entity);
            }
            case "submerged_in", "fluid_height" -> fluid(json, entity);
            case "health" -> compareStat(json, "resource:health", entity);
            case "food_level" -> compareStat(json, "resource:food", entity);
            case "saturation_level" -> compareStat(json, "resource:saturation", entity);
            case "air" -> compareStat(json, "resource:air", entity);
            case "relative_health" -> compare(stat("resource:health", entity), operator(json),
                    Json.obj("scales_with", "minecraft:generic.max_health", "entity", entity,
                            "factor", Json.number(json, 0, "compare_to")));
            case "attribute" -> {
                String written = Json.id(Json.string(json, "attribute", ""));
                String attribute = attribute(written);
                if (attribute == null) {
                    throw Unsupported.feature("the attribute " + written + ", which no installed mod adds,");
                }
                yield compareStat(json, attribute, entity);
            }
            case "status_effect" -> statusEffect(json, entity);
            case "biome" -> biome(json, entity);
            case "dimension" -> Json.obj("type", "creraces:dimension", "dimension",
                    Json.id(Json.string(json, "dimension", "")), "entity", entity);
            case "entity_group" -> Json.obj("type", "creraces:entity_type", "mob_type",
                    Json.string(json, "group", "default"), "entity", entity);
            case "entity_type" -> Json.obj("type", "creraces:entity_type", "entity_type",
                    Json.id(Json.string(json, "entity_type", "")), "entity", entity);
            case "in_tag" -> Json.obj("type", "creraces:entity_type", "entity_type",
                    "#" + Json.id(Json.string(json, "tag", "")), "entity", entity);
            case "equipped_item" -> equippedItem(json, entity);
            case "enchantment" -> {
                if (!Json.string(json, "calculation", "sum").equalsIgnoreCase("max")) {
                    context.report.approximated("the best piece's level counts, not all of them added up");
                }
                yield compare(stat("enchantment(" + Json.id(Json.string(json, "enchantment", "")) + ", any)", entity),
                        operator(json), Json.number(json, 0, "compare_to"));
            }
            case "resource" -> {
                requireSelf(entity, "a power's value");
                yield resource(json);
            }
            case "power_active" -> {
                requireSelf(entity, "whether a power is active");
                yield powerActive(json);
            }
            case "power" -> hasPower(json, entity);
            case "power_type" -> hasPowerType(json, entity);
            case "origin" -> Json.obj("type", "creraces:race", "races", Json.array(originRace(json)), "entity", entity);
            case "living", "exists" -> always();
            case "distance_from_coordinates", "distance_from_spawn" -> distanceFromCoordinates(json, entity,
                    type.equals("distance_from_spawn"));
            case "fall_distance" -> compareStat(json, "resource:fall_distance", entity);
            case "invisible" -> {
                context.report.approximated("\"invisible\" is checked as having Invisibility");
                yield Json.obj("type", "creraces:has_effect", "effect", "minecraft:invisibility", "entity", entity);
            }
            case "glowing" -> {
                context.report.approximated("\"glowing\" is checked as having Glowing");
                yield Json.obj("type", "creraces:has_effect", "effect", "minecraft:glowing", "entity", entity);
            }
            case "on_block" -> onBlock(json, entity);
            case "in_block" -> blockAt(json.get("block_condition"), Json.obj("from", entity));
            case "in_block_anywhere" -> {
                if (json.has("comparison") || json.has("compare_to")) {
                    context.report.approximated("one touching block is enough");
                }
                yield Json.obj("type", "creraces:in_block", "block",
                        Json.array(blockMatchers(json.get("block_condition"))), "entity", entity);
            }
            case "climbing" -> flag("creraces:climbing", entity);
            case "collided_horizontally" -> flag("creraces:horizontal_collision", entity);
            case "in_snow" -> flag("creraces:in_powder_snow", entity);
            case "tamed" -> flag("creraces:tamed", entity);
            case "elytra_flight_possible" -> elytraFlightPossible(json, entity);
            case "using_effective_tool" -> flag("creraces:using_effective_tool", entity);
            case "riding", "riding_recursive", "riding_root" -> riding(json, entity, "creraces:riding");
            case "passenger", "passenger_recursive" -> riding(json, entity, "creraces:has_passengers");
            case "brightness" -> compareStat(json, "brightness", entity);
            case "xp_levels" -> compareStat(json, "experience_level", entity);
            case "xp_points" -> compareStat(json, "experience_points", entity);
            case "gamemode" -> Json.obj("type", "creraces:gamemode", "gamemode",
                    Json.string(json, "gamemode", "survival"), "entity", entity);
            case "nbt" -> Json.obj("type", "creraces:nbt", "nbt", Json.snbt(json.get("nbt")), "entity", entity);
            case "predicate" -> Json.obj("type", "creraces:predicate", "predicate",
                    Json.id(Json.string(json, "predicate", "")), "entity", entity);
            case "scoreboard" -> Json.obj("type", "creraces:scoreboard",
                    "objective", Json.string(json, "objective", ""), "operator", operator(json),
                    "value", Json.number(json, 0, "compare_to"), "entity", entity);
            case "has_command_tag" -> commandTag(json, entity);
            case "advancement" -> {
                requireSelf(entity, "an advancement");
                yield Json.obj("type", "creraces:advancement",
                        "advancement", Json.id(Json.string(json, "advancement", "")));
            }
            case "command" -> {
                requireSelf(entity, "a command");
                String command = Json.string(json, "command", "");
                context.trustCommand(command);
                yield Json.obj("type", "creraces:command_result", "command", command,
                        "permission_level", Context.COMMAND_LEVEL,
                        "operator", operator(json), "value", Json.number(json, 0, "compare_to"));
            }
            case "block_collision" -> blockCollision(json, entity);
            case "block_in_radius" -> blockInRadius(json, entity);
            case "entity_in_radius" -> entityInRadius(json, entity);
            case "inventory" -> inventory(json, entity);
            case "using_item" -> usingItem(json, entity);
            case "raycast" -> raycast(json, entity);
            case "ability" -> playerAbility(json, entity);
            case "exposed_to_sky" -> blockFlag("sky", Json.obj("from", entity));
            case "set_size", "entity_set_size" -> compareStat(json, "entity_set:" + context.entitySet(json), entity);
            default -> throw Unsupported.unknown("unknown entity condition \"" + Json.fullType(json) + "\"");
        };
    }

    private interface Translate {
        @Nullable
        JsonObject apply(JsonElement condition, String entity);
    }

    /** The meta conditions shared by all condition types. */
    @Nullable
    private JsonObject meta(String type, JsonObject json, String entity, Translate translate) {
        switch (type) {
            case "and", "all_of", "or", "any_of" -> {
                return allOrAny(type, json, part -> translate.apply(part, entity));
            }
            case "constant" -> {
                return Json.bool(json, "value", true) ? always() : never();
            }
            case "chance", "random_chance" -> {
                return compare(Json.element("random"), "<", Json.number(json, 1, "chance"));
            }
            default -> {
                return null;
            }
        }
    }

    private static JsonObject allOrAny(String type, JsonObject json, Function<JsonObject, JsonObject> translate) {
        boolean all = type.equals("and") || type.equals("all_of");
        List<JsonObject> parts = new ArrayList<>();
        Json.objects(json.get("conditions")).forEach(part -> parts.add(translate.apply(part)));
        if (parts.isEmpty()) {
            return all ? always() : never();
        }
        return all ? and(parts) : or(parts);
    }

    private static JsonObject flag(String type, String entity) {
        return Json.obj("type", type, "entity", entity);
    }

    private static String operator(JsonObject json) {
        return operator(json, ">=");
    }

    /** "comparison", or {@code fallback} without one. */
    private static String operator(JsonObject json, String fallback) {
        String comparison = Json.string(json, "comparison", fallback);
        if (!Set.of("<", "<=", ">", ">=", "==", "!=").contains(comparison)) {
            throw Unsupported.unknown("unknown comparison \"" + comparison + "\"");
        }
        return comparison;
    }

    private static JsonObject compareStat(JsonObject json, String stat, String entity) {
        return compare(stat(stat, entity), operator(json), Json.number(json, 0, "compare_to"));
    }

    private JsonObject timeOfDay(JsonObject json) {
        double to = Json.number(json, 0, "compare_to");
        return switch (operator(json)) {
            case "<" -> Json.obj("type", "creraces:time", "max", to - 1);
            case "<=" -> Json.obj("type", "creraces:time", "max", to);
            case ">" -> Json.obj("type", "creraces:time", "min", to + 1);
            case ">=" -> Json.obj("type", "creraces:time", "min", to);
            case "==" -> Json.obj("type", "creraces:time", "min", to, "max", to);
            default -> not(Json.obj("type", "creraces:time", "min", to, "max", to));
        };
    }

    private JsonObject fluid(JsonObject json, String entity) {
        String fluid = Json.string(json, "fluid", "minecraft:water");
        if (Json.type(json).equals("fluid_height") && !(operator(json).equals(">")
                && Json.number(json, 0, "compare_to") == 0)) {
            throw Unsupported.feature("a fluid height other than \"> 0\"");
        }
        if (fluid.endsWith("water")) {
            if (Json.type(json).equals("submerged_in")) {
                context.report.approximated("touching water counts, not only having the eyes under it");
            }
            return flag("creraces:in_water", entity);
        }
        if (fluid.endsWith("lava")) {
            context.report.approximated("lava is checked at head height");
            return Json.obj("type", "creraces:block", "block", "minecraft:lava",
                    "position", Json.obj("from", entity, "y", 1.5));
        }
        // Checks the fluid at the feet, or at the head for submerged
        boolean submerged = Json.type(json).equals("submerged_in");
        context.report.approximated(submerged ? "the fluid is checked at head height"
                : "the fluid is checked at the feet");
        return Json.obj("type", "creraces:fluid", "fluid", "#" + Json.id(fluid),
                "position", Json.obj("from", entity, "y", submerged ? 1.5 : 0));
    }

    private JsonObject statusEffect(JsonObject json, String entity) {
        String effect = Json.id(Json.string(json, "effect", ""));
        List<JsonObject> parts = new ArrayList<>();
        parts.add(Json.obj("type", "creraces:has_effect", "effect", effect, "entity", entity));
        String amplifier = "effect(" + effect + ", amplifier)";
        String duration = "effect(" + effect + ", duration)";
        if (json.has("min_amplifier")) {
            parts.add(compare(stat(amplifier, entity), ">=", Json.number(json, 0, "min_amplifier")));
        }
        if (json.has("max_amplifier")) {
            parts.add(compare(stat(amplifier, entity), "<=", Json.number(json, 0, "max_amplifier")));
        }
        if (json.has("min_duration")) {
            parts.add(compare(stat(duration, entity), ">=", Json.number(json, 0, "min_duration")));
        }
        if (json.has("max_duration")) {
            parts.add(compare(stat(duration, entity), "<=", Json.number(json, 0, "max_duration")));
        }
        return and(parts);
    }

    private JsonObject biome(JsonObject json, String entity) {
        List<JsonObject> parts = new ArrayList<>();
        List<String> biomes = Json.strings(json.get("biomes"));
        biomes.addAll(Json.strings(json.get("biome")));
        if (!biomes.isEmpty()) {
            List<JsonObject> any = new ArrayList<>();
            biomes.forEach(biome -> any.add(Json.obj("type", "creraces:biome", "biome", Json.id(biome),
                    "entity", entity)));
            parts.add(or(any));
        }
        if (json.has("condition")) {
            parts.add(biomeCondition(json.get("condition"), entity));
        }
        return parts.isEmpty() ? always() : and(parts);
    }

    /** Biome conditions, checked at the entity. */
    private JsonObject biomeCondition(JsonElement condition, String entity) {
        JsonObject json = condition.getAsJsonObject();
        String type = Json.type(json);
        JsonObject meta = meta(type, json, entity, this::biomeCondition);
        JsonObject result;
        if (meta != null) {
            result = meta;
        } else if (type.equals("in_tag")) {
            result = Json.obj("type", "creraces:biome", "biome", "#" + Json.id(Json.string(json, "tag", "")),
                    "entity", entity);
        } else if (type.equals("temperature")) {
            double to = Json.number(json, 0, "compare_to");
            result = switch (operator(json)) {
                case "<", "<=" -> Json.obj("type", "creraces:biome_temperature", "min", -10, "max", to, "entity",
                        entity);
                case ">", ">=" -> Json.obj("type", "creraces:biome_temperature", "min", to, "max", 10, "entity",
                        entity);
                default -> Json.obj("type", "creraces:biome_temperature", "min", to, "max", to, "entity", entity);
            };
        } else if (type.equals("precipitation")) {
            result = Json.obj("type", "creraces:biome", "precipitation",
                    Json.string(json, "precipitation", "none").toLowerCase(Locale.ROOT), "entity", entity);
        } else if (type.equals("high_humidity")) {
            result = Json.obj("type", "creraces:biome", "humid", true, "entity", entity);
        } else if (type.equals("category")) {
            List<JsonObject> any = new ArrayList<>();
            OriginsTags.biomeCategory(Json.string(json, "category", ""))
                    .forEach(biome -> any.add(Json.obj("type", "creraces:biome", "biome", biome, "entity", entity)));
            result = any.isEmpty() ? never() : or(any);
        } else {
            throw Unsupported.unknown("unknown biome condition \"" + Json.fullType(json) + "\"");
        }
        return Json.bool(json, "inverted", false) ? not(result) : result;
    }

    private JsonObject equippedItem(JsonObject json, String entity) {
        String slot = Json.string(json, "equipment_slot", "mainhand");
        if (!Set.of("mainhand", "offhand", "head", "chest", "legs", "feet").contains(slot)) {
            throw Unsupported.feature("the equipment slot " + slot);
        }
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        if (match.matchesAnything()) {
            return Json.obj("type", "creraces:has_item", "slot", slot, "entity", entity);
        }
        // creraces:smeltable only works for the player
        JsonObject smeltable = entity.equals(SELF) ? Json.obj("type", "creraces:smeltable", "slot", slot) : null;
        return match.condition(keys -> Json.merge(Json.obj("type", "creraces:has_item", "slot", slot,
                "entity", entity), keys), smeltable);
    }

    /** Counts items in the entity's inventory. Origins' slot lists are ignored, it always checks all of it. */
    private JsonObject inventory(JsonObject json, String entity) {
        if (json.has("slots") || json.has("slot")) {
            context.report.approximated("the whole inventory is searched, not only some slots");
        }
        if (!Json.strings(json.get("inventory_types")).stream().allMatch("inventory"::equalsIgnoreCase)) {
            context.report.approximated("only the player's own inventory is searched");
        }
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        String operator = operator(json, ">");
        double to = Json.number(json, 0, "compare_to");
        boolean any = (operator.equals(">") && to == 0) || (operator.equals(">=") && to == 1);
        if (any) {
            return match.condition(keys -> Json.merge(Json.obj("type", "creraces:has_item", "slot", "inventory",
                    "entity", entity), keys));
        }
        JsonObject keys = match.singleFilter();
        if (keys == null) {
            throw Unsupported.feature("counting items that match more than one check");
        }
        if (Json.string(json, "process_mode", "items").equals("stacks")) {
            context.report.approximated("items are counted, not stacks");
        }
        return Json.merge(Json.obj("type", "creraces:has_item", "slot", "inventory", "entity", entity,
                "operator", operator, "count", to), keys);
    }

    private static void requireSelf(String entity, String what) {
        if (!entity.equals(SELF)) {
            throw Unsupported.feature("checking " + what + " for another entity");
        }
    }

    /** Riding or carrying anything. The vehicle and the number of passengers aren't checked. */
    private JsonObject riding(JsonObject json, String entity, String flagType) {
        if (json.has("bientity_condition") || json.has("comparison") || json.has("compare_to")) {
            context.report.approximated("any vehicle or passenger counts");
        }
        return flag(flagType, entity);
    }

    /** Any command tag if none is named. */
    private static JsonObject commandTag(JsonObject json, String entity) {
        List<String> tags = Json.strings(json.get("command_tag"));
        tags.addAll(Json.strings(json.get("command_tags")));
        if (tags.isEmpty()) {
            return Json.obj("type", "creraces:command_tag", "entity", entity);
        }
        List<JsonObject> any = new ArrayList<>();
        tags.forEach(tag -> any.add(Json.obj("type", "creraces:command_tag", "tag", tag, "entity", entity)));
        return or(any);
    }

    /** Whether the entity could start to glide with a working elytra. "check_state" also checks its movement. */
    private static JsonObject elytraFlightPossible(JsonObject json, String entity) {
        List<JsonObject> parts = new ArrayList<>();
        if (Json.bool(json, "check_ability", true)) {
            parts.add(flag("creraces:can_glide", entity));
        }
        if (Json.bool(json, "check_state", false)) {
            parts.add(not(flag("creraces:on_ground", entity)));
            parts.add(not(flag("creraces:flying", entity)));
            parts.add(not(flag("creraces:in_water", entity)));
            parts.add(not(Json.obj("type", "creraces:has_effect", "effect", "minecraft:levitation", "entity", entity)));
        }
        return parts.isEmpty() ? never() : and(parts);
    }

    /**
     * Whether the entity would hit a block if moved by an offset. The offset is in multiples of its
     * size on 1.20 and in blocks on 1.21.
     */
    private JsonObject blockCollision(JsonObject json, String entity) {
        double[] offset = Json.vector(json, "offset", "offset_x", "offset_y", "offset_z", new double[3]);
        JsonObject collision = Json.obj("type", "creraces:block_collision", "offset_x", offset[0],
                "offset_y", offset[1], "offset_z", offset[2], "entity", entity);
        if (VersionBits.BLOCK_COLLISION_IN_BLOCKS) {
            collision.addProperty("offset_in_blocks", true);
        }
        if (json.has("block_condition")) {
            collision.add("block", Json.array(blockMatchers(json.get("block_condition"))));
        }
        return collision;
    }

    private JsonObject blockInRadius(JsonObject json, String entity) {
        String shape = Json.string(json, "shape", "cube").toLowerCase(Locale.ROOT);
        return Json.obj("type", "creraces:has_blocks",
                "block", Json.array(blockMatchers(json.get("block_condition"))),
                "radius", (int) Json.number(json, 1, "radius"), "shape", shape,
                "operator", operator(json), "count", Json.number(json, 1, "compare_to"), "entity", entity);
    }

    /** Counts nearby entities that pass the bi-entity condition, more than 0 by default. */
    private JsonObject entityInRadius(JsonObject json, String entity) {
        requireSelf(entity, "creatures nearby");
        JsonObject search = Json.obj("type", "creraces:has_entities", "radius", Json.number(json, 16, "radius"),
                "shape", Json.string(json, "shape", "cube").equalsIgnoreCase("sphere") ? "sphere" : "cube",
                "targets", Json.array("all"), "operator", operator(json, ">"),
                "count", Json.number(json, 0, "compare_to"));
        JsonObject condition = bientity(json.get("bientity_condition"), SELF, TARGET);
        if (condition != null) {
            search.add("condition", condition);
        }
        return search;
    }

    private JsonObject usingItem(JsonObject json, String entity) {
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        JsonObject keys = match.singleFilter();
        if (keys == null) {
            return and(List.of(Json.obj("type", "creraces:using_item", "entity", entity),
                    match.condition(filter -> Json.merge(Json.obj("type", "creraces:has_item", "slot", "hands",
                            "entity", entity), filter))));
        }
        return Json.merge(Json.obj("type", "creraces:using_item", "entity", entity), keys);
    }

    /** What the player looks at: an entity that passes the bi-entity condition, or a block. */
    private JsonObject raycast(JsonObject json, String entity) {
        requireSelf(entity, "a raycast");
        JsonObject hitEntity = bientity(json.get("hit_bientity_condition"), SELF, TARGET);
        boolean forEntity = Json.bool(json, "entity", true) && hitEntity != null;
        // Defaults to the player's reach: 3 blocks for entities, 4.5 for blocks
        JsonObject look = Json.obj("type", "creraces:looking_at",
                "distance", forEntity ? Json.number(json, 3, "entity_distance", "distance")
                        : Json.number(json, 4.5, "block_distance", "distance"));
        if (forEntity) {
            look.add("hit_entity", hitEntity);
        } else if (json.has("block_condition")) {
            look.add("hit_block", Json.array(blockMatchers(json.get("block_condition"))));
        }
        context.report.approximated("the raycast looks for one kind of hit, along the player's view");
        return look;
    }

    /** Flying and being allowed to. The other abilities are checked by game mode. */
    private JsonObject playerAbility(JsonObject json, String entity) {
        String ability = Json.id(Json.string(json, "ability", ""));
        return switch (ability) {
            case "minecraft:mayfly" -> flag("creraces:can_fly", entity);
            case "minecraft:flying" -> flag("creraces:flying", entity);
            case "minecraft:instabuild" -> gameMode("creative", entity);
            case "minecraft:invulnerable" -> or(List.of(gameMode("creative", entity), gameMode("spectator", entity)));
            case "minecraft:maybuild" -> not(or(List.of(gameMode("adventure", entity), gameMode("spectator", entity))));
            default -> throw Unsupported.feature("the player ability " + ability);
        };
    }

    private static JsonObject gameMode(String mode, String entity) {
        return Json.obj("type", "creraces:gamemode", "gamemode", mode, "entity", entity);
    }

    /** The value of a resource or cooldown power. */
    private JsonObject resource(JsonObject json) {
        ResourceLocation power = context.resolvePower(Json.string(json, "resource", ""));
        JsonObject resource = context.power(power);
        String stat = resource != null && Json.type(resource).equals("cooldown")
                ? "cooldown:" + power
                : "state:" + Context.state(power);
        return compare(Json.element(stat), operator(json), Json.number(json, 0, "compare_to"));
    }

    /** Origins' Human is creraces:human. */
    private String originRace(JsonObject json) {
        String origin = Json.string(json, "origin", "");
        ResourceLocation id = ResourceLocation.tryParse(origin);
        return id != null ? context.data.raceFor(id).toString() : origin;
    }

    /** Active while its condition holds and, for toggles, while switched on. */
    private JsonObject powerActive(JsonObject json) {
        ResourceLocation power = context.resolvePower(Json.string(json, "power", ""));
        JsonObject target = context.power(power);
        if (target == null) {
            if (context.data.isBuiltinPower(power)) {
                return always();
            }
            throw Unsupported.unknown("the power " + power + " doesn't exist");
        }
        JsonObject own = entity(target.get("condition"), SELF);
        String type = Json.type(target);
        if (type.equals("toggle") || type.equals("toggle_night_vision")) {
            JsonObject on = compare(Json.element("state:" + Context.state(power)), "==", 1);
            return own != null ? and(List.of(on, own)) : on;
        }
        return own != null ? own : always();
    }

    /** Whether the entity has any power of this type, from its race or an item. */
    private JsonObject hasPowerType(JsonObject json, String entity) {
        String fullType = Json.string(json, "power_type", "");
        String type = fullType.substring(fullType.indexOf(':') + 1);
        Set<String> races = new LinkedHashSet<>();
        for (Map.Entry<ResourceLocation, Set<ResourceLocation>> entry : context.originsWithPower.entrySet()) {
            if (isOfType(entry.getKey(), type)) {
                entry.getValue().forEach(origin -> races.add(origin.toString()));
            }
        }
        List<JsonObject> holders = new ArrayList<>();
        if (!races.isEmpty()) {
            holders.add(Json.obj("type", "creraces:race", "races", Json.array(races), "entity", entity));
        }
        for (ResourceLocation itemPower : context.itemPowers) {
            // "multiple" powers include their sub-powers
            if (PowerTranslator.withSubPowers(itemPower, context.power(itemPower)).stream()
                    .anyMatch(power -> isOfType(power, type))) {
                holders.add(Json.obj("type", "creraces:has_power", "power", itemPower.toString(), "entity", entity));
            }
        }
        return holders.isEmpty() ? never() : or(holders);
    }

    private boolean isOfType(ResourceLocation power, String type) {
        JsonObject json = context.power(power);
        return json != null && Json.type(json).equals(type);
    }

    /** Whether the entity has a power, from its origin, a grant or an item. */
    private JsonObject hasPower(JsonObject json, String entity) {
        if (json.has("source")) {
            context.report.approximated("the power counts whichever way the player got it");
        }
        ResourceLocation power = context.resolvePower(Json.string(json, "power", ""));
        JsonObject fromItem = Json.obj("type", "creraces:has_power", "power", power.toString(), "entity", entity);
        return or(List.of(heldWithoutItems(power, entity), fromItem));
    }

    /**
     * Whether the entity's race has the power and it wasn't revoked, or an action granted it (see
     * Context.grantState). Grants of other entities can't be checked.
     */
    JsonObject heldWithoutItems(ResourceLocation power, String entity) {
        Set<ResourceLocation> origins = context.originsWithPower.getOrDefault(power, Set.of());
        JsonObject races = origins.isEmpty() ? never() : Json.obj("type", "creraces:race",
                "races", Json.array(origins.stream().map(Object::toString).toList()), "entity", entity);
        if (!entity.equals(SELF)) {
            return races;
        }
        JsonElement granted = Json.element("state:" + Context.grantState(power));
        JsonObject given = compare(granted, "==", 1);
        return origins.isEmpty() ? given : or(List.of(and(List.of(races, compare(granted, ">=", 0))), given));
    }

    /**
     * The distance to the world's origin or spawn, moved by "offset" (on 1.20 also "coordinates").
     * Origins' "shape" sets how it is measured, and axes can be ignored.
     */
    private JsonObject distanceFromCoordinates(JsonObject json, String entity, boolean fromSpawn) {
        String reference = Json.string(json, "reference", fromSpawn ? "world_spawn" : "world_origin");
        double[] offset = Json.vector(json, "offset");
        double[] coordinates = Json.vector(json, "coordinates");
        JsonObject position = Json.obj("from", reference.equalsIgnoreCase("world_spawn") ? "spawn" : "origin",
                "x", offset[0] + coordinates[0], "y", offset[1] + coordinates[1], "z", offset[2] + coordinates[2]);
        String shape = switch (Json.string(json, "shape", "cube").toLowerCase(Locale.ROOT)) {
            case "sphere", "euclidean" -> "sphere";
            case "star", "manhattan" -> "star";
            default -> "cube";
        };
        List<String> axes = new ArrayList<>();
        for (String axis : List.of("x", "y", "z")) {
            if (!Json.bool(json, "ignore_" + axis, false)) {
                axes.add(axis);
            }
        }
        if (json.has("round_to_digit") || Json.bool(json, "scale_distance_to_dimension", false)) {
            context.report.approximated("the distance is compared unrounded and unscaled");
        }
        return Json.obj("type", "creraces:distance", "position", position, "shape", shape, "axes", Json.array(axes),
                "dimension_scaled", Json.bool(json, "scale_reference_to_dimension", true),
                "operator", operator(json), "value", Json.number(json, 0, "compare_to"), "entity", entity);
    }

    private JsonObject onBlock(JsonObject json, String entity) {
        JsonObject onGround = flag("creraces:on_ground", entity);
        if (!json.has("block_condition")) {
            return onGround;
        }
        return and(List.of(onGround, blockAt(json.get("block_condition"), Json.obj("from", entity, "y", -0.5))));
    }

    // ---- Block conditions ----

    JsonObject blockAt(@Nullable JsonElement condition, JsonObject position) {
        if (condition == null || !condition.isJsonObject()) {
            return always();
        }
        JsonObject json = condition.getAsJsonObject();
        String type = Json.type(json);
        JsonObject result = switch (type) {
            case "and", "all_of", "or", "any_of", "constant", "chance", "random_chance" ->
                    meta(type, json, SELF, (part, ignored) -> blockAt(part, position));
            case "adjacent" -> Json.obj("type", "creraces:adjacent_blocks",
                    "block", Json.array(blockMatchers(json.get("adjacent_condition"))), "position", position,
                    "operator", Json.string(json, "comparison", ">="), "count", Json.number(json, 1, "compare_to"));
            case "offset" -> {
                double[] by = Json.vector(json, "offset", "x", "y", "z", new double[3]);
                yield blockAt(json.get("condition"), offset(position, by[0], by[1], by[2]));
            }
            case "block_state" -> blockState(json, position);
            case "fluid" -> fluidAt(Json.object(json, "fluid_condition"), position);
            case "replaceable", "replacable" -> blockFlag("replaceable", position);
            case "exposed_to_sky" -> blockFlag("sky", position);
            case "movement_blocking" -> blockFlag("solid", position);
            case "light_blocking" -> blockFlag("opaque", position);
            case "block_entity" -> blockFlag("block_entity", position);
            case "attachable" -> blockFlag("attachable", position);
            case "water_loggable" -> blockFlag("waterloggable", position);
            case "nbt" -> Json.obj("type", "creraces:block_data", "nbt", Json.snbt(json.get("nbt")),
                    "position", position);
            case "command" -> blockCommand(json, position);
            case "hardness", "blast_resistance", "slipperiness" -> blockNumber(Json.type(json), json, position);
            case "height" -> blockNumber("y", json, position);
            case "light_level" -> blockNumber(switch (Json.string(json, "light_type", "")) {
                case "sky" -> "sky_light";
                case "block" -> "block_light";
                default -> "light";
            }, json, position);
            default -> Json.obj("type", "creraces:block", "block", Json.array(blocks(json)), "position", position);
        };
        return Json.bool(json, "inverted", false) ? not(result) : result;
    }

    /**
     * A command's result. Origins runs it at the block without a source, here the player runs it
     * with the same permission level.
     */
    private JsonObject blockCommand(JsonObject json, JsonObject position) {
        String command = Json.string(json, "command", "");
        context.trustCommand(command);
        context.report.approximated("the block's command runs as the player, at the block");
        return Json.obj("type", "creraces:command_result", "command", command,
                "permission_level", Context.COMMAND_LEVEL, "position", position, "operator", operator(json),
                "value", Json.number(json, 0, "compare_to"));
    }

    static JsonObject offset(JsonObject position, double x, double y, double z) {
        JsonObject moved = position.deepCopy();
        moved.addProperty("x", Json.number(position, 0, "x") + x);
        moved.addProperty("y", Json.number(position, 0, "y") + y);
        moved.addProperty("z", Json.number(position, 0, "z") + z);
        return moved;
    }

    private static JsonObject blockFlag(String property, JsonObject position) {
        return Json.obj("type", "creraces:block_property", "property", property, "position", position);
    }

    private static JsonObject blockNumber(String property, JsonObject json, JsonObject position) {
        return Json.obj("type", "creraces:block_property", "property", property, "operator", operator(json),
                "value", Json.number(json, 0, "compare_to"), "position", position);
    }

    /**
     * A block state property: "value" for booleans, "enum" for names, and numbers are compared to
     * "compare_to" by listing the values that pass.
     */
    private JsonObject blockState(JsonObject json, JsonObject position) {
        String property = Json.string(json, "property", "");
        if (json.has("value")) {
            return blockStateIs(property, String.valueOf(Json.bool(json, "value", true)), position);
        }
        if (json.has("enum")) {
            return blockStateIs(property, Json.string(json, "enum", "").toLowerCase(Locale.ROOT), position);
        }
        String operator = operator(json);
        int to = (int) Json.number(json, 0, "compare_to");
        if (operator.equals("==")) {
            return blockStateIs(property, String.valueOf(to), position);
        }
        List<JsonObject> values = new ArrayList<>();
        for (int value = 0; value <= HIGHEST_BLOCK_STATE_NUMBER; value++) {
            boolean passes = switch (operator) {
                case "<" -> value < to;
                case "<=" -> value <= to;
                case ">" -> value > to;
                case ">=" -> value >= to;
                case "!=" -> value != to;
                default -> throw Unsupported.unknown("unknown comparison \"" + operator + "\"");
            };
            if (passes) {
                values.add(blockStateIs(property, String.valueOf(value), position));
            }
        }
        if (!operator.startsWith("<")) {
            context.report.approximated("block state values above " + HIGHEST_BLOCK_STATE_NUMBER + " don't count");
        }
        return or(values);
    }

    private static JsonObject blockStateIs(String property, String value, JsonObject position) {
        return Json.obj("type", "creraces:block_state", "properties", Json.obj(property, value), "position", position);
    }

    /** A fluid id or tag, a source block, or being empty. */
    private JsonObject fluidAt(@Nullable JsonObject condition, JsonObject position) {
        if (condition == null) {
            throw Unsupported.unknown("a fluid check without a fluid condition");
        }
        JsonObject result = switch (Json.type(condition)) {
            case "in_tag" -> Json.obj("type", "creraces:fluid",
                    "fluid", "#" + Json.id(Json.string(condition, "tag", "")), "position", position);
            case "fluid" -> Json.obj("type", "creraces:fluid", "fluid", Json.id(Json.string(condition, "fluid", "")),
                    "position", position);
            case "still" -> Json.obj("type", "creraces:fluid", "source", true, "position", position);
            case "empty" -> not(or(List.of(
                    Json.obj("type", "creraces:fluid", "fluid", "#minecraft:water", "position", position),
                    Json.obj("type", "creraces:fluid", "fluid", "#minecraft:lava", "position", position))));
            default -> throw Unsupported.feature("the \"" + Json.fullType(condition) + "\" fluid condition");
        };
        return Json.bool(condition, "inverted", false) ? not(result) : result;
    }

    List<String> blocks(JsonObject json) {
        String type = Json.type(json);
        switch (type) {
            case "block" -> {
                List<String> blocks = Json.strings(json.get("blocks"));
                blocks.addAll(Json.strings(json.get("block")));
                return blocks.stream().map(Json::id).toList();
            }
            case "in_tag" -> {
                return context.data.blocks("#" + Json.id(Json.string(json, "tag", "")));
            }
            case "material" -> {
                List<String> materials = Json.strings(json.get("material"));
                materials.addAll(Json.strings(json.get("materials")));
                List<String> blocks = new ArrayList<>();
                materials.forEach(material -> blocks.addAll(context.data.blocks(OriginsData.MATERIAL_TAG + material)));
                return blocks;
            }
            case "adjacent", "attachable", "block_entity", "block_state", "blast_resistance", "command",
                    "exposed_to_sky", "fluid", "hardness", "height", "light_blocking", "light_level",
                    "movement_blocking", "nbt", "offset", "replaceable", "replacable", "slipperiness",
                    "water_loggable" ->
                    throw Unsupported.feature("the \"" + Json.fullType(json)
                            + "\" block condition as a list of blocks");
            default -> throw Unsupported.unknown("unknown block condition \"" + Json.fullType(json) + "\"");
        }
    }

    /** Only the block ids and #tags, for traits that list blocks. */
    List<String> blockMatchers(@Nullable JsonElement condition) {
        if (condition == null || !condition.isJsonObject()) {
            throw Unsupported.feature("a block interaction without a block condition");
        }
        JsonObject json = condition.getAsJsonObject();
        if (Json.bool(json, "inverted", false)) {
            throw Unsupported.feature("an inverted block condition");
        }
        String type = Json.type(json);
        if (type.equals("or") || type.equals("any_of")) {
            List<String> blocks = new ArrayList<>();
            Json.objects(json.get("conditions")).forEach(part -> blocks.addAll(blockMatchers(part)));
            return blocks;
        }
        return blocks(json);
    }

    // ---- Bi-entity conditions ----

    @Nullable
    JsonObject bientity(@Nullable JsonElement condition, String actor, String target) {
        if (condition == null || !condition.isJsonObject()) {
            return null;
        }
        JsonObject json = condition.getAsJsonObject();
        String type = Json.type(json);
        JsonObject result = switch (type) {
            case "and", "all_of", "or", "any_of", "constant", "chance", "random_chance" ->
                    meta(type, json, actor, (part, ignored) -> bientity(part, actor, target));
            case "actor_condition" -> required(entity(json.get("condition"), actor));
            case "target_condition" -> required(entity(json.get("condition"), target));
            case "both" -> and(List.of(required(entity(json.get("condition"), actor)),
                    required(entity(json.get("condition"), target))));
            case "either" -> or(List.of(required(entity(json.get("condition"), actor)),
                    required(entity(json.get("condition"), target))));
            case "invert" -> required(bientity(json.get("condition"), target, actor));
            case "distance" -> {
                String operator = operator(json);
                JsonObject within = Json.obj("type", "creraces:distance", "radius",
                        Json.number(json, 0, "compare_to"), "position", Json.obj("from", target), "entity", actor);
                yield switch (operator) {
                    case "<", "<=" -> within;
                    case ">", ">=" -> not(within);
                    default -> throw Unsupported.feature("an exact distance comparison");
                };
            }
            // can_see works both ways
            case "can_see" -> pair("creraces:can_see", actor, target, true);
            case "equal" -> pair("creraces:same_entity", actor, target, true);
            // The actor owns the target, like a player owns a wolf
            case "owner" -> pair("creraces:is_owner", actor, target, false);
            case "attack_target" -> pair("creraces:targeting", target, actor, false);
            case "riding" -> pair("creraces:riding_target", actor, target, false);
            // The actor was the last to hurt the target
            case "attacker" -> lastAttacker(actor, target);
            case "relative_rotation" -> relativeRotation(json, actor, target);
            case "undirected" -> or(List.of(required(bientity(json.get("condition"), actor, target)),
                    required(bientity(json.get("condition"), target, actor))));
            case "riding_recursive", "riding_root" -> {
                if (type.equals("riding_root")) {
                    context.report.approximated("riding anywhere in the stack counts, not only the bottom");
                }
                yield Json.merge(pair("creraces:riding_target", actor, target, false), Json.obj("recursive", true));
            }
            case "in_set", "in_entity_set" -> {
                if (!actor.equals(SELF)) {
                    throw Unsupported.feature("an entity set that isn't the player's");
                }
                yield Json.obj("type", "creraces:in_entity_set", "set", context.entitySet(json), "entity", target);
            }
            default -> throw Unsupported.unknown("unknown bi-entity condition \"" + Json.fullType(json) + "\"");
        };
        return Json.bool(json, "inverted", false) ? not(result) : result;
    }

    private static JsonObject lastAttacker(String actor, String target) {
        if (actor.equals(SELF) && target.equals(TARGET)) {
            return Json.obj("type", "creraces:last_attacker");
        }
        if (actor.equals(TARGET) && target.equals(SELF)) {
            return Json.obj("type", "creraces:last_attacker", "entity", SELF);
        }
        throw Unsupported.feature("\"attacker\" between these two entities");
    }

    /**
     * Compares the directions the two face, as the cosine of the angle between them. Uses the
     * player's view and the target's body, both kept level.
     */
    private JsonObject relativeRotation(JsonObject json, String actor, String target) {
        boolean defaults = Json.string(json, "actor_rotation", "head").equalsIgnoreCase("head")
                && Json.string(json, "target_rotation", "body").equalsIgnoreCase("body") && !json.has("axes");
        if (!defaults) {
            context.report.approximated("the player's view is compared with the creature's level body direction");
        }
        return Json.merge(pair("creraces:facing", actor, target, true),
                Json.obj("operator", operator(json), "value", Json.number(json, 0, "compare_to")));
    }

    /** {@code caster} must be the player and {@code other} the target. Symmetric conditions work both ways. */
    private static JsonObject pair(String type, String caster, String other, boolean symmetric) {
        boolean forwards = caster.equals(SELF) && other.equals(TARGET);
        boolean backwards = caster.equals(TARGET) && other.equals(SELF);
        if (!forwards && !(symmetric && backwards)) {
            throw Unsupported.feature("\"" + type + "\" between these two entities");
        }
        return Json.obj("type", type);
    }

    private static JsonObject required(@Nullable JsonObject condition) {
        return condition != null ? condition : always();
    }

    // ---- Damage conditions ----

    /** Checks the hit that triggered the trait. */
    @Nullable
    JsonObject damage(@Nullable JsonElement condition) {
        if (condition == null || !condition.isJsonObject()) {
            return null;
        }
        JsonObject json = condition.getAsJsonObject();
        String type = Json.type(json);
        JsonObject result = switch (type) {
            case "and", "all_of", "or", "any_of", "constant", "chance", "random_chance" ->
                    meta(type, json, SELF, (part, ignored) -> damage(part));
            case "name" -> damageName(Json.string(json, "name", ""));
            case "type" -> damageType(Json.id(Json.string(json, "damage_type", "")));
            case "in_tag" -> {
                List<JsonObject> any = new ArrayList<>();
                OriginsTags.damageTypes("#" + Json.id(Json.string(json, "tag", "")))
                        .forEach(id -> any.add(damageType(id)));
                yield or(any);
            }
            case "amount" -> compare(Json.element("event:damage"), operator(json), Json.number(json, 0, "compare_to"));
            case "fire" -> damageType("#minecraft:is_fire");
            case "from_falling" -> damageType("#minecraft:is_fall");
            case "explosive" -> damageType("#minecraft:is_explosion");
            case "bypasses_armor" -> damageType("#minecraft:bypasses_armor");
            case "unblockable" -> damageType("#minecraft:bypasses_shield");
            case "out_of_world" -> damageType("minecraft:out_of_world");
            case "projectile" -> {
                if (json.has("projectile_condition")) {
                    context.report.approximated("any projectile counts, whatever its condition");
                }
                JsonObject projectile = damageType("#minecraft:is_projectile");
                yield json.has("projectile")
                        ? and(List.of(projectile, Json.obj("type", "creraces:damage_source",
                                "entity_type", Json.id(Json.string(json, "projectile", "")))))
                        : projectile;
            }
            case "attacker" -> {
                context.report.approximated("the attacker is checked as the trait's target");
                yield required(entity(json.get("entity_condition"), TARGET));
            }
            default -> throw Unsupported.unknown("unknown damage condition \"" + Json.fullType(json) + "\"");
        };
        return Json.bool(json, "inverted", false) ? not(result) : result;
    }

    static JsonObject damageType(String type) {
        return Json.obj("type", "creraces:damage_type", "damage_type", type);
    }

    /** Origins uses message ids like "inWall", which several damage types can share. */
    private JsonObject damageName(String name) {
        List<ResourceLocation> types = context.data.damageTypesByMessage.get(name);
        if (types == null || types.isEmpty()) {
            throw Unsupported.unknown("no damage type has the message id \"" + name + "\"");
        }
        List<JsonObject> any = new ArrayList<>();
        types.forEach(type -> any.add(damageType(type.toString())));
        return or(any);
    }

    /**
     * The attribute's id in this version. Newer addons leave out "generic." and "player.". Null if
     * it doesn't exist.
     */
    @Nullable
    static String attribute(String id) {
        if (attributeExists(id)) {
            return id;
        }
        if (id.startsWith("minecraft:")) {
            String path = id.substring("minecraft:".length());
            for (String prefix : List.of("generic.", "player.")) {
                if (attributeExists("minecraft:" + prefix + path)) {
                    return "minecraft:" + prefix + path;
                }
            }
        }
        return null;
    }

    /** To report typos instead of failing in game. */
    private static boolean attributeExists(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location != null && BuiltInRegistries.ATTRIBUTE.containsKey(location);
    }
}
