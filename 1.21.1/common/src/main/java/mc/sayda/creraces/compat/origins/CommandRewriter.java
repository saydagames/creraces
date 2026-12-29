package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns common commands into native actions: playsound, particle, effect, give and Pehkui's scale.
 * The rest become creraces:command, with Origins' permission level since the text comes from the
 * addon's own file.
 */
final class CommandRewriter {
    /** Particles that need options. */
    private static final Set<String> PARTICLES_WITH_ARGUMENTS = Set.of("dust", "dust_color_transition", "block",
            "block_marker", "falling_dust", "item", "vibration", "sculk_charge", "shriek", "entity_effect",
            "dust_pillar", "trail");

    /** Pehkui's scale types and their creraces:scale fields. */
    private static final Map<String, String> SCALE_TYPES = Map.ofEntries(
            Map.entry("base", "base"), Map.entry("width", "width"), Map.entry("height", "height"),
            Map.entry("hitbox_width", "hitbox_width"), Map.entry("hitbox_height", "hitbox_height"),
            Map.entry("eye_height", "eye_height"), Map.entry("reach", "reach"),
            Map.entry("block_reach", "reach"), Map.entry("entity_reach", "reach"),
            Map.entry("mining_speed", "mining_speed"), Map.entry("motion", "motion"),
            Map.entry("step_height", "step_height"), Map.entry("jump_height", "jump_height"),
            Map.entry("knockback", "knockback"), Map.entry("falling", "fall_speed"));

    private final Context context;

    CommandRewriter(Context context) {
        this.context = context;
    }

    /** {@code entity} is "self" or "target". */
    JsonArray rewrite(String command, String entity) {
        String text = command.startsWith("/") ? command.substring(1) : command;
        OriginsItemPowers.findPowers(text, context.itemPowers);
        List<String> args = tokenize(text);
        ScaleSet scale = scaleSet(args);
        if (scale != null && context.inSelectionCallback && entity.equals(ConditionTranslator.SELF)) {
            // Set on selection, so it's the race's own size
            context.draft.scale(scale.field(), scale.value());
            return new JsonArray();
        }
        JsonObject action = args.isEmpty() ? null : nativeAction(args, entity);
        if (action != null) {
            return Json.array(action);
        }

        // Run "as" the target for its commands
        String run = entity.equals(ConditionTranslator.SELF) ? text : "execute as @t at @t run " + text;
        context.trustCommand(run);
        return Json.array(Json.obj("type", "creraces:command", "command", run,
                "permission_level", Context.COMMAND_LEVEL, "silent", true));
    }

    @Nullable
    private JsonObject nativeAction(List<String> args, String entity) {
        JsonObject position = Json.obj("from", entity);
        switch (args.get(0)) {
            case "playsound" -> {
                // playsound <sound> <source> <targets> [x y z] [volume] [pitch] [minVolume]
                if (args.size() < 4 || !atEntity(args, 4)) {
                    return null;
                }
                context.report.approximated("\"playsound\" is heard by everyone nearby");
                return Json.obj("type", "creraces:play_sound", "sound", Json.id(args.get(1)),
                        "source", soundSource(args.get(2)), "volume", numberOr(args, 7, 1),
                        "pitch", numberOr(args, 8, 1),
                        "position", position);
            }
            case "particle" -> {
                // particle <name> [x y z] [dx dy dz] [speed] [count] [force|normal]
                if (args.size() < 2) {
                    return null;
                }
                String name = args.get(1);
                String path = name.contains(":") ? name.substring(name.indexOf(':') + 1) : name;
                // Since 1.20.5, as in dust{color:[1,0,0],scale:1}
                if (name.contains("{") || PARTICLES_WITH_ARGUMENTS.contains(path) || !atEntity(args, 2)) {
                    return null;
                }
                return Json.obj("type", "creraces:spawn_particles", "particle", Json.id(name),
                        "spread_x", numberOr(args, 5, 0), "spread_y", numberOr(args, 6, 0),
                        "spread_z", numberOr(args, 7, 0), "speed", numberOr(args, 8, 0),
                        "count", numberOr(args, 9, 1), "position", position);
            }
            case "effect" -> {
                return effect(args, entity);
            }
            case "give" -> {
                // give <targets> <item> [count], items with components or NBT stay commands
                if (args.size() < 3 || !args.get(1).equals("@s") || args.get(2).contains("[")
                        || args.get(2).contains("{")) {
                    return null;
                }
                return Json.obj("type", "creraces:give_item", "item", Json.id(args.get(2)),
                        "amount", numberOr(args, 3, 1), "entity", entity);
            }
            case "scale" -> {
                // A size change that stays
                ScaleSet scale = scaleSet(args);
                if (scale == null) {
                    return null;
                }
                return Json.obj("type", "creraces:change_size", "scale", Json.obj(scale.field(), scale.value()),
                        "entity", entity);
            }
            default -> {
                return null;
            }
        }
    }

