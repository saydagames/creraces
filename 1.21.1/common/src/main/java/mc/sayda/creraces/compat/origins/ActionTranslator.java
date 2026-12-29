package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Translates Origins actions into lists of CreRaces actions. The entities are "self" or "target".
 * Actions that can't be translated are left out and logged.
 */
final class ActionTranslator {
    /** The 8 in @e[distance=..8]. */
    private static final Pattern SELECTOR_DISTANCE =
            Pattern.compile("distance=(?:0(?:\\.0+)?)?\\.\\.(\\d+(?:\\.\\d+)?)");
    private static final String SELF = ConditionTranslator.SELF;
    private static final String TARGET = ConditionTranslator.TARGET;

    private final Context context;
    private final ConditionTranslator conditions;
    private final CommandRewriter commands;

    ActionTranslator(Context context, ConditionTranslator conditions) {
        this.context = context;
        this.conditions = conditions;
        this.commands = new CommandRewriter(context);
    }

    // ---- Entity actions ----

    JsonArray entity(@Nullable JsonElement action, String entity) {
        if (action == null || !action.isJsonObject()) {
            return new JsonArray();
        }
        JsonObject json = action.getAsJsonObject();
        try {
            return entityAction(json, entity);
        } catch (Unsupported e) {
            report(e);
            return new JsonArray();
        }
    }

    private void report(Unsupported e) {
        if (e.unknown) {
            context.report.error(e.getMessage());
        } else {
            context.report.skipped(e.getMessage());
        }
    }

    private JsonArray entityAction(JsonObject json, String entity) {
        String type = Json.type(json);
        JsonArray meta = meta(type, json, action -> entity(action, entity),
                condition -> conditions.entity(condition, entity));
        if (meta != null) {
            return meta;
        }
        return switch (type) {
            case "execute_command" -> commands.rewrite(Json.string(json, "command", ""), entity);
            case "apply_effect" -> applyEffect(json, entity);
            case "clear_effect" -> clearEffects(json, entity);
            case "add_velocity" -> addVelocity(json, entity);
            case "heal" -> Json.array(Json.obj("type", "creraces:heal", "amount", Json.number(json, 0, "amount"),
                    "entity", entity));
            case "damage" -> Json.array(damage(json, entity, "none"));
            case "set_on_fire" -> Json.array(Json.obj("type", "creraces:set_on_fire",
                    "duration", Json.number(json, 0, "duration") * 20, "entity", entity));
            case "play_sound" -> playSound(json, entity);
            case "spawn_particles" -> spawnParticles(json, entity);
            case "give" -> give(json, entity);
            case "feed" -> feed(json, entity);
            case "exhaust" -> Json.array(modifyResource("exhaustion", "add", Json.number(json, 0, "amount"), entity));
            case "gain_air" -> Json.array(modifyResource("air", "add", Json.number(json, 0, "value"), entity));
            case "change_resource" -> changeResource(json);
            case "modify_resource" -> modifyResourceWithModifier(json);
            case "trigger_cooldown" -> triggerCooldown(json);
            case "toggle" -> Json.array(Json.obj("type", "creraces:toggle_state",
                    "state", Context.state(context.resolvePower(Json.string(json, "power", "")))));
            case "crafting_table" -> Json.array(Json.obj("type", "creraces:open_gui", "gui", "crafting_table"));
            case "ender_chest" -> Json.array(Json.obj("type", "creraces:open_gui", "gui", "ender_chest"));
            case "add_xp" -> addXp(json, entity);
            case "grant_advancement", "revoke_advancement" -> advancement(type, json, entity);
            case "fire_projectile" -> fireProjectile(json, entity);
            case "spawn_entity" -> spawnEntity(json, entity, Json.obj("from", entity));
            case "area_of_effect" -> areaOfEffect(json, entity);
            case "raycast" -> raycast(json, entity);
            case "set_fall_distance" -> Json.array(modifyResource("fall_distance", "set",
                    Json.number(json, 0, "fall_distance"), entity));
            case "block_action_at" -> block(json.get("block_action"), Json.obj("from", entity));
            case "equipped_item_action" -> equippedItemAction(json, entity);
            case "extinguish" -> Json.array(modifyResource("fire_ticks", "set", 0, entity));
            case "dismount" -> Json.array(Json.obj("type", "creraces:dismount", "entity", entity));
            case "swing_hand" -> Json.array(Json.obj("type", "creraces:swing_hand",
                    "hand", Json.string(json, "hand", "MAIN_HAND").equalsIgnoreCase("OFF_HAND") ? "off" : "main",
                    "entity", entity));
            case "emit_game_event" -> Json.array(Json.obj("type", "creraces:game_event",
                    "event", Json.id(Json.string(json, "event", "")), "entity", entity));
            case "explode" -> Json.array(explode(json, Json.obj("from", entity)));
            case "random_teleport" -> randomTeleport(json, entity);
            case "drop_inventory" -> dropInventory(json, entity);
            case "replace_inventory" -> replaceInventory(json, entity);
            case "modify_stat" -> modifyStat(json, entity);
            case "riding_action" -> ridingActions(json, entity, "vehicle");
            case "passenger_action" -> ridingActions(json, entity, "passengers");
            case "selector_action" -> selectorAction(json, entity);
            case "spawn_effect_cloud" -> effectCloud(json, entity);
            case "set_resource" -> resourceChange(context.resolvePower(Json.string(json, "resource", "")), "set",
                    Json.number(json, 0, "value"));
            case "grant_power", "revoke_power", "remove_power" ->
                    grantPower(type.equals("grant_power"), json, entity);
            case "revoke_all_powers" -> revokeAllPowers(json, entity);
            case "modify_death_ticks" -> {
                JsonArray changes = new JsonArray();
                for (Modifiers.Change change : Modifiers.changes(json.get("modifier"))) {
                    changes.add(modifyResource("death_time", change.operation(), change.value(), entity));
                }
                yield changes;
            }
            case "modify_inventory" -> modifyInventory(json, entity);
            case "show_toast" -> showToast(json, entity);
            case "action_on_set", "action_on_entity_set" -> entitySetActions(json, entity);
            default -> throw Unsupported.unknown("unknown entity action \"" + Json.fullType(json) + "\"");
        };
    }

    private interface Translate {
        JsonArray apply(JsonElement action);
    }

    private interface Condition {
        @Nullable
        JsonObject apply(JsonElement condition);
    }

