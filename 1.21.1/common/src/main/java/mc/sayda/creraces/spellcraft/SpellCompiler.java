package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.actions.TemplateAction;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Turns spells into actions. Fills an area's "actions" with the functions and "particles" with each
 * particle, and plays sounds where the first area starts. See AreaDefinition and FunctionDefinition
 * for the placeholders.
 */
@SuppressWarnings("null")
public final class SpellCompiler {
    private SpellCompiler() {
    }

    /** Where the areas start. */
    public enum Start {
        /** The caster, plus the area's origin height. */
        CASTER("self"),
        /** The interacted block, for rituals the one in the middle. */
        BLOCK("block"),
        /** The caster's eyes, for Spell Stones, whose stand-in has them right in front of the block. */
        EYES("eyes");

        private final String source;

        Start(String source) {
            this.source = source;
        }
    }

    /**
     * Compiles a spell with its areas starting at {@code start}. Aimed ones always start where the
     * caster looks. Null if a definition is missing or a template is broken, which is logged.
     */
    @Nullable
    public static List<ActionRegistry.RaceAction> compile(Spell spell, SpellcraftingData data, Start start) {
        try {
            JsonArray actions = new JsonArray();
            boolean first = true;
            for (Spell.AreaPart part : spell.areas()) {
                AreaDefinition area = data.area(part.area());
                if (area == null) {
                    throw new IllegalArgumentException("unknown area " + part.area());
                }
                JsonObject args = new JsonObject();
                args.addProperty("size", part.size());
                args.add("origin", origin(part.origin(), area, start));
                addFunctions(spell, data, args, TemplateAction.fill(area.geometry(), args).getAsJsonObject());

                if (area.particles() != null) {
                    for (ResourceLocation particle : spell.particles()) {
                        JsonObject particleArgs = args.deepCopy();
                        particleArgs.addProperty("particle", particle.toString());
                        actions.add(TemplateAction.fill(area.particles(), particleArgs));
                    }
                }
                if (first) {
                    for (ResourceLocation sound : spell.sounds()) {
                        actions.add(sound(sound, args.get("origin")));
                    }
                    first = false;
                }
                actions.addAll(TemplateAction.fill(area.actions(), args).getAsJsonArray());
            }
            JsonObject compiled = new JsonObject();
            compiled.add("actions", actions);
            return ActionRegistry.listFromJson(compiled, "actions");
        } catch (RuntimeException e) {
            CreRaces.LOGGER.error("Spell '{}' could not be compiled: {}", spell.name(), e.getMessage());
            return null;
        }
    }

    /** Fills in "entity_functions" and "block_functions", which also get the area's geometry. */
    private static void addFunctions(Spell spell, SpellcraftingData data, JsonObject args, JsonObject geometry) {
        JsonArray entityFunctions = new JsonArray();
        JsonArray areaFunctions = new JsonArray();
        for (Spell.FunctionPart part : spell.functions()) {
            FunctionDefinition function = data.function(part.function());
            if (function == null) {
                throw new IllegalArgumentException("unknown function " + part.function());
            }
            JsonArray filled = TemplateAction.fill(function.actions(), functionArgs(spell, part, function, data))
                    .getAsJsonArray();
            for (JsonElement action : filled) {
                if (function.onArea()) {
                    areaFunctions.add(withGeometry(action.getAsJsonObject(), geometry));
                } else {
                    entityFunctions.add(action);
                }
            }
        }
        args.add("entity_functions", entityFunctions);
        args.add("block_functions", areaFunctions);
    }

    private static JsonObject functionArgs(Spell spell, Spell.FunctionPart part, FunctionDefinition function,
            SpellcraftingData data) {
        JsonObject args = new JsonObject();
        args.addProperty("entry", part.entry() != null ? part.entry().toString() : "");
        args.addProperty("strength", part.strength());
        args.addProperty("duration", spell.duration());
        // -1 is forever for all of these
        args.addProperty("duration_ticks", spell.lastsForever() ? -1 : Math.round(spell.duration() * 20));
        args.add("blacklisted_blocks", data.blacklisted("blocks"));
        if (part.destination() != null) {
            args.addProperty("x", part.destination().getX() + 0.5);
            args.addProperty("y", part.destination().getY());
            args.addProperty("z", part.destination().getZ() + 0.5);
        }
        for (FunctionDefinition.Toggle toggle : function.toggles()) {
            args.add(toggle.id(), (part.toggles().contains(toggle.id()) ? toggle.on() : toggle.off()).deepCopy());
        }
        return args;
    }

    /** Doesn't replace keys the function already has. */
    private static JsonObject withGeometry(JsonObject action, JsonObject geometry) {
        JsonObject merged = action.deepCopy();
        for (Map.Entry<String, JsonElement> key : geometry.entrySet()) {
            if (!merged.has(key.getKey())) {
                merged.add(key.getKey(), key.getValue().deepCopy());
            }
        }
        return merged;
    }

    private static JsonObject origin(Spell.Origin origin, AreaDefinition area, Start start) {
        JsonObject position = new JsonObject();
        if (origin.isAimed()) {
            position.addProperty("from", "aim");
            position.addProperty("range", origin.aim());
            position.addProperty("y", area.aimHeight());
            return position;
        }
        position.addProperty("from", start.source);
        if (start == Start.BLOCK) {
            position.addProperty("x", 0.5);
            position.addProperty("z", 0.5);
        }
        // Eyes are already high enough
        position.addProperty("y", origin.up() + (start == Start.EYES ? 0 : area.originHeight()));
        position.addProperty("forward", origin.forward());
        position.addProperty("right", origin.right());
        return position;
    }

    private static JsonObject sound(ResourceLocation sound, JsonElement origin) {
        JsonObject action = new JsonObject();
        action.addProperty("type", "creraces:play_sound");
        action.addProperty("sound", sound.toString());
        action.add("position", origin.deepCopy());
        return action;
    }
}