    /** effect give @s <effect> [seconds] [amplifier] [hideParticles], or effect clear @s [effect]. */
    @Nullable
    private static JsonObject effect(List<String> args, String entity) {
        if (args.size() < 3 || !args.get(2).equals("@s")) {
            return null;
        }
        if (args.get(1).equals("clear")) {
            return args.size() == 3
                    ? Json.obj("type", "creraces:remove_effect", "all", true, "entity", entity)
                    : Json.obj("type", "creraces:remove_effect", "effect", Json.id(args.get(3)), "entity", entity);
        }
        if (!args.get(1).equals("give") || args.size() < 4) {
            return null;
        }
        String effect = Json.id(args.get(3));
        double seconds = args.size() > 4 && args.get(4).equals("infinite") ? -1 : numberOr(args, 4, 30);
        boolean hidden = args.size() > 6 && args.get(6).equals("true");
        return Json.obj("type", "creraces:apply_effect", "effect", effect,
                "duration", seconds < 0 ? -1 : seconds * 20, "amplifier", numberOr(args, 5, 0),
                "visible", !hidden, "entity", entity);
    }

    /** Sound sources as play_sound has them. */
    private static String soundSource(String source) {
        return switch (source) {
            case "player" -> "players";
            case "block" -> "blocks";
            case "record" -> "records";
            default -> source;
        };
    }

    /** A creraces:scale field and its value. */
    private record ScaleSet(String field, double value) {
    }

    /** scale set [type] <value> [@s], with "base" as the default type. Null for other commands and targets. */
    @Nullable
    private static ScaleSet scaleSet(List<String> args) {
        if (args.size() < 3 || !args.get(0).equals("scale") || !args.get(1).equals("set")) {
            return null;
        }
        boolean typed = number(args.get(2)) == null;
        int valueAt = typed ? 3 : 2;
        String field = typed ? scaleField(args.get(2)) : "base";
        Double value = args.size() > valueAt ? number(args.get(valueAt)) : null;
        boolean self = args.size() == valueAt + 1 || (args.size() == valueAt + 2 && args.get(valueAt + 1).equals("@s"));
        return field != null && value != null && self ? new ScaleSet(field, value) : null;
    }

    @Nullable
    private static String scaleField(String type) {
        String path = type.contains(":") ? type.substring(type.indexOf(':') + 1) : type;
        return SCALE_TYPES.get(path);
    }

    /** Whether x y z are missing or all "~". */
    private static boolean atEntity(List<String> args, int index) {
        if (args.size() <= index) {
            return true;
        }
        return args.size() >= index + 3 && args.get(index).equals("~") && args.get(index + 1).equals("~")
                && args.get(index + 2).equals("~");
    }

    private static double numberOr(List<String> args, int index, double fallback) {
        if (args.size() <= index) {
            return fallback;
        }
        Double value = number(args.get(index));
        return value != null ? value : fallback;
    }

    @Nullable
    private static Double number(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Splits on spaces outside of brackets, braces and quotes. */
    private static List<String> tokenize(String command) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        boolean quoted = false;
        for (char c : command.trim().toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && (c == '[' || c == '{')) {
                depth++;
            } else if (!quoted && (c == ']' || c == '}')) {
                depth--;
            }
            if (c == ' ' && depth == 0 && !quoted) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