    /** The meta actions shared by all action types. */
    @Nullable
    private JsonArray meta(String type, JsonObject json, Translate translate, Condition condition) {
        switch (type) {
            case "and", "sequence" -> {
                JsonArray all = new JsonArray();
                Json.objects(json.get("actions")).forEach(part -> all.addAll(translate.apply(part)));
                return all;
            }
            case "chance", "random_chance" -> {
                double chance = Json.number(json, 1, "chance");
                JsonArray action = translate.apply(json.get("action"));
                JsonArray fail = json.has("fail_action") ? translate.apply(json.get("fail_action")) : new JsonArray();
                if (chance >= 1) {
                    return action;
                }
                return Json.array(Json.obj("type", "creraces:conditional",
                        "condition", ConditionTranslator.compare(Json.element("random"), "<", chance),
                        "if_true", action, "if_false", fail));
            }
            case "delay" -> {
                return Json.array(Json.obj("type", "creraces:delay", "duration", Json.number(json, 0, "ticks"),
                        "actions", translate.apply(json.get("action"))));
            }
            case "if_else" -> {
                JsonObject test = condition.apply(json.get("condition"));
                return Json.array(Json.obj("type", "creraces:conditional",
                        "condition", test != null ? test : ConditionTranslator.always(),
                        "if_true", translate.apply(json.get("if_action")),
                        "if_false", json.has("else_action") ? translate.apply(json.get("else_action"))
                                : new JsonArray()));
            }
            case "if_else_list" -> {
                // Runs only if the conditions before it failed
                JsonArray otherwise = new JsonArray();
                List<JsonObject> entries = Json.objects(json.get("actions"));
                for (int i = entries.size() - 1; i >= 0; i--) {
                    JsonObject entry = entries.get(i);
                    JsonObject test = condition.apply(entry.get("condition"));
                    otherwise = Json.array(Json.obj("type", "creraces:conditional",
                            "condition", test != null ? test : ConditionTranslator.always(),
                            "if_true", translate.apply(entry.get("action")), "if_false", otherwise));
                }
                return otherwise;
            }
            case "choice" -> {
                return choice(json, translate);
            }
            case "nothing" -> {
                return new JsonArray();
            }
            case "side" -> {
                if (Json.string(json, "side", "server").equalsIgnoreCase("client")) {
                    context.report.skipped("a client-side action");
                    return new JsonArray();
                }
                return translate.apply(json.get("action"));
            }
            default -> {
                return null;
            }
        }
    }

    /** Picks one by weight. Each gets its share of the weight that is left. */
    private JsonArray choice(JsonObject json, Translate translate) {
        List<JsonObject> entries = Json.objects(json.get("actions"));
        double remaining = 0;
        for (JsonObject entry : entries) {
            remaining += Json.number(entry, 1, "weight");
        }
        JsonArray result = new JsonArray();
        JsonArray tail = result;
        for (int i = 0; i < entries.size(); i++) {
            JsonObject entry = entries.get(i);
            double weight = Json.number(entry, 1, "weight");
            JsonArray action = translate.apply(Json.first(entry, "element", "action"));
            if (i == entries.size() - 1 || remaining <= 0) {
                tail.addAll(action);
                break;
            }
            JsonArray otherwise = new JsonArray();
            tail.add(Json.obj("type", "creraces:conditional",
                    "condition", ConditionTranslator.compare(Json.element("random"), "<", weight / remaining),
                    "if_true", action, "if_false", otherwise));
            tail = otherwise;
            remaining -= weight;
        }
        return result;
    }

    private static JsonArray applyEffect(JsonObject json, String entity) {
        JsonArray actions = new JsonArray();
        List<JsonObject> effects = Json.objects(json.get("effect"));
        effects.addAll(Json.objects(json.get("effects")));
        for (JsonObject effect : effects) {
            actions.add(effect(effect, entity));
        }
        return actions;
    }

    /** Clears the named effects, or all of them if none are named. */
    private static JsonArray clearEffects(JsonObject json, String entity) {
        List<String> effects = Json.strings(json.get("effect"));
        effects.addAll(Json.strings(json.get("effects")));
        if (effects.isEmpty()) {
            return Json.array(Json.obj("type", "creraces:remove_effect", "all", true, "entity", entity));
        }
        JsonArray actions = new JsonArray();
        for (String effect : effects) {
            actions.add(Json.obj("type", "creraces:remove_effect", "effect", Json.id(effect), "entity", entity));
        }
        return actions;
    }

    /** Origins' "category" is the sound source. */
    private static JsonArray playSound(JsonObject json, String entity) {
        JsonObject sound = Json.obj("type", "creraces:play_sound", "sound", Json.id(Json.string(json, "sound", "")),
                "volume", Json.number(json, 1, "volume"), "pitch", Json.number(json, 1, "pitch"),
                "position", Json.obj("from", entity));
        if (json.has("category")) {
            sound.addProperty("source", Json.string(json, "category", "").toLowerCase(Locale.ROOT));
        }
        return Json.array(sound);
    }

    /**
     * The entity and bi-entity actions run with the new entity as the target. {@code spawner} is
     * the actor, null for a block.
     */
    private JsonArray spawnEntity(JsonObject json, @Nullable String spawner, JsonObject position) {
        if (spawner != null && !SELF.equals(spawner) && json.has("bientity_action")) {
            // act_from makes it the actor
            return actingFrom(spawner, spawnEntity(json, SELF, position));
        }
        if (json.has("tag")) {
            context.report.approximated("the spawned entity's NBT is left off");
        }
        JsonArray run = entity(json.get("entity_action"), TARGET);
        if (SELF.equals(spawner)) {
            run.addAll(bientity(json.get("bientity_action"), SELF, TARGET));
        } else if (json.has("bientity_action")) {
            context.report.skipped("an action between a block and what it spawned");
        }
        JsonObject summon = Json.obj("type", "creraces:summon_entity",
                "entity_type", Json.id(Json.string(json, "entity_type", "")), "position", position);
        if (!run.isEmpty()) {
            summon.add("actions", run);
        }
        return Json.array(summon);
    }

    /** Takes Origins' {"effect" or "id", "duration", "amplifier", ...}. */
    static JsonObject effect(JsonObject effect, String entity) {
        String id = Json.id(Json.string(effect, "id", Json.string(effect, "effect", "")));
        return Json.obj("type", "creraces:apply_effect", "effect", id,
                "duration", Json.number(effect, 100, "duration"), "amplifier", Json.number(effect, 0, "amplifier"),
                "ambient", Json.bool(effect, "is_ambient", Json.bool(effect, "ambient", false)),
                "visible", Json.bool(effect, "show_particles", true),
                "show_icon", Json.bool(effect, "show_icon", true), "entity", entity);
    }

    private JsonArray addVelocity(JsonObject json, String entity) {
        String space = Json.string(json, "space", "world");
        double[] velocity = Json.vector(json, "velocity", "x", "y", "z", new double[3]);
        double x = velocity[0];
        double y = velocity[1];
        double z = velocity[2];
        String operation = Json.bool(json, "set", false) ? "set" : "add";
        if (space.equals("world")) {
            return Json.array(Json.obj("type", "creraces:apply_velocity", "mode", "vector", "x", x, "y", y, "z", z,
                    "operation", operation, "entity", entity));
        }
        if (space.equals("local") || space.equals("local_horizontal")) {
            // Local space is like ^x ^y ^z: z is forward and x left. "look" has forward as x and left as z
            JsonObject push = Json.obj("type", "creraces:apply_velocity", "mode", "look", "x", z, "y", y, "z", x,
                    "operation", operation, "entity", entity);
            if (space.equals("local_horizontal")) {
                push.addProperty("horizontal", true);
            } else if (x != 0 || y != 0) {
                context.report.approximated("up and sideways stay level while forward follows the look");
            }
            return Json.array(push);
        }
        throw Unsupported.feature("a push in the \"" + space + "\" space");
    }

