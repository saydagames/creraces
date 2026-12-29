package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Translates Origins powers. Traits go in a category named after the power, passives become
 * creraces:passives traits with the power's condition, and powers on a key become abilities. If the
 * condition can't be translated, the whole power is left out.
 */
final class PowerTranslator {
    private static final String SELF = ConditionTranslator.SELF;
    private static final String TARGET = ConditionTranslator.TARGET;
    /** A standing player's size, which particle spread is based on. */
    private static final double PLAYER_WIDTH = 0.6;
    private static final double PLAYER_HEIGHT = 1.8;
    private static final double PLAYER_EYE_HEIGHT = 1.62;
    /** Vanilla's gravity. */
    private static final double NORMAL_GRAVITY = 0.08;
    /** The offhand. */
    private static final int LAST_INVENTORY_INDEX = 40;

    /** Keys in a "multiple" power that aren't sub-powers. */
    static final List<String> MULTIPLE_FIELDS = List.of("condition", "name", "description", "hidden",
            "badges", "loading_priority", "type");

    /** Origins' names for the render layers we can hide. */
    private static final Map<String, String> RENDER_LAYERS = Map.ofEntries(
            Map.entry("armor", "armor"), Map.entry("elytra", "elytra"), Map.entry("held_item", "held_item"),
            Map.entry("cape", "cape"), Map.entry("head", "head"), Map.entry("stuck_arrows", "stuck_arrows"),
            Map.entry("stuck_stingers", "stuck_stingers"), Map.entry("shoulder_parrot", "shoulder_parrot"),
            Map.entry("parrot", "shoulder_parrot"), Map.entry("trident_riptide", "trident_riptide"),
            Map.entry("deadmau5", "deadmau5"), Map.entry("deadmau5_ears", "deadmau5"));

    /** A power's name and description. */
    record Texts(JsonElement name, @Nullable JsonElement description) {
    }

    private final Context context;
    private final ConditionTranslator conditions;
    private final ActionTranslator actions;

    PowerTranslator(Context context) {
        this.context = context;
        this.conditions = new ConditionTranslator(context);
        this.actions = new ActionTranslator(context, conditions);
    }

    /** Translates a power and its sub-powers. */
    void translate(Identifier id) {
        translate(id, true);
    }

    /**
     * Adds the powers that actions grant, then the conditions to switch them on and off. Runs until
     * there are none left, since granted powers can grant others.
     */
    void finishGrants() {
        Set<Identifier> done = new HashSet<>(context.originPowers);
        boolean found = true;
        while (found) {
            found = false;
            for (Identifier power : List.copyOf(context.grantedPowers)) {
                if (done.add(power)) {
                    translate(power, false);
                    found = true;
                }
            }
        }
        for (Identifier power : context.grantedPowers) {
            JsonElement state = Json.element("state:" + Context.grantState(power));
            JsonObject gate = context.originPowers.contains(power)
                    ? ConditionTranslator.compare(state, ">=", 0)
                    : ConditionTranslator.compare(state, "==", 1);
            context.draft.gate(withSubPowers(power, context.power(power)), gate);
        }
    }