    private JsonObject damage(JsonObject json, String entity, String source) {
        return Json.obj("type", "creraces:damage", "amount", damageAmount(json, entity),
                "damage_type", damageType(json), "source", source, "entity", entity);
    }

    /** "amount", or the modifiers applied to the max health of the entity that gets hurt. */
    private JsonElement damageAmount(JsonObject json, String entity) {
        List<Modifiers.Modifier> modifiers = Modifiers.read(json);
        if (json.has("amount") || modifiers.isEmpty()) {
            return Json.element(Json.number(json, 0, "amount"));
        }
        double factor = 1;
        double added = 0;
        Double atLeast = null;
        Double atMost = null;
        for (Modifiers.Modifier modifier : Modifiers.inOrder(modifiers)) {
            boolean bounded = atLeast != null || atMost != null;
            switch (modifier.kind()) {
                case ADD -> added += modifier.value();
                case MULTIPLY_BASE, MULTIPLY_TOTAL -> {
                    factor *= 1 + modifier.value();
                    added *= 1 + modifier.value();
                }
                case AT_LEAST -> atLeast = atLeast == null ? modifier.value() : Math.max(atLeast, modifier.value());
                case AT_MOST -> atMost = atMost == null ? modifier.value() : Math.min(atMost, modifier.value());
                case SET -> {
                    factor = 0;
                    added = modifier.value();
                    atLeast = null;
                    atMost = null;
                }
            }
            if (bounded && (modifier.kind() == Modifiers.Kind.ADD || modifier.kind() == Modifiers.Kind.MULTIPLY_BASE
                    || modifier.kind() == Modifiers.Kind.MULTIPLY_TOTAL)) {
                context.report.approximated("the base value's lowest and highest are applied after the total's modifiers");
            }
            if (Modifiers.isApproximate(modifier)) {
                context.report.approximated("the \"" + modifier.operation() + "\" modifier stacks like vanilla's");
            }
        }
        JsonObject amount = Json.obj("base", added, "scales_with", "minecraft:generic.max_health", "factor", factor,
                "entity", entity);
        if (atLeast != null) {
            amount.addProperty("min", atLeast);
        }
        if (atMost != null) {
            amount.addProperty("max", atMost);
        }
        return amount;
    }

    /** "damage_type" since 1.20, before that the message id in the "name" of "source". */
    String damageType(JsonObject json) {
        String damageType = Json.string(json, "damage_type", "");
        if (damageType.isEmpty()) {
            JsonObject legacy = Json.object(json, "source");
            String name = legacy != null ? Json.string(legacy, "name", "generic") : "generic";
            List<ResourceLocation> types = context.data.damageTypesByMessage.get(name);
            damageType = types != null && !types.isEmpty() ? types.get(0).toString() : "minecraft:generic";
        }
        return Json.id(damageType);
    }

    private JsonArray spawnParticles(JsonObject json, String entity) {
        if (json.has("bientity_condition") && !entity.equals(SELF)) {
            // act_from makes it the one the viewers are compared to
            return Json.array(Json.obj("type", "creraces:act_from", "actions", spawnParticles(json, SELF)));
        }
        double[] offset = Json.vector(json, "offset", "offset_x", "offset_y", "offset_z", new double[] { 0, 0.5, 0 });
        JsonArray spawn = particlesAt(json, Json.obj("from", entity, "x", offset[0], "y", offset[1], "z", offset[2]));
        if (json.has("bientity_condition")) {
            // Origins checks each player nearby as the target
            spawn.get(0).getAsJsonObject().add("viewer_condition",
                    conditions.bientity(json.get("bientity_condition"), SELF, TARGET));
        }
        return spawn;
    }

    private JsonArray particlesAt(JsonObject json, JsonObject position) {
        JsonObject spread = Json.object(json, "spread");
        return Json.array(Json.obj("type", "creraces:spawn_particles", "particle",
                context.particle(json.get("particle")),
                "count", Json.number(json, 1, "count"), "speed", Json.number(json, 0, "speed"),
                "spread_x", spread != null ? Json.number(spread, 0.5, "x") : 0.5,
                "spread_y", spread != null ? Json.number(spread, 0.5, "y") : 0.5,
                "spread_z", spread != null ? Json.number(spread, 0.5, "z") : 0.5,
                "position", position));
    }

    private JsonArray give(JsonObject json, String entity) {
        JsonObject stack = Json.object(json, "stack");
        if (stack == null) {
            throw Unsupported.unknown("\"give\" without a stack");
        }
        JsonObject give = giveItem(stack, entity);
        if (json.has("preferred_slot")) {
            give.add("slot", Json.array(equipmentSlots(Json.string(json, "preferred_slot", ""))));
        }
        if (json.has("item_action")) {
            context.report.approximated("the action on the given item is left off");
        }
        return Json.array(give);
    }

    JsonObject giveItem(JsonObject stack, String entity) {
        JsonObject give = Json.obj("type", "creraces:give_item",
                "item", Json.id(Json.string(stack, "id", Json.string(stack, "item", ""))),
                "amount", Json.number(stack, 1, "count", "amount"), "entity", entity);
        JsonElement data = stack.get(VersionBits.STACK_DATA);
        if (data != null) {
            VersionBits.giveItemData(give, data);
            OriginsItemPowers.findPowers(data, context.itemPowers);
        }
        return give;
    }

    /** Splits 1.21's slot groups into single slots, in the order Origins tries them. */
    private List<String> equipmentSlots(String name) {
        return switch (name) {
            case "mainhand", "offhand", "head", "chest", "legs", "feet" -> List.of(name);
            case "hand" -> List.of("mainhand", "offhand");
            case "armor" -> List.of("feet", "legs", "chest", "head");
            case "any" -> List.of("mainhand", "offhand", "feet", "legs", "chest", "head");
            default -> {
                context.report.approximated("the item goes in the inventory rather than the " + name + " slot");
                yield List.of();
            }
        };
    }

    /** Saturation is an amount since 1.21, before that a modifier on the food points. */
    private static JsonArray feed(JsonObject json, String entity) {
        double food = Json.number(json, 0, "nutrition", "food");
        double saturation = Json.number(json, 0, "saturation");
        if (VersionBits.FEED_SATURATION_IS_MODIFIER) {
            saturation *= food * 2;
        }
        return Json.array(modifyResource("food", "add", food, entity),
                modifyResource("saturation", "add", saturation, entity));
    }

    private static JsonObject modifyResource(String resource, String operation, double value, String entity) {
        return Json.obj("type", "creraces:modify_value", "resource", resource, "operation", operation,
                "value", value, "entity", entity);
    }

    /** Changes the value of a resource power, within its min and max. */
    private JsonArray changeResource(JsonObject json) {
        ResourceLocation power = context.resolvePower(Json.string(json, "resource", ""));
        String operation = Json.string(json, "operation", "add");
        double change = Json.number(json, 0, "change");
        return resourceChange(power, operation.equals("set") ? "set" : "add", change);
    }