    /** The power itself and the sub-powers of a "multiple" power. */
    static Set<Identifier> withSubPowers(Identifier id, @Nullable JsonObject json) {
        Set<Identifier> ids = new LinkedHashSet<>();
        ids.add(id);
        if (json != null && Json.type(json).equals("multiple")) {
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                Identifier sub = Identifier.tryBuild(id.getNamespace(),
                        id.getPath() + "_" + entry.getKey());
                if (sub != null && !MULTIPLE_FIELDS.contains(entry.getKey()) && entry.getValue().isJsonObject()) {
                    ids.add(sub);
                }
            }
        }
        return ids;
    }

    /** {@code describe} adds it to the Passive page, unless it's hidden. */
    private void translate(Identifier id, boolean describe) {
        JsonObject json = context.power(id);
        if (json == null) {
            if (context.data.isBuiltinPower(id)) {
                builtin(id, describe);
            } else {
                context.report.begin(id);
                context.report.error("the power doesn't exist in any installed pack");
                context.report.end();
            }
            return;
        }
        Texts texts = new Texts(Context.powerName(id, json), Context.powerDescription(id, json));
        if (describe && !Json.bool(json, "hidden", false)) {
            context.draft.describe(texts.name(), texts.description());
        }
        if (!Json.type(json).equals("multiple")) {
            translateOne(id, json, texts);
            return;
        }
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (MULTIPLE_FIELDS.contains(entry.getKey()) || !entry.getValue().isJsonObject()) {
                continue;
            }
            Identifier sub = Identifier.tryBuild(id.getNamespace(), id.getPath() + "_" + entry.getKey());
            if (sub == null) {
                context.report.begin(id);
                context.report.error("the sub-power key \"" + entry.getKey() + "\" isn't a valid id");
                context.report.end();
                continue;
            }
            translateOne(sub, entry.getValue().getAsJsonObject(), texts);
        }
    }

    /** One of Origins' own powers, copied from our built-in origins. */
    private void builtin(Identifier id, boolean describe) {
        context.report.begin(id);
        JsonElement category = context.data.builtinCategory(id.getPath());
        if (category != null && category.isJsonArray()) {
            for (JsonElement trait : category.getAsJsonArray()) {
                if (trait.isJsonObject()) {
                    context.draft.trait(id.getPath(), trait.getAsJsonObject().deepCopy());
                }
            }
        }
        if (context.data.builtinAbilities.containsKey(id) && context.forItem) {
            // Items have no ability slots. The built-in powers all use the primary key
            JsonObject use = Json.obj("id", context.draft.traitId(id), "type", "creraces:on_key",
                    "key", "key.creraces.ability_a1",
                    "actions", Json.array(Json.obj("type", "creraces:use_ability", "ability", id.toString())));
            context.draft.trait(id.getPath(), use);
        } else if (context.data.builtinAbilities.containsKey(id)) {
            context.draft.builtinAbilities.add(id);
        }
        JsonObject text = context.data.builtinPowerTexts.get(id.getPath());
        if (describe && text != null && text.has("name")) {
            context.draft.describe(text.get("name"), text.get("description"));
        }
        context.report.end();
    }

    private void translateOne(Identifier id, JsonObject json, Texts texts) {
        context.report.begin(id);
        context.power = id;
        try {
            JsonObject holder = conditions.entity(json.get("condition"), SELF);
            translateType(json, holder, texts);
        } catch (Unsupported e) {
            if (e.unknown) {
                context.report.error(e.getMessage());
            } else {
                context.report.skipped(e.getMessage());
            }
        } catch (RuntimeException e) {
            // A field has the wrong type
            context.report.error("malformed power: " + e.getMessage());
        } finally {
            context.report.end();
        }
    }

    private void translateType(JsonObject json, @Nullable JsonObject holder, Texts texts) {
        String type = Json.type(json);
        switch (type) {
            case "attribute", "conditioned_attribute", "modify_attribute" -> attributes(json, holder);
            case "effect_immunity" -> effectImmunity(json, holder);
            case "fire_immunity" -> damageMultiplier(0,
                    all(holder, ConditionTranslator.damageType("#minecraft:is_fire")));
            case "invulnerability" -> damageMultiplier(0, all(holder, conditions.damage(json.get("damage_condition"))));
            case "modify_damage_taken" -> damageTaken(json, holder);
            case "modify_damage_dealt" -> damageDealt(json, holder, false);
            case "modify_projectile_damage" -> damageDealt(json, holder, true);
            case "modify_healing" -> attributeModifiers("creraces:healing_received", Modifiers.read(json), holder);
            case "creative_flight" -> add(trait("creraces:flight", holder));
            case "elytra_flight" -> {
                if (!Json.bool(json, "render_elytra", true)) {
                    context.report.approximated("the elytra is drawn while flying");
                }
                add(attributeTrait("twilight_lib:elytra_flight", 1, "add_value", holder));
            }
            case "lava_vision" -> passives(Json.obj("creraces:lava_vision", true), holder);
            case "water_vision" -> passives(Json.obj("creraces:water_vision", true), holder);
            case "water_breathing" -> passives(Json.obj("creraces:can_breathe_in_water", true,
                    "creraces:can_breathe_on_land", false), holder);
            case "like_water" -> {
                JsonObject trait = trait("creraces:aquatic_movement", holder);
                trait.addProperty("neutral_buoyancy", true);
                add(trait);
            }
            case "prevent_sprinting" -> passives(Json.obj("creraces:cannot_sprint", true), holder);
            case "disable_regen" -> passives(Json.obj("creraces:regeneration_multiplier", 0), holder);
            case "prevent_item_use" -> preventItemUse(json, holder);
            case "prevent_block_use" -> {
                for (String block : conditions.blockMatchers(json.get("block_condition"))) {
                    add(blockInteraction(block, holder, doNothing()));
                }
            }
            case "prevent_entity_use" -> {
                JsonObject trait = trait("creraces:entity_interaction", all(holder,
                        conditions.bientity(json.get("bientity_condition"), SELF, TARGET),
                        heldItem(json.get("item_condition"))));
                trait.add("targets", Json.array("all"));
                trait.add("actions", doNothing());
                add(trait);
            }
            case "prevent_sleep" -> preventSleep(json, holder);
            case "edible_item" -> edibleItem(json, holder);
            case "model_color" -> modelColor(json, holder);
            case "burn" -> {
                JsonObject trait = trait("creraces:on_tick", holder);
                trait.addProperty("interval", Json.number(json, 20, "interval"));
                trait.add("actions", Json.array(Json.obj("type", "creraces:set_on_fire",
                        "duration", Json.number(json, 0, "burn_duration") * 20, "entity", SELF)));
                add(trait);
            }
            case "damage_over_time" -> damageOverTime(json, holder);
            case "action_over_time" -> actionOverTime(json, holder);
            case "particle" -> particle(json, holder);
            case "stacking_status_effect" -> stackingStatusEffect(json, holder);
            case "resource" -> resource(json, texts);
            case "cooldown" -> hudBar(json, "cooldown:" + context.power, Json.number(json, 0, "cooldown"), texts);
            case "toggle" -> toggle(json, holder, texts, false);
            case "toggle_night_vision" -> toggle(json, holder, texts, true);
            case "simple", "dummy" -> {
                // Only a marker for other powers
            }
            case "active_self", "action_on_key_press" ->
                    ability(json, holder, texts, actions.entity(json.get("entity_action"), SELF), false);
            case "launch" -> {
                JsonArray launch = Json.array(Json.obj("type", "creraces:apply_velocity", "mode", "vector",
                        "y", Json.number(json, 0, "speed"), "entity", SELF));
                if (json.has("sound")) {
                    launch.add(Json.obj("type", "creraces:play_sound", "sound", Json.id(Json.string(json, "sound", "")),
                            "position", Json.obj("from", SELF)));
                }
                ability(json, holder, texts, launch, false);
            }
            case "fire_projectile" -> ability(json, holder, texts, actions.fireProjectile(json, SELF), false);
            case "inventory" -> inventory(json, holder, texts);
            case "action_on_land" -> event("creraces:on_land", holder,
                    actions.entity(json.get("entity_action"), SELF), json, false);
            // The killer is the actor, the player the target
            case "action_on_death" -> event("creraces:on_death", all(holder,
                            conditions.damage(json.get("damage_condition")),
                            conditions.bientity(json.get("bientity_condition"), TARGET, SELF)),
                    actions.bientity(json.get("bientity_action"), TARGET, SELF), json, false);
            case "action_on_item_pickup" -> itemPickup(json, holder);
            case "action_on_entity_use" -> {
                if (json.has("result_item_action") || json.has("held_item_action") || json.has("result_stack")) {
                    context.report.skipped("changing the held item");
                }
                event("creraces:entity_interaction", all(holder,
                                conditions.bientity(json.get("bientity_condition"), SELF, TARGET),
                                heldItem(json.get("item_condition"))),
                        actions.bientity(json.get("bientity_action"), SELF, TARGET), json, true);
            }
            case "action_on_block_use" -> {
                JsonArray use = join(actions.entity(json.get("entity_action"), SELF),
                        actions.block(json.get("block_action"), Json.obj("from", "block")));
                JsonObject condition = all(holder, heldItem(json.get("item_condition")));
                if (!use.isEmpty()) {
                    for (String block : conditions.blockMatchers(json.get("block_condition"))) {
                        add(withCooldown(blockInteraction(block, condition, use), json));
                    }
                }
            }
            case "action_on_block_place" -> blockPlace(json, holder);
            case "action_on_hit" -> event("creraces:on_hit", all(holder,
                            conditions.damage(json.get("damage_condition")),
                            conditions.bientity(json.get("bientity_condition"), SELF, TARGET)),
                    actions.bientity(json.get("bientity_action"), SELF, TARGET), json, true);
            case "self_action_on_hit", "target_action_on_hit" -> event("creraces:on_hit", all(holder,
                            conditions.damage(json.get("damage_condition")),
                            conditions.entity(json.get("target_condition"), TARGET)),
                    actions.entity(json.get("entity_action"), type.startsWith("self") ? SELF : TARGET), json, true);
            case "self_action_on_kill" -> {
                if (json.has("damage_condition")) {
                    context.report.approximated("the killing blow's damage isn't checked");
                }
                JsonArray onKill = join(actions.bientity(json.get("bientity_action"), SELF, TARGET),
                        actions.entity(json.get("entity_action"), SELF));
                event("creraces:on_kill", all(holder, conditions.entity(json.get("target_condition"), TARGET),
                        conditions.bientity(json.get("bientity_condition"), SELF, TARGET)), onKill, json, true);
            }
            // The attacker is the actor, the player the target
            case "action_when_hit" -> event("creraces:on_hurt", all(holder,
                            conditions.damage(json.get("damage_condition")),
                            conditions.bientity(json.get("bientity_condition"), TARGET, SELF)),
                    actions.bientity(json.get("bientity_action"), TARGET, SELF), json, false);
            case "self_action_when_hit", "action_when_damage_taken", "attacker_action_when_hit" ->
                    event("creraces:on_hurt", all(holder, conditions.damage(json.get("damage_condition"))),
                            actions.entity(json.get("entity_action"), type.startsWith("attacker") ? TARGET : SELF),
                            json, false);
            case "action_on_callback" -> callback(json, holder);
            case "starting_equipment" -> startingEquipment(json);
            case "entity_group" -> entityGroup(json, holder);
            case "modify_food" -> modifyFood(json, holder);
            case "modify_exhaustion" -> passives(Json.obj("creraces:exhaustion_multiplier",
                    Modifiers.factor(Modifiers.read(json))), holder);
            case "keep_inventory" -> {
                if (json.has("slots") || json.has("item_condition")) {
                    context.report.approximated("the whole inventory is kept, not only some of it");
                }
                context.report.approximated("experience is kept along with the items");
                passives(Json.obj("creraces:keep_inventory", true), holder);
            }
            case "restrict_armor", "conditioned_restrict_armor" -> restrictArmor(json, holder);
            case "phasing" -> phasing(json, holder);
            case "night_vision" -> keepEffect("minecraft:night_vision", holder);
            case "invisibility" -> {
                if (!Json.bool(json, "render_armor", true)) {
                    context.report.approximated("armor stays visible");
                }
                keepEffect("minecraft:invisibility", holder);
            }
            case "self_glow" -> {
                // Glowing is visible to everyone, in the team's colour or white
                if (json.has("entity_condition") || json.has("bientity_condition")
                        || Json.number(json, 1, "red") < 1 || Json.number(json, 1, "green") < 1
                        || Json.number(json, 1, "blue") < 1) {
                    context.report.approximated("everyone sees the glow, in the team's colour or white");
                }
                keepEffect("minecraft:glowing", holder);
            }
            case "ignore_water" -> {
                context.report.approximated("the player also can't drown and sees clearly under water");
                passives(Json.obj("creraces:unaffected_by_water", true), holder);
            }
            case "modify_swim_speed" -> {
                context.report.approximated("swimming speed is multiplied as a whole");
                passives(Json.obj("creraces:liquid_speed_multiplier", Modifiers.factor(Modifiers.read(json))), holder);
            }
            case "modify_falling" -> modifyFalling(json, holder);
            case "modify_jump" -> modifyJump(json, holder);
            case "modify_break_speed" -> modifyBreakSpeed(json, holder);
            case "modify_player_spawn" -> modifyPlayerSpawn(json);
            case "climbing" -> climbing(json, holder);
            case "scare_creepers" -> {
                context.report.approximated("creepers leave the player alone instead of fleeing");
                passives(Json.obj("creraces:respected_by_entities", Json.array("minecraft:creeper")), holder);
            }
            case "walk_on_fluid" -> walkOnFluid(json, holder);
            case "modify_type_tag" -> typeTag(json, holder);
            case "attribute_modify_transfer" -> attributeTransfer(json, holder);
            case "modify_air_speed" -> passives(Json.obj("creraces:air_speed_multiplier",
                    Modifiers.factor(Modifiers.read(json))), holder);
            case "modify_xp_gain" -> passives(Json.obj("creraces:experience_multiplier",
                    Modifiers.factor(Modifiers.read(json))), holder);
            case "conduit_power_on_land" -> passives(Json.obj("creraces:conduit_power_on_land", true), holder);
            case "prevent_game_event" -> preventGameEvent(json, holder);
            case "prevent_block_selection" -> passives(Json.obj("creraces:unselectable_blocks",
                    Json.array(conditions.blockMatchers(json.get("block_condition")))), holder);
            case "modify_harvest" -> {
                JsonObject trait = trait("creraces:mining", all(holder, minedBlock(json)));
                trait.addProperty("harvest", Json.bool(json, "allow", true));
                add(trait);
            }
            case "prevent_entity_render" -> seeEntities("creraces:hide_entities", json, holder);
            case "entity_glow" -> seeEntities("creraces:glowing_entities", json, holder);
            case "overlay" -> overlay(json, holder);
            case "prevent_death" -> {
                JsonObject trait = trait("creraces:prevent_death", all(holder,
                        conditions.damage(json.get("damage_condition"))));
                trait.add("actions", actions.entity(json.get("entity_action"), SELF));
                add(trait);
            }
            case "action_on_wake_up" -> event("creraces:on_wake_up", all(holder, minedBlock(json)),
                    join(actions.entity(json.get("entity_action"), SELF),
                            actions.block(json.get("block_action"), blockPosition())), json, false);
            case "action_on_item_use" -> {
                if (!Json.string(json, "trigger", "finish").equals("finish")) {
                    context.report.approximated("the actions run when the item is finished with");
                }
                if (json.has("item_action")) {
                    context.report.skipped("an action on the item, which is used up by then");
                }
                event("creraces:on_item_use", all(holder, conditions.eventItem(json.get("item_condition"))),
                        actions.entity(json.get("entity_action"), SELF), json, false);
            }
            case "action_on_block_break" -> {
                if (Json.bool(json, "only_when_harvested", false)) {
                    context.report.approximated("the actions run whether or not the block drops anything");
                }
                event("creraces:on_block_break", all(holder, minedBlock(json)),
                        join(actions.entity(json.get("entity_action"), SELF),
                                actions.block(json.get("block_action"), blockPosition())), json, false);
            }
            case "prevent_item_pickup" -> {
                if (json.has("bientity_action_thrower") || json.has("bientity_action_item")
                        || json.has("item_action")) {
                    context.report.approximated("the item stays on the ground, "
                            + "without the actions on it or its thrower");
                }
                JsonObject trait = trait("creraces:on_item_pickup",
                        all(holder, conditions.eventItem(json.get("item_condition"))));
                trait.addProperty("cancel", true);
                add(trait);
            }
            case "modify_status_effect_duration", "modify_status_effect_amplifier" -> statusEffectChange(json, holder);
            case "prevent_elytra_flight" -> {
                if (json.has("entity_action")) {
                    context.report.skipped("an action when gliding is stopped");
                }
                passives(Json.obj("creraces:cannot_glide", true), holder);
            }
            case "grounded" -> passives(Json.obj("creraces:grounded", true), holder);
            case "swimming" -> passives(Json.obj("creraces:swimming", true), holder);
            case "shaking" -> passives(Json.obj("creraces:shaking", true), holder);
            case "prevent_feature_render" -> hiddenLayers(json, holder);
            case "modify_insomnia_ticks" -> passives(Json.obj("creraces:insomnia_multiplier",
                    Modifiers.factor(Modifiers.read(json))), holder);
            case "freeze" -> freeze(holder);
            case "no_cobweb_slowdown", "master_of_webs_no_slowdown" -> {
                context.report.approximated("cobwebs are passed through, as Arachnid's are");
                passives(Json.obj("creraces:phasing", Json.obj("blocks", Json.array("minecraft:cobweb"),
                        "blacklist", false)), holder);
            }
            case "modify_lava_speed" -> passives(Json.obj("creraces:liquid_speed_multiplier",
                    Modifiers.factor(Modifiers.read(json))), all(holder,
                    Json.obj("type", "creraces:in_block", "block", Json.array("minecraft:lava"), "entity", SELF)));
            case "modify_camera_submersion" -> cameraSubmersion(json, holder);
            case "modify_slipperiness" -> {
                JsonObject trait = trait("creraces:slipperiness", all(holder, minedBlock(json)));
                trait.addProperty("multiplier", Modifiers.factor(Modifiers.read(json)));
                add(trait);
            }
            case "prevent_entity_collision" -> add(trait("creraces:pass_through_entities", all(holder,
                    conditions.bientity(json.get("bientity_condition"), SELF, TARGET))));
            case "action_on_being_used", "prevent_being_used" -> beingUsed(json, holder,
                    type.equals("prevent_being_used"));
            case "game_event_listener" -> gameEventListener(json, holder);
            case "recipe" -> recipe(json, holder);
            case "modify_crafting" -> modifyCrafting(json, holder);
            case "item_on_item" -> itemOnItem(json, holder);
            case "modify_grindstone" -> grindstone(json, holder);
            case "replace_loot_table" -> lootTable(json, holder);
            case "modify_enchantment_level" -> enchantmentLevel(json, holder);
            case "tooltip" -> tooltip(json, holder);
            case "shader" -> {
                if (Json.bool(json, "toggleable", true)) {
                    context.report.approximated("the shader can't be switched off with a key");
                }
                JsonObject trait = trait("creraces:shader", holder);
                trait.addProperty("shader", postEffect(Json.string(json, "shader", "")));
                add(trait);
            }
            case "modify_block_render" -> blockRender(json, holder);
            case "modify_fluid_render" -> fluidRender(json, holder);
            case "status_bar_texture" ->
                    context.report.approximated("the HUD keeps CreRaces' own look, without this power's");
            case "prevent_block_place" -> preventBlockPlace(json, holder);
            case "entity_set" -> entitySet(json, holder);
            case "pose" -> pose(json, holder);
            case "modify_fov" -> {
                if (!Json.bool(json, "affected_by_fov_effect_scale", true)) {
                    context.report.approximated("the FOV Effects setting still scales the change");
                }
                passives(Json.obj("creraces:fov_multiplier", Modifiers.factor(Modifiers.read(json))), holder);
            }
            case "modify_velocity" -> modifyVelocity(json, holder);
            case "prevent_entity_selection" -> seeEntities("creraces:unselectable_entities", json, holder);
            default -> throw Unsupported.unknown("unknown power type \"" + Json.fullType(json) + "\"");
        }
    }

    // ---- Building blocks ----

    private String category() {
        return context.power.getPath();
    }

    private JsonObject trait(String type, @Nullable JsonObject condition) {
        JsonObject trait = Json.obj("id", context.draft.traitId(context.power), "type", type);
        if (condition != null) {
            trait.add("condition", condition);
        }
        return trait;
    }

    private void add(JsonObject trait) {
        context.draft.trait(category(), trait);
    }

    private void passives(JsonObject passives, @Nullable JsonObject condition) {
        context.draft.passives(category(), context.power, passives, condition);
    }

    /** Addons use the effect's file, "minecraft:shaders/post/invert.json" for "minecraft:invert". */
    private static String postEffect(String shader) {
        return Json.id(shader).replaceFirst(":shaders/post/(.+)\\.json$", ":$1");
    }

    /** Combines the conditions, skipping null. Null if there are none. */
    @Nullable
    private static JsonObject all(@Nullable JsonObject... parts) {
        List<JsonObject> present = Arrays.stream(parts).filter(Objects::nonNull).toList();
        return present.isEmpty() ? null : ConditionTranslator.and(present);
    }

    private static JsonArray join(JsonArray... parts) {
        JsonArray joined = new JsonArray();
        for (JsonArray part : parts) {
            joined.addAll(part.deepCopy());
        }
        return joined;
    }

    /** Does nothing, successfully. Interaction traits only cancel a click if an action succeeds. */
    private static JsonArray doNothing() {
        return Json.array(Json.obj("type", "creraces:conditional", "condition", ConditionTranslator.always(),
                "if_true", new JsonArray()));
    }

    /** Adds a trait that runs the actions, if there are any left. */
    private void event(String type, @Nullable JsonObject condition, JsonArray eventActions, JsonObject json,
            boolean anyTarget) {
        if (eventActions.isEmpty()) {
            return;
        }
        JsonObject trait = trait(type, condition);
        if (anyTarget) {
            trait.add("targets", Json.array("all"));
        }
        trait.add("actions", eventActions);
        add(withCooldown(trait, json));
    }

    private static JsonObject withCooldown(JsonObject trait, JsonObject json) {
        double cooldown = Json.number(json, 0, "cooldown");
        if (cooldown > 0) {
            trait.addProperty("cooldown", cooldown);
        }
        return trait;
    }

    private JsonObject blockInteraction(String block, @Nullable JsonObject condition, JsonArray use) {
        JsonObject trait = trait("creraces:block_interaction", condition);
        trait.addProperty("block", block);
        trait.add("actions", use);
        return trait;
    }

    private void damageMultiplier(double multiplier, @Nullable JsonObject condition) {
        JsonObject trait = trait("creraces:damage_multiplier", condition);
        trait.addProperty("multiplier", multiplier);
        add(trait);
    }

    private JsonObject attributeTrait(String attribute, double value, String operation,
            @Nullable JsonObject condition) {
        JsonObject trait = trait("creraces:attribute_modifier", condition);
        trait.addProperty("attribute", attribute);
        trait.addProperty("value", value);
        trait.addProperty("operation", operation);
        return trait;
    }

    private void attributeModifiers(String attribute, List<Modifiers.Modifier> modifiers,
            @Nullable JsonObject condition) {
        for (Modifiers.Modifier modifier : modifiers) {
            if (Modifiers.isApproximate(modifier)) {
                context.report.approximated("the \"" + modifier.operation() + "\" modifier stacks like vanilla's");
            }
            add(attributeTrait(attribute, modifier.value(), Modifiers.attributeOperation(modifier), condition));
        }
    }

    private void keepEffect(String effect, @Nullable JsonObject condition) {
        JsonObject trait = trait("creraces:keep_effect", condition);
        trait.addProperty("effect", effect);
        trait.addProperty("visible", false);
        trait.addProperty("show_icon", false);
        add(trait);
    }

    /** Checks the item in the main hand. Null if any item passes. */
    @Nullable
    private JsonObject heldItem(@Nullable JsonElement itemCondition) {
        ItemMatch match = ItemMatch.of(itemCondition, context);
        if (match.matchesAnything()) {
            return null;
        }
        return match.condition(keys -> Json.merge(Json.obj("type", "creraces:has_item", "slot", "mainhand",
                "entity", SELF), keys), Json.obj("type", "creraces:smeltable", "slot", "mainhand"));
    }

    // ---- Stats and damage ----

    private void attributes(JsonObject json, @Nullable JsonObject holder) {
        String powerAttribute = json.has("attribute") ? Json.id(Json.string(json, "attribute", "")) : null;
        List<Modifiers.Modifier> modifiers = Modifiers.read(json);
        if (modifiers.isEmpty()) {
            throw Unsupported.unknown("an attribute power without modifiers");
        }
        for (Modifiers.Modifier modifier : modifiers) {
            String written = modifier.attribute() != null ? modifier.attribute() : powerAttribute;
            if (written == null) {
                throw Unsupported.unknown("a modifier that names no attribute");
            }
            String attribute = ConditionTranslator.attribute(written);
            if (attribute == null) {
                context.report.skipped("the attribute " + written + ", which no installed mod adds,");
                continue;
            }
            attributeModifiers(attribute, List.of(modifier), holder);
        }
    }

    /** Immunity to these effects, or to all others if "inverted". */
    private void effectImmunity(JsonObject json, @Nullable JsonObject holder) {
        List<String> effects = Json.strings(json.get("effect"));
        effects.addAll(Json.strings(json.get("effects")));
        if (effects.isEmpty()) {
            throw Unsupported.unknown("an effect immunity without effects");
        }
        String key = Json.bool(json, "inverted", false) ? "creraces:allowed_effects" : "creraces:negate_effects";
        passives(Json.obj(key, Json.array(effects.stream().map(Json::id).toList())), holder);
    }

    private void damageTaken(JsonObject json, @Nullable JsonObject holder) {
        DamageChange change = damageChange(json);
        // The attacker is the actor here, the player the target
        JsonObject condition = all(holder, conditions.damage(json.get("damage_condition")),
                conditions.bientity(json.get("bientity_condition"), TARGET, SELF));
        changeDamage(change, condition, false);
        event("creraces:on_hurt", condition, join(actions.entity(json.get("self_action"), SELF),
                actions.entity(json.get("attacker_action"), TARGET),
                actions.bientity(json.get("bientity_action"), TARGET, SELF)), json, false);
    }

    /** Changes the damage the player deals. */
    private void damageDealt(JsonObject json, @Nullable JsonObject holder, boolean projectile) {
        DamageChange change = damageChange(json);
        JsonObject condition = all(holder, conditions.damage(json.get("damage_condition")),
                conditions.entity(json.get("target_condition"), TARGET),
                conditions.bientity(json.get("bientity_condition"), SELF, TARGET),
                projectile ? ConditionTranslator.damageType("#minecraft:is_projectile") : null);
        changeDamage(change, condition, true);
        event("creraces:on_hit", condition, join(actions.entity(json.get("self_action"), SELF),
                actions.entity(json.get("target_action"), TARGET),
                actions.bientity(json.get("bientity_action"), SELF, TARGET)), json, true);
    }

    /** A hit's modifiers in Apoli's order: additions, multipliers, then min and max. A set value replaces them all. */
    private record DamageChange(double add, double multiplier, @Nullable Double atLeast, @Nullable Double atMost,
            @Nullable Double set) {
        boolean changesNothing() {
            return add == 0 && multiplier == 1 && atLeast == null && atMost == null && set == null;
        }
    }

    private static DamageChange damageChange(JsonObject json) {
        double add = 0;
        double multiplier = 1;
        Double atLeast = null;
        Double atMost = null;
        Double set = null;
        for (Modifiers.Modifier modifier : Modifiers.read(json)) {
            double value = modifier.value();
            switch (modifier.kind()) {
                case ADD -> add += value;
                case MULTIPLY_BASE, MULTIPLY_TOTAL -> multiplier *= 1 + value;
                case AT_LEAST -> atLeast = atLeast == null ? value : Math.max(atLeast, value);
                case AT_MOST -> atMost = atMost == null ? value : Math.min(atMost, value);
                case SET -> set = value;
            }
        }
        return new DamageChange(add, multiplier, atLeast, atMost, set);
    }

    private void changeDamage(DamageChange change, @Nullable JsonObject condition, boolean dealt) {
        if (change.changesNothing()) {
            return;
        }
        JsonObject trait = trait("creraces:damage_multiplier", condition);
        if (change.add() != 0) {
            trait.addProperty("add", change.add());
        }
        trait.addProperty("multiplier", Math.max(0, change.multiplier()));
        if (change.atLeast() != null) {
            trait.addProperty("at_least", change.atLeast());
        }
        if (change.atMost() != null) {
            trait.addProperty("at_most", change.atMost());
        }
        if (change.set() != null) {
            trait.addProperty("set", change.set());
        }
        if (dealt) {
            trait.addProperty("dealt", true);
        }
        add(trait);
    }

    private void damageOverTime(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("onset_delay") || json.has("protection_enchantment")) {
            context.report.approximated("the damage starts at once, whatever the armor's enchantments");
        }
        JsonObject trait = trait("creraces:on_tick", holder);
        trait.addProperty("interval", Json.number(json, 20, "interval"));
        trait.add("actions", Json.array(Json.obj("type", "creraces:damage", "amount", Json.number(json, 1, "damage"),
                "damage_type", actions.damageType(json), "source", "none", "entity", SELF)));
        add(trait);
    }

    // ---- Over time ----

    /**
     * Runs entity_action every interval, rising_action when the condition starts to hold and
     * falling_action when it stops.
     */
    private void actionOverTime(JsonObject json, @Nullable JsonObject holder) {
        JsonArray repeated = actions.entity(json.get("entity_action"), SELF);
        if (!repeated.isEmpty()) {
            JsonObject trait = trait("creraces:on_tick", holder);
            trait.addProperty("interval", Json.number(json, 20, "interval"));
            trait.add("actions", repeated);
            add(trait);
        }
        edge(Context.state(context.power) + "/active", holder, actions.entity(json.get("rising_action"), SELF),
                actions.entity(json.get("falling_action"), SELF), false);
    }

    /**
     * Runs {@code rising} when the condition starts to hold and {@code falling} when it stops.
     * {@code latch} is the state that keeps track of it, saved if {@code persistent}.
     */
    private void edge(String latch, @Nullable JsonObject condition, JsonArray rising, JsonArray falling,
            boolean persistent) {
        if (rising.isEmpty() && falling.isEmpty()) {
            return;
        }
        JsonElement held = Json.element("state:" + latch);
        JsonArray start = Json.array(setState(latch, 1, persistent));
        start.addAll(rising);
        JsonObject edge = trait("creraces:on_tick", condition);
        edge.addProperty("interval", 1);
        edge.add("actions", Json.array(Json.obj("type", "creraces:conditional",
                "condition", ConditionTranslator.compare(held, "==", 0), "if_true", start)));
        // on_fail also runs if the condition never held
        edge.add("on_fail", Json.array(Json.obj("type", "creraces:conditional",
                "condition", ConditionTranslator.compare(held, "==", 1),
                "if_true", join(Json.array(setState(latch, 0, persistent)), falling))));
        add(edge);
    }

    private static JsonObject setState(String state, double value, boolean persistent) {
        JsonObject set = Json.obj("type", "creraces:modify_value", "state", state, "value", value);
        if (persistent) {
            set.addProperty("persistent", true);
        }
        return set;
    }

    /** The set is named after the power. Its actions run from the player to the entity. */
    private void entitySet(JsonObject json, @Nullable JsonObject holder) {
        if (holder != null) {
            context.report.approximated("the set's entries run out even while its condition fails");
        }
        JsonObject trait = trait("creraces:entity_set", null);
        trait.addProperty("set", context.power.toString());
        trait.add("on_add", actions.bientity(json.get("action_on_add"), SELF, TARGET));
        trait.add("on_remove", actions.bientity(json.get("action_on_remove"), SELF, TARGET));
        add(trait);
    }

    private void pose(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("arm_pose")) {
            context.report.skipped("the arm pose");
        }
        String pose = Json.string(json, "entity_pose", Json.string(json, "pose", ""));
        if (pose.isEmpty()) {
            return;
        }
        if (json.has("priority")) {
            context.report.approximated("when two poses apply, the later one wins whatever its priority");
        }
        passives(Json.obj("creraces:pose", pose.toLowerCase(Locale.ROOT)), holder);
    }

    /** Applies to every axis if none are listed. */
    private void modifyVelocity(JsonObject json, @Nullable JsonObject holder) {
        double factor = Modifiers.factor(Modifiers.read(json));
        List<String> axes = Json.strings(json.get("axes"));
        if (axes.isEmpty()) {
            axes = List.of("x", "y", "z");
        }
        JsonObject multiplier = new JsonObject();
        for (String axis : axes) {
            multiplier.addProperty(axis.toLowerCase(Locale.ROOT), factor);
        }
        passives(Json.obj("creraces:movement_multiplier", multiplier), holder);
    }

    /** The item's thrower is the actor, the player the target. */
    private void itemPickup(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("item_action")) {
            context.report.skipped("an action on the picked-up item");
        }
        event("creraces:on_item_pickup", all(holder, conditions.eventItem(json.get("item_condition")),
                        conditions.bientity(json.get("bientity_condition"), TARGET, SELF)),
                actions.bientity(json.get("bientity_action"), TARGET, SELF), json, false);
    }

    private void particle(JsonObject json, @Nullable JsonObject holder) {
        // Origins spreads them around the feet, relative to the player's size
        double[] offset = Json.vector(json, "offset", "offset_x", "offset_y", "offset_z", new double[3]);
        double[] spread = Json.vector(json, "spread", "", "", "", new double[] { 0.5, 0.5, 0.5 });
        JsonObject trait = trait("creraces:ambient_particles", holder);
        trait.add("particle", context.particle(json.get("particle")));
        trait.addProperty("offset_x", offset[0]);
        trait.addProperty("offset_z", offset[2]);
        trait.addProperty("visible_while_invisible", Json.bool(json, "visible_while_invisible", false));
        if (json.has("bientity_condition")) {
            // Origins has the viewer as the actor and the player as the target
            trait.add("viewer_condition", conditions.bientity(json.get("bientity_condition"), TARGET, SELF));
        }
        trait.addProperty("interval", (int) Json.number(json, 1, "frequency"));
        trait.addProperty("count", (int) Json.number(json, 1, "count"));
        trait.addProperty("speed", Json.number(json, 0, "speed"));
        trait.addProperty("height", offset[1] / PLAYER_HEIGHT);
        trait.addProperty("spread_x", spread[0] * PLAYER_WIDTH);
        trait.addProperty("spread_y", spread[1] * PLAYER_EYE_HEIGHT);
        trait.addProperty("spread_z", spread[2] * PLAYER_WIDTH);
        trait.addProperty("visible_in_first_person", Json.bool(json, "visible_in_first_person", false));
        add(trait);
    }

    /**
     * Gains a stack every tick_rate while the condition holds and loses one while it doesn't. The
     * effects last duration_per_stack ticks for each.
     */
    private void stackingStatusEffect(JsonObject json, @Nullable JsonObject holder) {
        String state = Context.state(context.power);
        JsonElement stacks = Json.element("state:" + state);
        double min = Json.number(json, 0, "min_stacks");
        double max = Json.number(json, 1, "max_stacks");
        JsonObject duration = Json.obj("scales_with", "state:" + state, "factor",
                Json.number(json, 0, "duration_per_stack"));

        JsonArray effects = new JsonArray();
        List<JsonObject> written = Json.objects(json.get("effect"));
        written.addAll(Json.objects(json.get("effects")));
        for (JsonObject effect : written) {
            JsonObject apply = ActionTranslator.effect(effect, SELF);
            apply.add("duration", duration.deepCopy());
            effects.add(apply);
        }

        JsonArray step = Json.array(Json.obj("type", "creraces:conditional",
                "condition", holder != null ? holder : ConditionTranslator.always(),
                "if_true", Json.array(addState(state, 1)), "if_false", Json.array(addState(state, -1))));
        step.add(Json.obj("type", "creraces:conditional", "condition", ConditionTranslator.compare(stacks, ">", max),
                "if_true", Json.array(setState(state, max, false))));
        step.add(Json.obj("type", "creraces:conditional", "condition", ConditionTranslator.compare(stacks, "<", min),
                "if_true", Json.array(setState(state, min, false))));
        step.add(Json.obj("type", "creraces:conditional", "condition", ConditionTranslator.compare(stacks, ">", 0),
                "if_true", effects));

        JsonObject trait = trait("creraces:on_tick", null);
        trait.addProperty("interval", Json.number(json, 10, "tick_rate"));
        trait.add("actions", step);
        add(trait);
    }

    private static JsonObject addState(String state, double value) {
        return Json.obj("type", "creraces:modify_value", "state", state, "operation", "add", "value", value);
    }

    // ---- Abilities, resources and callbacks ----

    /** A power's key, and whether it can be held down. */
    private record Key(String name, boolean continuous) {
    }

    private static Key key(JsonObject json) {
        JsonElement key = json.get("key");
        String name = "key.origins.primary_active";
        boolean continuous = false;
        if (key != null && key.isJsonPrimitive()) {
            name = key.getAsString();
        } else if (key != null && key.isJsonObject()) {
            name = Json.string(key.getAsJsonObject(), "key", name);
            continuous = Json.bool(key.getAsJsonObject(), "continuous", false);
        }
        // The names before Origins 1.0
        if (name.equals("primary") || name.equals("secondary")) {
            name = "key.origins." + name + "_active";
        }
        return new Key(name, continuous);
    }

    /**
     * A power on a key. Origins' own keys become abilities, others such as attack or use become
     * creraces:on_key traits with the same cooldown. Item powers have no slots, so all of their
     * keys become on_key traits.
     */
    private void ability(JsonObject json, @Nullable JsonObject holder, Texts texts, JsonArray use,
            boolean persistent) {
        if (use.isEmpty()) {
            return;
        }
        Key key = key(json);
        int cooldown = (int) Json.number(json, 0, "cooldown");
        int slot = RaceDraft.KEY_ORDER.indexOf(key.name());
        if (slot >= 0 && !context.forItem) {
            if (key.continuous()) {
                context.report.approximated("holding the key uses the power once");
            }
            context.draft.ability(key.name(), new RaceDraft.AbilityPart(context.power, texts.name(),
                    texts.description(), cooldown, use, holder, persistent));
            return;
        }
        String cooldownId = context.power.toString();
        JsonObject condition = holder;
        JsonArray run = use.deepCopy();
        if (cooldown > 0) {
            condition = all(holder, ConditionTranslator.compare(Json.element("cooldown:" + cooldownId), "<=", 0));
            run.add(Json.obj("type", "creraces:modify_value", "cooldown", cooldownId, "value", cooldown));
        }
        JsonObject trait = trait("creraces:on_key", condition);
        trait.addProperty("key", slot >= 0 ? "key.creraces.ability_a" + (slot + 1) : key.name());
        if (key.continuous()) {
            trait.addProperty("continuous", true);
        }
        trait.add("actions", run);
        add(trait);
    }

    /** An inventory opened with the power's key. The condition only applies to opening it. */
    private void inventory(JsonObject json, @Nullable JsonObject holder, Texts texts) {
        String container = Json.string(json, "container_type", "dropper").toLowerCase(Locale.ROOT);
        int[] size = switch (container.substring(container.indexOf(':') + 1)) {
            case "dropper", "dispenser", "generic_3x3" -> new int[] { 3, 3 };
            case "hopper" -> new int[] { 5, 1 };
            case "generic_9x1" -> new int[] { 9, 1 };
            case "generic_9x2" -> new int[] { 9, 2 };
            case "chest", "generic_9x3" -> new int[] { 9, 3 };
            case "generic_9x4" -> new int[] { 9, 4 };
            case "generic_9x5" -> new int[] { 9, 5 };
            case "double_chest", "generic_9x6" -> new int[] { 9, 6 };
            default -> throw Unsupported.unknown("unknown container type \"" + container + "\"");
        };
        JsonObject trait = trait("creraces:inventory", null);
        trait.addProperty("inventory", context.power.toString());
        trait.add("title", Context.text(json.get("title"), "container.inventory", "Inventory"));
        trait.addProperty("columns", size[0]);
        trait.addProperty("rows", size[1]);
        if (Json.bool(json, "drop_on_death", false)) {
            trait.addProperty("drop_on_death", true);
            if (json.has("drop_on_death_filter")) {
                try {
                    ItemMatch filter = ItemMatch.of(json.get("drop_on_death_filter"), context);
                    trait.add("drop_filter", Json.array(filter.items()));
                } catch (Unsupported e) {
                    context.report.approximated("every item drops, as the drop filter can't be read");
                }
            }
        }
        if (!Json.bool(json, "recoverable", true)) {
            context.report.approximated("the items are given back, not lost, when the race loses the inventory");
        }
        add(trait);
        ability(json, holder, texts, Json.array(Json.obj("type", "creraces:open_inventory",
                "inventory", context.power.toString())), false);
    }

    /**
     * An ability that switches the power's state, which power_active checks. On by default, except
     * for night vision.
     */
    private void toggle(JsonObject json, @Nullable JsonObject holder, Texts texts, boolean nightVision) {
        String state = Context.state(context.power);
        ability(json, holder, texts, Json.array(Json.obj("type", "creraces:toggle_state", "state", state)), true);
        if (Json.bool(json, "active_by_default", !nightVision)) {
            JsonObject trait = trait("creraces:on_select", null);
            trait.add("actions", Json.array(Json.obj("type", "creraces:modify_value", "state", state, "value", 1,
                    "persistent", true)));
            add(trait);
        }
        if (!Json.bool(json, "retain_state", true) && holder != null) {
            // Origins switches it off once the condition stops holding
            JsonObject off = trait("creraces:on_tick", ConditionTranslator.and(List.of(ConditionTranslator.not(holder),
                    ConditionTranslator.compare(Json.element("state:" + state), "==", 1))));
            off.addProperty("interval", 1);
            off.add("actions", Json.array(setState(state, 0, true)));
            add(off);
        }
        if (nightVision) {
            keepEffect("minecraft:night_vision", all(holder,
                    ConditionTranslator.compare(Json.element("state:" + state), "==", 1)));
        }
    }

    private void resource(JsonObject json, Texts texts) {
        String state = Context.state(context.power);
        double min = Json.number(json, 0, "min");
        double max = Json.number(json, 1, "max");
        double start = Json.number(json, min, "start_value");
        if (start != 0) {
            JsonObject trait = trait("creraces:on_select", null);
            trait.add("actions", Json.array(Json.obj("type", "creraces:modify_value", "state", state,
                    "value", start, "persistent", true)));
            add(trait);
        }
        if (min != 0) {
            context.report.approximated("the HUD bar counts from 0, not from the minimum");
        }
        // Origins only runs these when the value reaches its min or max, so the latch starts set if it's already there
        JsonElement value = Json.element("state:" + state);
        JsonArray atMin = actions.entity(json.get("min_action"), SELF);
        JsonArray atMax = actions.entity(json.get("max_action"), SELF);
        JsonArray presets = new JsonArray();
        if (!atMin.isEmpty() && start <= min) {
            presets.add(setState(state + "/at_min", 1, true));
        }
        if (!atMax.isEmpty() && start >= max) {
            presets.add(setState(state + "/at_max", 1, true));
        }
        event("creraces:on_select", null, presets, new JsonObject(), false);
        edge(state + "/at_min", ConditionTranslator.compare(value, "<=", min), atMin, new JsonArray(), true);
        edge(state + "/at_max", ConditionTranslator.compare(value, ">=", max), atMax, new JsonArray(), true);
        hudBar(json, "state:" + state, max, texts);
    }

    /** Skipped if the power hides its bar. */
    private void hudBar(JsonObject json, String source, double max, Texts texts) {
        JsonObject hud = Json.object(json, "hud_render");
        if ((hud != null && !Json.bool(hud, "should_render", true)) || max <= 0) {
            return;
        }
        JsonObject name = texts.name().isJsonObject() ? texts.name().getAsJsonObject() : null;
        String label = name == null ? texts.name().getAsString()
                : name.has("translate") ? Json.string(name, "translate", "") : Json.string(name, "text", "");
        context.draft.listEntry("creraces:overlay_bars", Json.obj("source", source, "max", max, "name", label));
    }

    /** Gaining a power and picking the race are the same event here, and so are losing a power and leaving the race. */
    private void callback(JsonObject json, @Nullable JsonObject holder) {
        if (context.forItem) {
            itemCallback(json, holder);
            return;
        }
        JsonArray chosen = new JsonArray();
        JsonArray respawned;
        context.inSelectionCallback = true;
        try {
            for (String key : List.of("entity_action_chosen", "entity_action_added", "entity_action_gained")) {
                chosen.addAll(actions.entity(json.get(key), SELF));
            }
            respawned = actions.entity(json.get("entity_action_respawned"), SELF);
        } finally {
            context.inSelectionCallback = false;
        }
        JsonArray lost = actions.entity(json.get("entity_action_removed"), SELF);
        lost.addAll(actions.entity(json.get("entity_action_lost"), SELF));
        event("creraces:on_select", holder, chosen, json, false);
        event("creraces:on_respawn", holder, respawned, json, false);
        event("creraces:on_deselect", holder, lost, json, false);
    }

    /** Runs when the item starts or stops giving the power, and on respawn. "chosen" doesn't exist for items. */
    private void itemCallback(JsonObject json, @Nullable JsonObject holder) {
        JsonArray gained = actions.entity(json.get("entity_action_added"), SELF);
        gained.addAll(actions.entity(json.get("entity_action_gained"), SELF));
        JsonArray lost = actions.entity(json.get("entity_action_removed"), SELF);
        lost.addAll(actions.entity(json.get("entity_action_lost"), SELF));
        event("creraces:on_power_gained", holder, gained, json, false);
        event("creraces:on_power_lost", holder, lost, json, false);
        event("creraces:on_respawn", holder, actions.entity(json.get("entity_action_respawned"), SELF), json, false);
    }

    /** Given when the race is picked, or when an item starts to give the power. */
    private void startingEquipment(JsonObject json) {
        List<JsonObject> stacks = Json.objects(json.get("stack"));
        stacks.addAll(Json.objects(json.get("stacks")));
        JsonArray give = new JsonArray();
        for (JsonObject stack : stacks) {
            JsonObject item = actions.giveItem(stack, SELF);
            if (stack.has("slot")) {
                item.add("slot", Json.array(startingSlots(stack.get("slot"))));
            }
            give.add(item);
        }
        event(context.forItem ? "creraces:on_power_gained" : "creraces:on_select", null, give, json, false);
        if (Json.bool(json, "recurrent", false)) {
            event("creraces:on_respawn", null, give.deepCopy(), json, false);
        }
    }

    /** An inventory index in 1.20, a slot name from /item in 1.21. */
    private List<String> startingSlots(JsonElement slot) {
        if (VersionBits.STARTING_SLOT_IS_INVENTORY_INDEX) {
            int index = slot.getAsInt();
            return index >= 0 && index <= LAST_INVENTORY_INDEX ? List.of(String.valueOf(index)) : List.of();
        }
        context.report.approximated("an item whose slot is taken goes in the inventory instead of replacing it");
        return actions.singleSlots(Json.strings(slot));
    }

    // ---- Interaction ----

    private void preventItemUse(JsonObject json, @Nullable JsonObject holder) {
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        if (match.isAboutFood()) {
            ItemMatch.FoodRule rule = match.foodRule();
            passives(Json.obj(rule.allowList() ? "creraces:allowed_food_types" : "creraces:blocked_food_types",
                    Json.array(rule.foods())), holder);
            return;
        }
        if (match.matchesAnything()) {
            throw Unsupported.feature("keeping the player from using any item");
        }
        if (holder != null) {
            context.report.approximated("the item can't be used even while the condition doesn't hold");
        }
        for (String item : match.items()) {
            JsonObject trait = trait("creraces:item_interaction", holder);
            trait.addProperty("item", item);
            trait.add("actions", doNothing());
            add(trait);
        }
    }

    private void preventSleep(JsonObject json, @Nullable JsonObject holder) {
        JsonArray refuse = new JsonArray();
        String message = Json.string(json, "message", "");
        if (!message.isEmpty()) {
            refuse.add(Json.obj("type", "creraces:message", "text", message, "actionbar", true));
        } else {
            refuse = doNothing();
        }
        if (Json.bool(json, "set_spawn_point", false)) {
            context.report.approximated("the bed doesn't set the spawn point");
        }
        List<String> beds = json.has("block_condition")
                ? conditions.blockMatchers(json.get("block_condition"))
                : List.of("#minecraft:beds");
        for (String bed : beds) {
            add(blockInteraction(bed, holder, refuse.deepCopy()));
        }
    }

    /** Makes an item edible that normally isn't. */
    private void edibleItem(JsonObject json, @Nullable JsonObject holder) {
        JsonObject food = Json.object(json, "food_component");
        if (food == null) {
            throw Unsupported.unknown("an edible item without a food component");
        }
        double nutrition = Json.number(food, 0, "nutrition", "hunger");
        // Before 1.20.5 "saturation" was a modifier, worth food points * modifier * 2
        boolean modifier = food.has("hunger") || food.has("saturation_modifier");
        double saturation = modifier
                ? nutrition * Json.number(food, 0, "saturation_modifier", "saturation") * 2
                : Json.number(food, 0, "saturation");
        String animation = Json.string(json, "consume_animation", Json.string(json, "use_action", "eat"))
                .equalsIgnoreCase("drink") ? "drink" : "eat";
        JsonArray eat = Json.array(
                Json.obj("type", "creraces:modify_value", "resource", "food", "operation", "add", "value", nutrition),
                Json.obj("type", "creraces:modify_value", "resource", "saturation", "operation", "add",
                        "value", saturation));
        eat.addAll(actions.entity(json.get("entity_action"), SELF));
        if (json.has("result_stack") || json.has("return_stack") || json.has("item_action")
                || json.has("result_item_action")) {
            context.report.skipped("what eating leaves behind or does to the item");
        }
        if (json.has("consuming_time_modifier") || json.has("consuming_time_modifiers")) {
            context.report.approximated("eating takes the food's own time");
        }
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        for (String item : match.items()) {
            JsonObject trait = trait("creraces:item_interaction", holder);
            trait.addProperty("item", item);
            trait.addProperty("use_time", (int) Math.round(Json.number(food, 1.6, "eat_seconds") * 20));
            trait.addProperty("consume", true);
            trait.addProperty("animation", animation);
            trait.add("actions", eat.deepCopy());
            add(trait);
        }
    }

    /** Checks the item the block is placed from. */
    private void blockPlace(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("place_to_condition") || json.has("place_on_condition") || json.has("place_on_action")) {
            context.report.approximated("only the placed block is checked and acted on");
        }
        JsonArray place = join(actions.entity(json.get("entity_action"), SELF),
                actions.block(json.get("place_to_action"), blockPosition()));
        if (place.isEmpty()) {
            return;
        }
        for (JsonObject trait : blockPlaceTraits(json, holder)) {
            trait.add("actions", place.deepCopy());
            add(withCooldown(trait, json));
        }
    }

    /** Keeps the block in hand and runs the actions instead. */
    private void preventBlockPlace(JsonObject json, @Nullable JsonObject holder) {
        JsonObject spot = blockPosition();
        JsonObject condition = all(holder,
                json.has("place_to_condition") ? conditions.blockAt(json.get("place_to_condition"), spot) : null);
        if (json.has("place_on_condition") || json.has("place_on_action") || json.has("hands")
                || json.has("directions")) {
            context.report.approximated("only the spot the block would go in is checked, whatever the hand or side");
        }
        if (json.has("held_item_action") || json.has("result_stack") || json.has("result_item_action")) {
            context.report.skipped("changes to the held item");
        }
        JsonArray refused = join(actions.entity(json.get("entity_action"), SELF),
                actions.block(json.get("place_to_action"), spot));
        for (JsonObject trait : blockPlaceTraits(json, condition)) {
            trait.addProperty("cancel", true);
            trait.add("actions", refused.deepCopy());
            add(trait);
        }
    }

    /** One trait for each block in the item condition, or one for any block. */
    private List<JsonObject> blockPlaceTraits(JsonObject json, @Nullable JsonObject condition) {
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        if (match.matchesAnything()) {
            return List.of(trait("creraces:block_place", condition));
        }
        List<JsonObject> traits = new ArrayList<>();
        for (String block : match.items()) {
            JsonObject trait = trait("creraces:block_place", condition);
            trait.addProperty("block", block);
            traits.add(trait);
        }
        return traits;
    }

    // ---- Body ----

    /** Origins tints the player model, we tint Twilight Lib's translucent body and chest. */
    private void modelColor(JsonObject json, @Nullable JsonObject holder) {
        int red = channel(Json.number(json, 1, "red"));
        int green = channel(Json.number(json, 1, "green"));
        int blue = channel(Json.number(json, 1, "blue"));
        if (Json.number(json, 1, "alpha") >= 1) {
            context.report.approximated("the body is see-through, though the origin only tints it");
        }
        JsonObject trait = trait("creraces:addon", holder);
        trait.addProperty("addon", "opaque_body");
        trait.addProperty("tint", String.format("#%02X%02X%02X", red, green, blue));
        add(trait);
        JsonObject chest = trait("creraces:tint", holder);
        chest.addProperty("addon", "chest");
        chest.addProperty("tint", "addon:opaque_body");
        add(chest);
    }

    private static int channel(double value) {
        return (int) Math.round(Math.max(0, Math.min(1, value)) * 255);
    }

    private void entityGroup(JsonObject json, @Nullable JsonObject holder) {
        String group = Json.string(json, "group", "default");
        String flag = switch (group) {
            case "undead" -> "creraces:is_undead";
            case "aquatic" -> "creraces:is_aquatic";
            case "arthropod" -> "creraces:is_arthropod";
            case "default" -> null;
            default -> throw Unsupported.feature("the \"" + group + "\" entity group");
        };
        if (flag != null) {
            raceFlag(flag, holder);
        }
    }

    /** 1.21's version of entity groups, as an entity type tag. */
    private void typeTag(JsonObject json, @Nullable JsonObject holder) {
        String tag = Json.id(Json.string(json, "tag", ""));
        String flag = switch (tag) {
            case "minecraft:undead" -> "creraces:is_undead";
            case "minecraft:aquatic" -> "creraces:is_aquatic";
            case "minecraft:arthropod" -> "creraces:is_arthropod";
            default -> throw Unsupported.feature("counting as the entity type tag \"" + tag + "\"");
        };
        raceFlag(flag, holder);
    }

    private void raceFlag(String flag, @Nullable JsonObject holder) {
        if (holder != null) {
            context.report.approximated("the race always belongs to the group");
        }
        context.draft.json.addProperty(flag, true);
    }

    /**
     * Origins copies the movement speed's modifiers to the air speed. We scale the air speed by the
     * movement speed over its normal 0.1, which gives the same result.
     */
    private void attributeTransfer(JsonObject json, @Nullable JsonObject holder) {
        String written = Json.id(Json.string(json, "attribute", ""));
        String attribute = ConditionTranslator.attribute(written);
        String to = Json.string(json, "class", "");
        if (!to.endsWith("modify_air_speed") || !"minecraft:movement_speed".equals(attribute)) {
            throw Unsupported.feature("handing \"" + written + "\" on to \"" + to + "\"");
        }
        passives(Json.obj("creraces:air_speed_multiplier", Json.obj("scales_with", attribute,
                "factor", 10 * Json.number(json, 1, "multiplier"))), holder);
    }

    private void preventGameEvent(JsonObject json, @Nullable JsonObject holder) {
        List<String> events = new ArrayList<>();
        Json.strings(json.get("event")).forEach(event -> events.add(Json.id(event)));
        Json.strings(json.get("events")).forEach(event -> events.add(Json.id(event)));
        Json.strings(Json.first(json, "event_tag", "tag")).forEach(tag -> events.add("#" + Json.id(tag)));
        if (json.has("entity_action")) {
            context.report.skipped("an action when the event is stopped");
        }
        passives(Json.obj("creraces:blocked_game_events", Json.array(events)), holder);
    }

    /** Checks the mined block. Null without a block condition. */
    @Nullable
    private JsonObject minedBlock(JsonObject json) {
        return json.has("block_condition") ? conditions.blockAt(json.get("block_condition"), blockPosition()) : null;
    }

    /** The block that was broken, mined or slept in. */
    private static JsonObject blockPosition() {
        return Json.obj("from", "block");
    }

    /**
     * Changes how the player sees other entities. The player is never one of them, so the usual
     * "not the player" condition is skipped.
     */
    private void seeEntities(String type, JsonObject json, @Nullable JsonObject holder) {
        JsonObject bientity = Json.object(json, "bientity_condition");
        boolean notSelf = bientity != null && Json.type(bientity).equals("equal")
                && Json.bool(bientity, "inverted", false);
        JsonObject condition = all(holder, conditions.entity(json.get("entity_condition"), TARGET),
                notSelf ? null : conditions.bientity(bientity, SELF, TARGET));
        if (condition == null) {
            // Applies to every entity without a condition
            condition = ConditionTranslator.always();
        }
        if (json.has("red") || json.has("green") || json.has("blue")) {
            context.report.approximated("the glow has the creature's own colour");
        }
        add(trait(type, condition));
    }

    private void overlay(JsonObject json, @Nullable JsonObject holder) {
        JsonObject trait = trait("creraces:screen_overlay", holder);
        trait.addProperty("color", String.format("#%02X%02X%02X", channel(Json.number(json, 1, "red")),
                channel(Json.number(json, 1, "green")), channel(Json.number(json, 1, "blue"))));
        double strength = Json.number(json, 1, "strength");
        if (Json.string(json, "draw_mode", "texture").equals("nausea")) {
            // Origins adds this colour to the view, a normal overlay would hide it
            context.report.approximated("the overlay is a plain wash of colour");
            strength *= 0.35;
        }
        trait.addProperty("strength", strength);
        String sprite = Json.string(json, "sprite", Json.string(json, "texture", ""));
        if (sprite.contains("textures/") || sprite.endsWith(".png")) {
            trait.addProperty("texture", Json.id(sprite));
        }
        add(trait);
    }

    private void statusEffectChange(JsonObject json, @Nullable JsonObject holder) {
        List<String> effects = new ArrayList<>();
        Json.strings(json.get("status_effect")).forEach(effect -> effects.add(Json.id(effect)));
        Json.strings(json.get("status_effects")).forEach(effect -> effects.add(Json.id(effect)));
        JsonObject trait = trait("creraces:effect_modifier", holder);
        if (!effects.isEmpty()) {
            trait.add("effects", Json.array(effects));
        }
        if (Json.type(json).equals("modify_status_effect_duration")) {
            trait.addProperty("duration", Modifiers.factor(Modifiers.read(json)));
        } else {
            double levels = 0;
            for (Modifiers.Change change : Modifiers.changes(Json.first(json, "modifier", "modifiers"))) {
                if (!change.operation().equals("add")) {
                    throw Unsupported.feature("multiplying an effect's level");
                }
                levels += change.value();
            }
            trait.addProperty("amplifier", levels);
        }
        add(trait);
    }

    private void modifyFood(JsonObject json, @Nullable JsonObject holder) {
        List<Modifiers.Modifier> food = Modifiers.read(json.get("food_modifier"));
        food.addAll(Modifiers.read(json.get("food_modifiers")));
        List<Modifiers.Modifier> saturation = Modifiers.read(json.get("saturation_modifier"));
        saturation.addAll(Modifiers.read(json.get("saturation_modifiers")));
        if (json.has("eat_ticks_modifier") || json.has("eat_ticks_modifiers") || json.has("replace_stack")
                || json.has("item_action") || Json.bool(json, "prevent_effects", false)) {
            context.report.skipped("changing how long eating takes, what it leaves or the food's effects");
        }
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        // Its action runs after eating
        JsonObject eatenFood = match.isAnyFood() ? Json.obj("type", "creraces:event_item", "food", true)
                : conditions.eventItem(json.get("item_condition"));
        event("creraces:on_item_use", all(holder, eatenFood),
                actions.entity(json.get("entity_action"), SELF), json, false);
        if (Json.bool(json, "can_always_eat", Json.bool(json, "always_edible", false))) {
            if (!match.isAnyFood()) {
                context.report.approximated("every food can be eaten when full, not only these");
            }
            passives(Json.obj("creraces:can_eat_when_full", true), holder);
        }
        List<Modifiers.Modifier> used = food.isEmpty() ? saturation : food;
        if (used.isEmpty()) {
            return;
        }
        if (!food.isEmpty() && !saturation.isEmpty()) {
            context.report.approximated("saturation changes along with the food points");
        }
        JsonObject eaten = match.isAnyFood() ? null : conditions.eventItem(json.get("item_condition"));
        double added = used.stream().filter(modifier -> modifier.kind() == Modifiers.Kind.ADD)
                .mapToDouble(Modifiers.Modifier::value).sum();
        double factor = Modifiers.factor(used.stream().filter(modifier -> modifier.kind() != Modifiers.Kind.ADD)
                .toList());
        JsonObject trait = trait("creraces:food_multiplier", all(holder, eaten));
        trait.addProperty("add", added);
        trait.addProperty("multiplier", factor);
        add(trait);
    }

    private void restrictArmor(JsonObject json, @Nullable JsonObject holder) {
        LinkedHashSet<String> banned = new LinkedHashSet<>();
        JsonObject maxArmor = new JsonObject();
        for (String slot : List.of("head", "chest", "legs", "feet")) {
            if (!json.has(slot)) {
                continue;
            }
            ItemMatch.ArmorRule rule = ItemMatch.of(json.get(slot), context).armorRule();
            banned.addAll(rule.banned());
            if (rule.maxArmor() >= 0) {
                maxArmor.addProperty(slot, rule.maxArmor());
            }
        }
        JsonObject rules = new JsonObject();
        if (!banned.isEmpty()) {
            rules.add("creraces:blocked_armor", Json.array(banned));
        }
        if (maxArmor.size() > 0) {
            rules.add("creraces:max_armor", maxArmor);
        }
        if (rules.size() > 0) {
            passives(rules, holder);
        }
    }

    /** Phasing goes through every block without a block condition, or through none with "blacklist". */
    private void phasing(JsonObject json, @Nullable JsonObject holder) {
        boolean blacklist = Json.bool(json, "blacklist", false);
        List<String> blocks = List.of();
        if (json.has("block_condition")) {
            blocks = conditions.blockMatchers(json.get("block_condition"));
        } else {
            blacklist = !blacklist;
        }
        JsonObject phasing = Json.obj("blocks", Json.array(blocks), "blacklist", blacklist);
        JsonObject down = conditions.entity(json.get("phase_down_condition"), SELF);
        if (down != null) {
            phasing.add("phase_down", down);
        }
        // "blindness" is fog at that distance, "none" changes nothing and "remove_blocks" isn't supported
        String render = Json.string(json, "render_type", "blindness");
        if (render.equalsIgnoreCase("blindness")) {
            phasing.addProperty("view_distance", Json.number(json, 10, "view_distance"));
        } else if (!render.equalsIgnoreCase("none")) {
            context.report.approximated("blocks around the eyes aren't hidden while inside them");
        }
        passives(Json.obj("creraces:phasing", phasing), holder);
    }

    // ---- Movement ----

    /** The gravity while falling, from "velocity" or modifiers, and whether there is fall damage. */
    private void modifyFalling(JsonObject json, @Nullable JsonObject holder) {
        JsonObject falling = new JsonObject();
        if (holder != null) {
            falling.add("condition", holder);
        }
        List<Modifiers.Modifier> modifiers = Modifiers.read(json);
        if (json.has("velocity")) {
            falling.addProperty("gravity", Json.number(json, NORMAL_GRAVITY, "velocity"));
        } else if (!modifiers.isEmpty()) {
            context.report.approximated("the modifiers change normal gravity, not gravity something else has changed");
            falling.addProperty("gravity", NORMAL_GRAVITY * Modifiers.factor(modifiers));
        }
        if (!Json.bool(json, "take_fall_damage", true)) {
            falling.addProperty("fall_damage", false);
        }
        passives(Json.obj("creraces:falling", falling), null);
    }

    private void modifyJump(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("entity_action")) {
            context.report.skipped("an action on jumping");
        }
        attributeModifiers(VersionBits.JUMP_ATTRIBUTE, Modifiers.read(json), holder);
    }

    private void modifyBreakSpeed(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("block_condition")) {
            context.report.approximated("every block mines at the changed speed");
        }
        double factor = Modifiers.factor(Modifiers.read(json));
        add(attributeTrait(VersionBits.BREAK_SPEED_ATTRIBUTE, factor - 1, "add_multiplied_total", holder));
    }

    /**
     * Sends the player to a safe spot near the dimension's centre when picking the race. Respawning
     * is left to vanilla, since we can't tell if there is a bed.
     */
    private void modifyPlayerSpawn(JsonObject json) {
        String dimension = Json.id(Json.string(json, "dimension", "minecraft:overworld"));
        context.report.approximated("the player is sent there when the race is picked, not when respawning");
        JsonObject trait = trait("creraces:on_select", null);
        trait.add("actions", Json.array(Json.obj("type", "creraces:teleport", "dimension", dimension,
                "position", Json.obj("from", "origin", "x", 0.5, "y", 70, "z", 0.5), "safety", "up")));
        add(trait);
    }

    /** Climbing like on a ladder, with holding on by sneaking if allowed. */
    private void climbing(JsonObject json, @Nullable JsonObject holder) {
        JsonObject climbing = new JsonObject();
        if (holder != null) {
            climbing.add("condition", holder);
        }
        if (!Json.bool(json, "allow_holding", true)) {
            climbing.addProperty("hold", false);
        }
        JsonObject hold = conditions.entity(Json.first(json, "holding_condition", "hold_condition"), SELF);
        if (hold != null) {
            climbing.add("hold_condition", hold);
        }
        passives(Json.obj("creraces:climbing", climbing), null);
    }

    /** Walking on fluids, like a strider. */
    private void walkOnFluid(JsonObject json, @Nullable JsonObject holder) {
        String fluid = Json.string(json, "fluid", "");
        passives(Json.obj("creraces:walk_on_fluids", Json.array("#" + Json.id(fluid))), holder);
    }

    private void hiddenLayers(JsonObject json, @Nullable JsonObject holder) {
        List<String> layers = new ArrayList<>();
        List<String> written = Json.strings(json.get("feature"));
        written.addAll(Json.strings(json.get("features")));
        for (String feature : written) {
            String name = feature.substring(feature.indexOf(':') + 1).toLowerCase(Locale.ROOT);
            String layer = RENDER_LAYERS.get(name);
            if (layer == null) {
                context.report.skipped("hiding the \"" + feature + "\" layer");
            } else {
                layers.add(layer);
            }
        }
        if (!layers.isEmpty()) {
            passives(Json.obj("creraces:hidden_render_layers", Json.array(layers)), holder);
        }
    }

    /** Freezes like powder snow. Vanilla thaws 2 ticks each tick, so adding 3 makes it 1. */
    private void freeze(@Nullable JsonObject holder) {
        JsonObject trait = trait("creraces:on_tick", holder);
        trait.addProperty("interval", 1);
        trait.add("actions", Json.array(Json.obj("type", "creraces:modify_value", "resource", "frozen_ticks",
                "operation", "add", "value", 3, "entity", SELF)));
        add(trait);
    }

    /** Clear sight in water or lava, the only camera change we support. */
    private void cameraSubmersion(JsonObject json, @Nullable JsonObject holder) {
        String from = Json.string(json, "from", "");
        String to = Json.string(json, "to", "none");
        if (!to.equals("none")) {
            throw Unsupported.feature("seeing " + (from.isEmpty() ? "everything" : from) + " as " + to);
        }
        context.report.approximated("the fog of the fluid clears instead of the view changing");
        JsonObject passives = new JsonObject();
        if (from.isEmpty() || from.equals("water")) {
            passives.addProperty("creraces:water_vision", true);
        }
        if (from.isEmpty() || from.equals("lava")) {
            passives.addProperty("creraces:lava_vision", true);
        }
        if (passives.size() == 0) {
            throw Unsupported.feature("clearing the view in " + from);
        }
        passives(passives, holder);
    }

    /** Another player using this one. They are the actor in Origins, but the target in our trait. */
    private void beingUsed(JsonObject json, @Nullable JsonObject holder, boolean prevent) {
        if (json.has("held_item_action") || json.has("result_item_action") || json.has("result_stack")) {
            context.report.skipped("changes to the item the other player holds");
        }
        if (json.has("hands")) {
            context.report.approximated("either hand counts");
        }
        JsonObject trait = trait("creraces:on_interacted_with", all(holder,
                conditions.bientity(json.get("bientity_condition"), TARGET, SELF),
                conditions.eventItem(json.get("item_condition"))));
        trait.add("actions", actions.bientity(json.get("bientity_action"), TARGET, SELF));
        String result = Json.string(json, "action_result", "success");
        if (prevent || result.equals("success") || result.startsWith("consume")) {
            trait.addProperty("cancel", true);
        }
        add(withCooldown(trait, json));
    }

    private void gameEventListener(JsonObject json, @Nullable JsonObject holder) {
        List<String> events = new ArrayList<>();
        Json.strings(json.get("event")).forEach(event -> events.add(Json.id(event)));
        Json.strings(json.get("events")).forEach(event -> events.add(Json.id(event)));
        Json.strings(Json.first(json, "event_tag", "tag")).forEach(tag -> events.add("#" + Json.id(tag)));
        JsonObject where = blockPosition();
        JsonArray run = join(actions.bientity(json.get("bientity_action"), SELF, TARGET),
                actions.block(json.get("block_action"), where));
        if (run.isEmpty()) {
            return;
        }
        JsonObject trait = trait("creraces:on_game_event", all(holder,
                json.has("block_condition") ? conditions.blockAt(json.get("block_condition"), where) : null,
                conditions.bientity(json.get("bientity_condition"), SELF, TARGET)));
        if (!events.isEmpty()) {
            trait.add("events", Json.array(events));
        }
        trait.addProperty("radius", Json.number(json, 16, "range"));
        trait.add("actions", run);
        add(withCooldown(trait, json));
    }

    /** A recipe for this race only. */
    private void recipe(JsonObject json, @Nullable JsonObject holder) {
        JsonObject recipe = Json.object(json, "recipe");
        if (recipe == null) {
            throw Unsupported.unknown("a recipe power without a recipe");
        }
        if (holder != null) {
            context.report.approximated("the race can always craft the recipe");
        }
        recipe = recipe.deepCopy();
        if (!recipe.has("id")) {
            recipe.addProperty("id", context.power.toString());
        }
        JsonObject trait = trait("creraces:recipe", null);
        trait.add("recipe", recipe);
        add(trait);
    }

    /** As {"item", "count"}. */
    private static JsonObject stack(JsonObject stack) {
        return Json.obj("item", Json.id(Json.string(stack, "id", Json.string(stack, "item", "minecraft:air"))),
                "count", Math.max(1, (int) Json.number(stack, 1, "count", "amount")));
    }

    private void modifyCrafting(JsonObject json, @Nullable JsonObject holder) {
        if (json.has("item_action") || json.has("block_action") || json.has("item_action_after_crafting")) {
            context.report.skipped("actions on the crafted item or the crafting table");
        }
        JsonObject trait = trait("creraces:crafting", holder);
        if (json.has("recipe")) {
            trait.addProperty("recipe", Json.id(Json.string(json, "recipe", "")));
        }
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        if (!match.matchesAnything()) {
            trait.add("items", Json.array(match.items()));
        }
        JsonObject result = Json.object(json, "result_stack", "result");
        if (result != null) {
            trait.add("result", stack(result));
        }
        trait.add("actions", actions.entity(json.get("entity_action"), SELF));
        if (result == null && trait.getAsJsonArray("actions").isEmpty()) {
            return;
        }
        add(trait);
    }

    /** How many a "consume" action uses. Other item actions aren't supported. */
    private int usedUp(@Nullable JsonElement action) {
        if (action == null || !action.isJsonObject()) {
            return 0;
        }
        JsonObject json = action.getAsJsonObject();
        if (!Json.type(json).equals("consume")) {
            context.report.skipped("the \"" + Json.fullType(json) + "\" action on an item");
            return 0;
        }
        return (int) Json.number(json, 1, "amount");
    }

    private void itemOnItem(JsonObject json, @Nullable JsonObject holder) {
        JsonObject trait = trait("creraces:item_on_item", holder);
        ItemMatch using = ItemMatch.of(json.get("using_item_condition"), context);
        ItemMatch on = ItemMatch.of(json.get("on_item_condition"), context);
        if (!using.matchesAnything()) {
            trait.add("using", Json.array(using.items()));
        }
        if (!on.matchesAnything()) {
            trait.add("on", Json.array(on.items()));
        }
        trait.addProperty("use_up", usedUp(json.get("using_item_action")));
        trait.addProperty("use_up_on", usedUp(json.get("on_item_action")));
        JsonObject result = Json.object(json, "result_stack", "result");
        if (result != null) {
            trait.add("result", stack(result));
        }
        if (json.has("result_from_on_stack") || json.has("result_item_action")) {
            context.report.approximated("the result is a fresh stack");
        }
        trait.add("actions", actions.entity(json.get("entity_action"), SELF));
        // One trait per click. 1.21 has "click_types" and defaults to all, before that "click_type" defaults to right
        Set<String> clicks = new LinkedHashSet<>();
        Json.strings(Json.first(json, "click_types", "click_type"))
                .forEach(click -> clicks.add(click.toLowerCase(Locale.ROOT)));
        if (clicks.isEmpty()) {
            clicks.add("right");
            if (VersionBits.ITEM_ON_ITEM_ANY_CLICK_BY_DEFAULT) {
                clicks.add("left");
            }
        }
        for (String click : clicks) {
            JsonObject each = trait.deepCopy();
            each.addProperty("click", click.equals("left") ? "left" : "right");
            add(each);
        }
    }

    private void grindstone(JsonObject json, @Nullable JsonObject holder) {
        JsonObject result = Json.object(json, "result_stack");
        if (result == null || !Json.string(json, "result_type", "specified").equals("specified")) {
            throw Unsupported.feature("a grindstone result made from the items put in");
        }
        if (json.has("output_condition") || json.has("entity_action") || json.has("block_action")
                || json.has("item_action") || json.has("xp_modifier")) {
            context.report.approximated("only the result changes, without actions or experience");
        }
        JsonObject trait = trait("creraces:grindstone", holder);
        ItemMatch top = ItemMatch.of(json.get("top_condition"), context);
        ItemMatch bottom = ItemMatch.of(json.get("bottom_condition"), context);
        if (!top.matchesAnything()) {
            trait.add("top", Json.array(top.items()));
        }
        if (!bottom.matchesAnything()) {
            trait.add("bottom", Json.array(bottom.items()));
        }
        trait.add("result", stack(result));
        add(trait);
    }

    private void lootTable(JsonObject json, @Nullable JsonObject holder) {
        JsonObject replace = Json.object(json, "replacements", "replace");
        if (replace == null || replace.size() == 0) {
            throw Unsupported.unknown("a loot table power without \"replace\"");
        }
        if (json.has("block_condition") || json.has("item_condition") || json.has("bientity_condition")) {
            context.report.approximated("every matching table is replaced, whatever block, item or creature it is for");
        }
        JsonObject tables = new JsonObject();
        replace.entrySet().forEach(entry ->
                tables.addProperty(entry.getKey(), Json.id(entry.getValue().getAsString())));
        JsonObject trait = trait("creraces:loot_table", holder);
        trait.add("replace", tables);
        add(trait);
    }

    private void enchantmentLevel(JsonObject json, @Nullable JsonObject holder) {
        double levels = 0;
        for (Modifiers.Modifier modifier : Modifiers.read(json)) {
            if (modifier.kind() != Modifiers.Kind.ADD) {
                throw Unsupported.feature("multiplying an enchantment's level");
            }
            levels += modifier.value();
        }
        if (json.has("item_condition")) {
            context.report.approximated("the levels count for the player, whatever they hold");
        }
        JsonObject trait = trait("creraces:enchantment_bonus", holder);
        trait.addProperty("enchantment", Json.id(Json.string(json, "enchantment", "")));
        trait.addProperty("levels", levels);
        add(trait);
    }

    private void tooltip(JsonObject json, @Nullable JsonObject holder) {
        if (holder != null) {
            context.report.approximated("the tooltip always shows");
        }
        JsonArray lines = new JsonArray();
        List<JsonElement> written = new ArrayList<>();
        JsonElement text = json.get("text");
        if (text != null) {
            written.add(text);
        }
        JsonElement texts = json.get("texts");
        if (texts != null && texts.isJsonArray()) {
            texts.getAsJsonArray().forEach(written::add);
        }
        written.forEach(line -> lines.add(Context.text(line, "", "")));
        if (lines.isEmpty()) {
            return;
        }
        JsonObject trait = trait("creraces:item_tooltip", null);
        ItemMatch match = ItemMatch.of(json.get("item_condition"), context);
        if (!match.matchesAnything()) {
            trait.add("items", Json.array(match.items()));
        }
        trait.add("text", lines);
        add(trait);
    }

    /** The block's id in "minecraft:oak_log[axis=y]". */
    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        return Json.id(bracket >= 0 ? state.substring(0, bracket) : state);
    }

    private void blockRender(JsonObject json, @Nullable JsonObject holder) {
        if (holder != null) {
            context.report.approximated("the blocks always look different");
        }
        String block = Json.string(json, "block", "");
        if (block.contains("[")) {
            context.report.approximated("the blocks are drawn in their new block's default state");
        }
        JsonObject trait = trait("creraces:block_render", null);
        trait.add("blocks", Json.array(conditions.blockMatchers(json.get("block_condition"))));
        trait.addProperty("render_as", blockId(block));
        add(trait);
    }

    /** Draws a fluid as another one, or not at all, by replacing its block. */
    private void fluidRender(JsonObject json, @Nullable JsonObject holder) {
        JsonObject fluidCondition = Json.object(json, "fluid_condition");
        String source = switch (fluidCondition != null ? Json.type(fluidCondition) : "") {
            case "in_tag" -> Json.id(Json.string(fluidCondition, "tag", ""));
            case "fluid" -> Json.id(Json.string(fluidCondition, "fluid", ""));
            default -> throw Unsupported.feature("a fluid render change without a fluid id or tag");
        };
        String block = source.endsWith("water") ? "minecraft:water" : source.endsWith("lava") ? "minecraft:lava" : null;
        if (block == null) {
            throw Unsupported.feature("drawing " + source + " differently");
        }
        String fluid = blockId(Json.string(json, "fluid", "minecraft:empty"));
        String renderAs = fluid.endsWith("water") ? "minecraft:water" : fluid.endsWith("lava") ? "minecraft:lava"
                : fluid.equals("minecraft:empty") ? "minecraft:air" : null;
        if (renderAs == null) {
            throw Unsupported.feature("drawing a fluid as " + fluid);
        }
        context.report.approximated("waterlogged blocks keep their look"
                + (holder != null ? ", and the change always applies" : ""));
        JsonObject trait = trait("creraces:block_render", null);
        trait.add("blocks", Json.array(block));
        trait.addProperty("render_as", renderAs);
        add(trait);
    }
}