    private JsonArray modifyResourceWithModifier(JsonObject json) {
        ResourceLocation power = context.resolvePower(Json.string(json, "resource", ""));
        List<Modifiers.Change> changes = Modifiers.changes(json.get("modifier"));
        if (changes.size() > 1) {
            context.report.approximated("the modifiers change the value one after another, each from the last result");
        }
        JsonArray actions = new JsonArray();
        changes.forEach(change -> actions.addAll(resourceChange(power, change.operation(), change.value())));
        return actions;
    }

    JsonArray resourceChange(ResourceLocation power, String operation, double value) {
        JsonObject resource = context.power(power);
        if (resource != null && Json.type(resource).equals("cooldown")) {
            return Json.array(Json.obj("type", "creraces:modify_value", "cooldown", power.toString(),
                    "operation", operation, "value", value));
        }
        String state = Context.state(power);
        JsonArray actions = Json.array(Json.obj("type", "creraces:modify_value", "state", state,
                "operation", operation, "value", value, "persistent", true));
        if (resource != null) {
            double min = Json.number(resource, Integer.MIN_VALUE, "min");
            double max = Json.number(resource, Integer.MAX_VALUE, "max");
            JsonElement stat = Json.element("state:" + state);
            actions.add(Json.obj("type", "creraces:conditional",
                    "condition", ConditionTranslator.compare(stat, ">", max),
                    "if_true", Json.array(Json.obj("type", "creraces:modify_value", "state", state,
                            "value", max, "persistent", true))));
            actions.add(Json.obj("type", "creraces:conditional",
                    "condition", ConditionTranslator.compare(stat, "<", min),
                    "if_true", Json.array(Json.obj("type", "creraces:modify_value", "state", state,
                            "value", min, "persistent", true))));
        }
        return actions;
    }

    private JsonArray triggerCooldown(JsonObject json) {
        ResourceLocation power = context.resolvePower(Json.string(json, "power", ""));
        JsonObject target = context.power(power);
        double cooldown = target != null ? Json.number(target, 0, "cooldown") : 0;
        return Json.array(Json.obj("type", "creraces:modify_value", "cooldown", power.toString(), "value", cooldown));
    }

    private JsonArray addXp(JsonObject json, String entity) {
        JsonArray actions = new JsonArray();
        int points = (int) Json.number(json, 0, "points");
        int levels = (int) Json.number(json, 0, "levels");
        if (points != 0) {
            actions.addAll(commands.rewrite("xp add @s " + points + " points", entity));
        }
        if (levels != 0) {
            actions.addAll(commands.rewrite("xp add @s " + levels + " levels", entity));
        }
        return actions;
    }

    private JsonArray advancement(String type, JsonObject json, String entity) {
        String verb = type.startsWith("grant") ? "grant" : "revoke";
        return commands.rewrite("advancement " + verb + " @s only " + Json.id(Json.string(json, "advancement", "")),
                entity);
    }

    /**
     * Runs actions from another entity's position and view. "self" is that entity, but the player
     * still owns the result.
     */
    private JsonArray actingFrom(String entity, JsonArray actions) {
        if (entity.equals(SELF)) {
            return actions;
        }
        context.report.approximated("the player owns what the other entity does, for teams and kill credit");
        return Json.array(Json.obj("type", "creraces:act_from", "actions", actions));
    }

    JsonArray fireProjectile(JsonObject json, String entity) {
        if (!entity.equals(SELF)) {
            return actingFrom(entity, fireProjectile(json, SELF));
        }
        JsonObject projectile = Json.obj("type", "creraces:launch_projectile",
                "projectile", Json.id(Json.string(json, "entity_type", "minecraft:arrow")),
                "speed", Json.number(json, 1.5, "speed"), "inaccuracy", Json.number(json, 1, "divergence"));
        if (json.has("projectile_action")) {
            context.report.skipped("an action on the fired projectile");
        }
        if (json.has("tag")) {
            context.report.approximated("the projectile's NBT is left off");
        }
        if (Json.number(json, 0, "interval") > 0 || Json.number(json, 0, "start_delay") > 0) {
            context.report.approximated("every projectile is fired at once");
        }
        JsonArray actions = new JsonArray();
        int count = Math.max(1, (int) Json.number(json, 1, "count"));
        for (int i = 0; i < count; i++) {
            actions.add(projectile.deepCopy());
        }
        if (json.has("sound")) {
            actions.add(Json.obj("type", "creraces:play_sound", "sound", Json.id(Json.string(json, "sound", "")),
                    "position", Json.obj("from", entity)));
        }
        actions.addAll(entity(json.get("shooter_action"), entity));
        return actions;
    }

    private JsonArray areaOfEffect(JsonObject json, String entity) {
        if (!entity.equals(SELF)) {
            return actingFrom(entity, areaOfEffect(json, SELF));
        }
        // The old name of "include_actor"
        boolean includeActor = Json.bool(json, "include_actor", Json.bool(json, "include_target", false));
        JsonObject aoe = Json.obj("type", "creraces:aoe", "radius", Json.number(json, 16, "radius"),
                "shape", areaShape(json), "targets", includeActor ? Json.array("all") : Json.array("all", "!source"),
                "position", Json.obj("from", entity),
                "actions", bientity(json.get("bientity_action"), SELF, TARGET));
        JsonObject condition = conditions.bientity(json.get("bientity_condition"), SELF,
                TARGET);
        if (condition != null) {
            aoe.add("condition", condition);
        }
        return Json.array(aoe);
    }

    /** A cube by default. Stars become spheres. */
    private String areaShape(JsonObject json) {
        String shape = Json.string(json, "shape", "cube").toLowerCase(Locale.ROOT);
        if (shape.equals("star")) {
            context.report.approximated("a star-shaped area is filled as a sphere");
            return "sphere";
        }
        return shape;
    }

    private JsonArray raycast(JsonObject json, String entity) {
        if (!entity.equals(SELF)) {
            return actingFrom(entity, raycast(json, SELF));
        }
        if (json.has("block_action") || json.has("hit_action") || json.has("miss_action")
                || json.has("command_at_hit") || json.has("command_along_ray")) {
            context.report.approximated("the raycast only acts on the entity it hits");
        }
        // Origins defaults to the player's reach
        JsonObject raycast = Json.obj("type", "creraces:raycast",
                "range", Json.number(json, 3, "entity_distance", "distance"), "targets", Json.array("all"),
                "actions", bientity(json.get("bientity_action"), SELF, TARGET));
        JsonObject condition = conditions.bientity(json.get("bientity_condition"), SELF,
                TARGET);
        if (condition != null) {
            raycast.add("condition", condition);
        }
        JsonArray actions = entity(json.get("before_action"), SELF);
        actions.add(raycast);
        return actions;
    }

    /** Maps Origins' destruction types to our block handling. */
    private JsonObject explode(JsonObject json, JsonObject position) {
        String destruction = switch (Json.string(json, "destruction_type", "break").toLowerCase(Locale.ROOT)) {
            case "none", "keep" -> "none";
            case "destroy", "destroy_with_decay" -> "destroy";
            default -> "break";
        };
        JsonObject explosion = Json.obj("type", "creraces:explode", "power", Json.number(json, 4, "power"),
                "destruction", destruction, "fire", Json.bool(json, "create_fire", false),
                "damage_self", Json.bool(json, "damage_self", true), "position", position);
        for (String key : List.of("indestructible", "destructible")) {
            if (json.has(key)) {
                try {
                    explosion.add(key, Json.array(conditions.blockMatchers(json.get(key))));
                } catch (Unsupported e) {
                    context.report.approximated("every block can be blown up, as \"" + key + "\" can't be read");
                }
            }
        }
        return explosion;
    }

    private JsonArray randomTeleport(JsonObject json, String entity) {
        if (json.has("landing_block_condition") || json.has("landing_condition") || json.has("heightmap")) {
            context.report.approximated("the player lands on any solid block with room to stand");
        }
        JsonObject teleport = Json.obj("type", "creraces:random_teleport", "entity", entity,
                "width", Json.number(json, 8, "area_width"), "height", Json.number(json, 8, "area_height"),
                "on_fail", entity(json.get("fail_action"), entity));
        if (json.has("attempts")) {
            teleport.addProperty("attempts", (int) Json.number(json, 1, "attempts"));
        }
        // Runs only if the teleport worked, as a failed one stops the chain
        JsonArray actions = Json.array(teleport);
        actions.addAll(entity(json.get("success_action"), entity));
        return actions;
    }

    /** Runs the entity and item actions on each matching stack, then drops it, or only "amount" of it. */
    private JsonArray dropInventory(JsonObject json, String entity) {
        if (Json.string(json, "inventory_type", "inventory").equalsIgnoreCase("power")) {
            throw Unsupported.feature("dropping the items of an inventory power");
        }
        if (Json.bool(json, "throw_randomly", false)) {
            context.report.approximated("the items fall in front of the player instead of flying off at random");
        }
        JsonArray run = entity(json.get("entity_action"), entity);
        run.addAll(item(json.get("item_action"), entity));
        JsonObject drop = Json.obj("type", "creraces:drop_inventory", "slots", Json.array(List.of("event")),
                "entity", entity);
        if (json.has("amount")) {
            drop.addProperty("amount", Math.abs((int) Json.number(json, 0, "amount")));
        }
        run.add(drop);
        JsonObject each = Json.obj("type", "creraces:for_each_item", "slots", Json.array(inventorySlots(json)),
                "actions", run, "entity", entity);
        JsonObject condition = conditions.eventItem(json.get("item_condition"));
        if (condition != null) {
            each.add("condition", condition);
        }
        return Json.array(each);
    }

    /** Runs the entity action and replaces each matching stack, then runs the item action on the new one. */
    private JsonArray replaceInventory(JsonObject json, String entity) {
        JsonObject stack = Json.object(json, "stack");
        if (stack == null) {
            throw Unsupported.unknown("\"replace_inventory\" without a stack");
        }
        if (Json.string(json, "inventory_type", "inventory").equalsIgnoreCase("power")) {
            throw Unsupported.feature("changing the items in an inventory power");
        }
        if (stack.has("components") || stack.has("tag") || stack.has("nbt") || Json.bool(json, "merge_nbt", false)) {
            context.report.approximated("the new stack is the plain item, without its data");
        }
        String item = Json.id(Json.string(stack, "id", Json.string(stack, "item", "minecraft:air")));
        double count = Json.number(stack, 1, "count", "amount");
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        JsonArray actions = new JsonArray();
        for (String slot : eachSlot(json)) {
            JsonArray replace = entity(json.get("entity_action"), entity);
            replace.add(Json.obj("type", "creraces:set_item", "slot", slot, "item", item, "count", count,
                    "entity", entity));
            JsonArray onNewStack = item(json.get("item_action"), entity);
            if (!onNewStack.isEmpty()) {
                replace.add(Json.obj("type", "creraces:for_each_item", "slots", Json.array(List.of(slot)),
                        "actions", onNewStack, "entity", entity));
            }
            if (match.matchesAnything()) {
                actions.addAll(replace);
            } else {
                actions.add(Json.obj("type", "creraces:conditional",
                        "condition", match.condition(keys -> Json.merge(Json.obj("type", "creraces:has_item",
                                "slot", slot, "entity", entity), keys)),
                        "if_true", replace, "if_false", new JsonArray()));
            }
        }
        return actions;
    }

    /** Defaults to the inventory, the armor and the off hand. */
    private static List<String> eachSlot(JsonObject json) {
        List<String> origins = Json.strings(json.get("slots"));
        origins.addAll(Json.strings(json.get("slot")));
        List<String> slots = new ArrayList<>();
        for (String slot : origins.isEmpty() ? List.of("inventory", "armor", "offhand") : slotNames(origins)) {
            switch (slot) {
                case "armor" -> slots.addAll(List.of("feet", "legs", "chest", "head"));
                case "hands" -> slots.addAll(List.of("mainhand", "offhand"));
                case "inventory" -> slots.addAll(indices("*", 0, 36));
                default -> slots.add(slot);
            }
        }
        return slots;
    }

    private JsonArray modifyStat(JsonObject json, String entity) {
        if (!entity.equals(SELF)) {
            throw Unsupported.feature("changing another entity's statistics");
        }
        JsonObject stat = Json.object(json, "stat");
        if (stat == null || !Json.id(Json.string(stat, "type", "minecraft:custom")).equals("minecraft:custom")) {
            throw Unsupported.feature("changing a statistic other than a custom one");
        }
        double amount = 0;
        for (Modifiers.Change change : Modifiers.changes(json.get("modifier"))) {
            if (!change.operation().equals("add")) {
                throw Unsupported.feature("multiplying or setting a statistic");
            }
            amount += change.value();
        }
        return Json.array(Json.obj("type", "creraces:award_stat", "stat", Json.id(Json.string(stat, "id", "")),
                "amount", amount));
    }

    /** Runs with each vehicle or passenger as the target. */
    private JsonArray ridingActions(JsonObject json, String entity, String on) {
        if (!entity.equals(SELF)) {
            return actingFrom(entity, ridingActions(json, SELF, on));
        }
        JsonArray run = entity(Json.first(json, "entity_action", "action"), TARGET);
        run.addAll(bientity(json.get("bientity_action"), SELF, TARGET));
        JsonObject riding = Json.obj("type", "creraces:riding_actions", "on", on,
                "recursive", Json.bool(json, "recursive", false), "actions", run);
        JsonObject condition = conditions.bientity(json.get("bientity_condition"), SELF,
                TARGET);
        if (condition != null) {
            riding.add("condition", condition);
        }
        return Json.array(riding);
    }

    /**
     * Turns a selector with a distance into an area around the player, only for players with @a and
     * @p. Selectors without a distance would reach the whole world.
     */
    private JsonArray selectorAction(JsonObject json, String entity) {
        if (!entity.equals(SELF)) {
            return actingFrom(entity, selectorAction(json, SELF));
        }
        String selector = Json.string(json, "selector", "");
        Matcher distance = SELECTOR_DISTANCE.matcher(selector);
        if (!distance.find()) {
            throw Unsupported.feature("the selector " + selector + " without a distance limit");
        }
        context.report.approximated("the selector " + selector + " is read as everything within its distance");
        JsonObject condition = conditions.bientity(json.get("bientity_condition"), SELF,
                TARGET);
        if (selector.startsWith("@a") || selector.startsWith("@p")) {
            condition = ConditionTranslator.both(condition, Json.obj("type", "creraces:entity_type",
                    "entity_type", "minecraft:player", "entity", TARGET));
        }
        JsonObject aoe = Json.obj("type", "creraces:aoe", "radius", Double.parseDouble(distance.group(1)),
                "targets", Json.array("all"), "position", Json.obj("from", entity),
                "actions", bientity(json.get("bientity_action"), SELF, TARGET));
        if (condition != null) {
            aoe.add("condition", condition);
        }
        return Json.array(aoe);
    }

    /**
     * Gives the cloud's effects to everything in its radius at once, including its owner. They come
     * from "effect", "effects" or the custom effects in 1.21's "effect_component". Potions in there
     * aren't supported.
     */
    private JsonArray effectCloud(JsonObject json, String entity) {
        context.report.approximated("the cloud's effects are given at once to everything inside it");
        List<JsonObject> effects = Json.objects(json.get("effect"));
        effects.addAll(Json.objects(json.get("effects")));
        JsonElement component = json.get("effect_component");
        if (component != null && component.isJsonObject()) {
            effects.addAll(Json.objects(component.getAsJsonObject().get("custom_effects")));
        }
        if (component != null && (component.isJsonPrimitive()
                || component.isJsonObject() && component.getAsJsonObject().has("potion"))) {
            String potion = component.isJsonPrimitive() ? component.getAsString()
                    : Json.string(component.getAsJsonObject(), "potion", "");
            List<JsonObject> potionEffects = VersionBits.potionEffects(potion);
            if (potionEffects == null) {
                throw Unsupported.unknown("unknown potion \"" + potion + "\"");
            }
            effects.addAll(potionEffects);
        }
        JsonArray onEach = new JsonArray();
        for (JsonObject effect : effects) {
            onEach.add(effect(effect, TARGET));
        }
        return Json.array(Json.obj("type", "creraces:aoe", "radius", Json.number(json, 3, "radius"),
                "targets", Json.array("all"), "position", Json.obj("from", entity), "actions", onEach));
    }

    /** Switches a power on or off with a state its traits check (see Context.grantedPowers). */
    private JsonArray grantPower(boolean grant, JsonObject json, String entity) {
        ResourceLocation power = context.resolvePower(Json.string(json, "power", ""));
        if (!exists(power)) {
            throw Unsupported.feature("granting " + power + ", which isn't in any installed pack");
        }
        if (context.data.builtinAbilities.containsKey(power)) {
            context.report.approximated("the ability of " + power + " can be used whether or not it is granted");
        }
        return Json.array(grantState(grant, power, entity));
    }

    private JsonObject grantState(boolean grant, ResourceLocation power, String entity) {
        context.grantedPowers.add(power);
        boolean own = context.originPowers.contains(power);
        double value = own ? (grant ? 0 : -1) : (grant ? 1 : 0);
        JsonObject state = Json.obj("type", "creraces:modify_value", "state", Context.grantState(power),
                "value", value, "persistent", true);
        if (!entity.equals(SELF)) {
            // Other players only have the traits if they have the same origin
            context.report.approximated("only another player of this origin gains or loses the power");
            state.addProperty("entity", entity);
        }
        return state;
    }

    /**
     * Switches off every power granted with this "source". The origin itself is the source of its
     * own powers. Doesn't know about powers from commands.
     */
    private JsonArray revokeAllPowers(JsonObject json, String entity) {
        ResourceLocation source = ResourceLocation.tryParse(Json.string(json, "source", ""));
        if (source == null) {
            throw Unsupported.unknown("\"revoke_all_powers\" without a valid source");
        }
        context.report.approximated("only powers this origin's own actions give can be taken away");
        JsonArray actions = new JsonArray();
        for (ResourceLocation power : context.powersFrom(source)) {
            if (exists(power)) {
                actions.add(grantState(false, power, entity));
            }
        }
        return actions;
    }

    /** Whether a pack has the power, or it is one of Origins' own. */
    private boolean exists(ResourceLocation power) {
        return context.power(power) != null || context.data.isBuiltinPower(power);
    }

    /** Runs the actions on each matching stack. With process_mode "items" the entity action runs for each item. */
    private JsonArray modifyInventory(JsonObject json, String entity) {
        if (Json.string(json, "inventory_type", "inventory").equalsIgnoreCase("power")) {
            throw Unsupported.feature("changing the items in an inventory power");
        }
        List<String> slots = inventorySlots(json);
        JsonArray run = entity(json.get("entity_action"), entity);
        run.addAll(item(json.get("item_action"), entity));
        JsonObject each = Json.obj("type", "creraces:for_each_item", "slots", Json.array(slots),
                "actions", run, "entity", entity);
        JsonObject condition = conditions.eventItem(json.get("item_condition"));
        if (condition != null) {
            each.add("condition", condition);
        }
        if (Json.string(json, "process_mode", "stacks").equalsIgnoreCase("items")) {
            each.addProperty("per_item", true);
        }
        int limit = (int) Json.number(json, 0, "limit");
        if (limit > 0) {
            each.addProperty("limit", limit);
        }
        return Json.array(each);
    }

    /** Defaults to every slot. */
    private List<String> inventorySlots(JsonObject json) {
        List<String> origins = Json.strings(json.get("slots"));
        origins.addAll(Json.strings(json.get("slot")));
        if (origins.isEmpty()) {
            context.report.approximated("the player's inventory and equipment are gone through, not the ender chest");
            return new ArrayList<>(List.of("inventory"));
        }
        return slotNames(origins);
    }

    /** Splits groups like armor.* into their slots. */
    List<String> singleSlots(List<String> origins) {
        List<String> single = new ArrayList<>();
        for (String slot : slotNames(origins)) {
            switch (slot) {
                case "armor" -> single.addAll(List.of("feet", "legs", "chest", "head"));
                case "hands" -> single.addAll(List.of("mainhand", "offhand"));
                // Items already go there
                case "inventory" -> {
                }
                default -> single.add(slot);
            }
        }
        return single;
    }

    /** From the slot names and numbers of /item. */
    private static List<String> slotNames(List<String> origins) {
        List<String> slots = new ArrayList<>();
        for (String slot : origins) {
            String name = slot.toLowerCase(Locale.ROOT);
            if (name.chars().allMatch(Character::isDigit)) {
                slots.add(slotNumber(Integer.parseInt(name)));
                continue;
            }
            int dot = name.lastIndexOf('.');
            String group = dot < 0 ? name : name.substring(0, dot);
            String index = dot < 0 ? "" : name.substring(dot + 1);
            switch (group) {
                case "weapon" -> slots.add(index.equals("offhand") ? "offhand" : index.equals("*") ? "hands"
                        : "mainhand");
                case "armor" -> {
                    if (!index.equals("*") && !List.of("head", "chest", "legs", "feet").contains(index)) {
                        throw Unsupported.feature("the item slot " + slot);
                    }
                    slots.add(index.equals("*") ? "armor" : index);
                }
                case "hotbar" -> slots.addAll(indices(index, 0, 9));
                case "inventory" -> slots.addAll(indices(index, 9, 27));
                case "container" -> slots.addAll(index.equals("*") ? List.of("inventory") : List.of(index));
                default -> throw Unsupported.feature("the item slot " + slot);
            }
        }
        return slots;
    }

    /** Slot numbers as in /item, for the inventory, hands and armor. */
    private static String slotNumber(int number) {
        if (number < 36) {
            return String.valueOf(number);
        }
        return switch (number) {
            case 98 -> "mainhand";
            case 99 -> "offhand";
            case 100 -> "feet";
            case 101 -> "legs";
            case 102 -> "chest";
            case 103 -> "head";
            default -> throw Unsupported.feature("the item slot " + number);
        };
    }

    /** {@code index} is a number or "*" for all of them. */
    private static List<String> indices(String index, int first, int size) {
        List<String> slots = new ArrayList<>();
        if (index.equals("*")) {
            for (int i = 0; i < size; i++) {
                slots.add(String.valueOf(first + i));
            }
            return slots;
        }
        try {
            slots.add(String.valueOf(first + Integer.parseInt(index)));
        } catch (NumberFormatException e) {
            throw Unsupported.unknown("malformed item slot index '" + index + "'");
        }
        return slots;
    }

    /** Shows a message toast, without Origins' custom texture. */
    private JsonArray showToast(JsonObject json, String entity) {
        if (json.has("texture")) {
            context.report.approximated("the toast has CreRaces' background, not its own texture");
        }
        JsonObject toast = Json.obj("type", "creraces:message", "toast", true, "text", literal(json.get("title")),
                "description", literal(json.get("description")), "duration", Json.number(json, 100, "duration"),
                "entity", entity);
        JsonObject icon = Json.object(json, "icon");
        if (icon != null) {
            toast.addProperty("icon", Json.id(Json.string(icon, "id", Json.string(icon, "item", "minecraft:air"))));
        }
        return Json.array(toast);
    }

    /** Strings are plain text, the rest are already text components. */
    private static JsonElement literal(@Nullable JsonElement text) {
        if (text == null || text.isJsonNull()) {
            return Json.obj("text", "");
        }
        return text.isJsonPrimitive() ? Json.obj("text", text.getAsString()) : text;
    }

    /** Runs the bi-entity action on each entity in the set. */
    private JsonArray entitySetActions(JsonObject json, String entity) {
        if (!entity.equals(SELF)) {
            throw Unsupported.feature("acting on another entity's entity set");
        }
        JsonObject run = Json.obj("type", "creraces:entity_set_actions", "set", context.entitySet(json),
                "actions", bientity(json.get("bientity_action"), SELF, TARGET));
        JsonObject condition = conditions.bientity(json.get("bientity_condition"), SELF, TARGET);
        if (condition != null) {
            run.add("condition", condition);
        }
        if (Json.bool(json, "reverse", false)) {
            run.addProperty("reverse", true);
        }
        int limit = (int) Json.number(json, 0, "limit");
        if (limit > 0) {
            run.addProperty("limit", limit);
        }
        return Json.array(run);
    }

    private JsonArray equippedItemAction(JsonObject json, String entity) {
        String slot = Json.string(json, "equipment_slot", "mainhand").toLowerCase(Locale.ROOT);
        JsonArray run = item(Json.first(json, "item_action", "action"), entity);
        if (run.isEmpty()) {
            return run;
        }
        return Json.array(Json.obj("type", "creraces:for_each_item", "slots", Json.array(slot), "actions", run,
                "entity", entity));
    }

    // ---- Item actions ----

    /**
     * Runs on the item held by {@code holder} through the "event" slot, so only use these in
     * creraces:for_each_item or an event with an item.
     */
    JsonArray item(@Nullable JsonElement action, String holder) {
        if (action == null || !action.isJsonObject()) {
            return new JsonArray();
        }
        try {
            return itemAction(action.getAsJsonObject(), holder);
        } catch (Unsupported e) {
            report(e);
            return new JsonArray();
        }
    }

    private JsonArray itemAction(JsonObject json, String holder) {
        String type = Json.type(json);
        JsonArray meta = meta(type, json, action -> item(action, holder), conditions::eventItem);
        if (meta != null) {
            return meta;
        }
        return switch (type) {
            case "damage" -> {
                if (Json.bool(json, "ignore_unbreaking", false)) {
                    context.report.approximated("Unbreaking isn't ignored");
                }
                yield Json.array(Json.obj("type", "creraces:durability", "value", -Json.number(json, 1, "amount"),
                        "operation", "add", "slot", "event", "entity", holder));
            }
            case "consume" -> Json.array(Json.obj("type", "creraces:consume_item", "slot", "event",
                    "amount", Json.number(json, 1, "amount")));
            case "holder_action" -> entity(Json.first(json, "action", "entity_action"), holder);
            case "remove_enchantment" -> removeEnchantment(json, holder);
            case "merge_custom_data", "merge_nbt" -> {
                JsonElement nbt = json.get("nbt");
                if (nbt == null) {
                    throw Unsupported.unknown("\"" + type + "\" without nbt");
                }
                yield Json.array(Json.obj("type", "creraces:merge_item_data", "slot", "event",
                        "data", Json.snbt(nbt), "entity", holder));
            }
            case "modify" -> {
                JsonElement modifier = json.get("modifier");
                if (modifier == null || !modifier.isJsonPrimitive()) {
                    throw Unsupported.feature("an item modifier written out in place");
                }
                yield Json.array(Json.obj("type", "creraces:modify_item", "slot", "event",
                        "modifier", Json.id(modifier.getAsString()), "entity", holder));
            }
            case "modify_item_cooldown" -> {
                JsonArray changes = new JsonArray();
                for (Modifiers.Change change : Modifiers.changes(json.has("modifier") ? json.get("modifier")
                        : json.get("modifiers"))) {
                    if (change.operation().startsWith("at_")) {
                        throw Unsupported.feature("keeping an item's cooldown above or below a number");
                    }
                    if (!change.operation().equals("set")) {
                        context.report.approximated("the item's cooldown changes from what is left of it");
                    }
                    changes.add(Json.obj("type", "creraces:item_cooldown", "slot", "event",
                            "operation", change.operation(), "ticks", change.value(), "entity", holder));
                }
                yield changes;
            }
            default -> throw Unsupported.unknown("unknown item action \"" + Json.fullType(json) + "\"");
        };
    }

    /** Removes the named enchantments or all of them, or lowers them by "levels". */
    private JsonArray removeEnchantment(JsonObject json, String holder) {
        if (Json.bool(json, "reset_repair_cost", false)) {
            context.report.approximated("the item's repair cost stays as it is");
        }
        List<String> enchantments = Json.strings(json.get("enchantment"));
        enchantments.addAll(Json.strings(json.get("enchantments")));
        if (enchantments.isEmpty()) {
            return Json.array(enchantmentChange(json, holder));
        }
        JsonArray actions = new JsonArray();
        for (String enchantment : enchantments) {
            JsonObject change = enchantmentChange(json, holder);
            change.addProperty("enchantment", Json.id(enchantment));
            actions.add(change);
        }
        return actions;
    }

    /** Applies to every enchantment if none is named. */
    private static JsonObject enchantmentChange(JsonObject json, String holder) {
        JsonObject change = json.has("levels")
                ? Json.obj("type", "creraces:enchant", "operation", "add", "level", -Json.number(json, 0, "levels"))
                : Json.obj("type", "creraces:enchant", "operation", "remove");
        change.addProperty("slot", "event");
        change.addProperty("entity", holder);
        return change;
    }

    // ---- Bi-entity actions ----

    JsonArray bientity(@Nullable JsonElement action, String actor, String target) {
        if (action == null || !action.isJsonObject()) {
            return new JsonArray();
        }
        JsonObject json = action.getAsJsonObject();
        try {
            return bientityAction(json, actor, target);
        } catch (Unsupported e) {
            report(e);
            return new JsonArray();
        }
    }

    private JsonArray bientityAction(JsonObject json, String actor, String target) {
        String type = Json.type(json);
        JsonArray meta = meta(type, json, action -> bientity(action, actor, target),
                condition -> conditions.bientity(condition, actor, target));
        if (meta != null) {
            return meta;
        }
        return switch (type) {
            case "actor_action" -> entity(json.get("action"), actor);
            case "target_action" -> entity(json.get("action"), target);
            case "invert" -> bientity(json.get("action"), target, actor);
            case "damage" -> Json.array(damage(json, target, actor));
            case "add_velocity" -> {
                if (!actor.equals(SELF)) {
                    throw Unsupported.feature("a push from another entity");
                }
                context.report.approximated("the push moves the target away from the player");
                double[] velocity = Json.vector(json, "velocity", "x", "y", "z", new double[3]);
                double z = velocity[2];
                yield Json.array(Json.obj("type", "creraces:apply_velocity", "mode", z >= 0 ? "push" : "pull",
                        "strength", Math.abs(z), "y", velocity[1], "entity", target));
            }
            case "mount" -> Json.array(Json.obj("type", "creraces:mount", "entity", actor, "vehicle", target));
            case "set_in_love" -> playerOnTarget("creraces:breed", actor, target);
            case "tame" -> playerOnTarget("creraces:tame", actor, target);
            case "leash" -> playerOnTarget("creraces:leash", actor, target);
            case "add_to_set", "add_to_entity_set", "remove_from_set", "remove_from_entity_set" ->
                    entitySetChange(type.startsWith("add"), json, actor, target);
            default -> throw Unsupported.unknown("unknown bi-entity action \"" + Json.fullType(json) + "\"");
        };
    }

    /** Only works on the player's own set. */
    private JsonArray entitySetChange(boolean add, JsonObject json, String actor, String target) {
        if (!actor.equals(SELF)) {
            throw Unsupported.feature("changing an entity set that isn't the player's");
        }
        JsonObject change = Json.obj("type", "creraces:modify_entity_set", "set", context.entitySet(json),
                "operation", add ? "add" : "remove", "entity", target);
        if (add && json.has("time_limit")) {
            change.addProperty("duration", Json.number(json, 0, "time_limit"));
        }
        return Json.array(change);
    }

    /** Taming, breeding and leashing only work from the player on the target. */
    private static JsonArray playerOnTarget(String type, String actor, String target) {
        if (!actor.equals(SELF) || !target.equals(TARGET)) {
            throw Unsupported.feature("\"" + type + "\" by anyone but the player");
        }
        return Json.array(Json.obj("type", type));
    }

    // ---- Block actions ----

    JsonArray block(@Nullable JsonElement action, JsonObject position) {
        if (action == null || !action.isJsonObject()) {
            return new JsonArray();
        }
        JsonObject json = action.getAsJsonObject();
        try {
            return blockAction(json, position);
        } catch (Unsupported e) {
            report(e);
            return new JsonArray();
        }
    }

    private JsonArray blockAction(JsonObject json, JsonObject position) {
        String type = Json.type(json);
        JsonArray meta = meta(type, json, action -> block(action, position),
                condition -> conditions.blockAt(condition, position));
        if (meta != null) {
            return meta;
        }
        return switch (type) {
            case "set_block", "add_block" -> Json.array(Json.obj("type", "creraces:place_block",
                    "block", Json.id(Json.string(json, "block", "")), "position", position,
                    "overwrite", type.equals("set_block")));
            case "spawn_entity" -> spawnEntity(json, null, position);
            case "execute_command" -> {
                context.report.approximated("a block's command runs where the player is");
                yield commands.rewrite(Json.string(json, "command", ""), SELF);
            }
            case "bonemeal" -> Json.array(Json.obj("type", "creraces:bonemeal", "position", position));
            case "explode" -> Json.array(explode(json, position));
            case "offset" -> {
                double[] offset = Json.vector(json, "offset", "x", "y", "z", new double[3]);
                yield block(Json.first(json, "block_action", "action"),
                        ConditionTranslator.offset(position, offset[0], offset[1], offset[2]));
            }
            case "modify_block_state" -> modifyBlockState(json, position);
            case "area_of_effect" -> blockArea(json, position);
            default -> throw Unsupported.unknown("unknown block action \"" + Json.fullType(json) + "\"");
        };
    }

    /** Sets a block state property. Adding and cycling aren't supported. */
    private static JsonArray modifyBlockState(JsonObject json, JsonObject position) {
        String property = Json.string(json, "property", "");
        String value;
        if (json.has("value")) {
            value = String.valueOf(Json.bool(json, "value", true));
        } else if (json.has("enum")) {
            value = Json.string(json, "enum", "").toLowerCase(Locale.ROOT);
        } else if (Json.string(json, "operation", "add").equals("set") && json.has("change")) {
            value = String.valueOf((int) Json.number(json, 0, "change"));
        } else {
            throw Unsupported.feature("adding to or cycling a block state property");
        }
        return Json.array(Json.obj("type", "creraces:update_block", "state", Json.obj(property, value),
                "position", position));
    }

    /** Runs a block action on each matching block in an area. */
    private JsonArray blockArea(JsonObject json, JsonObject position) {
        JsonObject each = Json.obj("from", "block");
        JsonObject area = Json.obj("type", "creraces:block_area", "radius", Json.number(json, 16, "radius"),
                "shape", areaShape(json), "position", position, "actions", block(json.get("block_action"), each));
        if (json.has("block_condition")) {
            area.add("condition", conditions.blockAt(json.get("block_condition"), each));
        }
        return Json.array(area);
    }
}
