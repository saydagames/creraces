package mc.sayda.creraces.client.screen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import mc.sayda.creraces.block.entity.SpellcraftingTableBlockEntity;
import mc.sayda.creraces.spellcraft.AreaDefinition;
import mc.sayda.creraces.spellcraft.FunctionDefinition;
import mc.sayda.creraces.spellcraft.RitualSketch;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellPool;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import mc.sayda.creraces.spellcraft.StepRange;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The spell being made at a spellcrafting table. The slots decide its areas and functions, this
 * keeps their settings and everything else. It is kept when the screen closes.
 */
@SuppressWarnings("null")
final class SpellDraft {
    static final int SLOTS = SpellcraftingTableBlockEntity.COMPONENT_SLOTS;

    /**
     * Settings of the area in a slot, reset when the area changes. It starts at an offset from the
     * caster (forward, up, right) or, if aimed, where they look, up to {@code aim} blocks away.
     */
    static final class AreaRow {
        @Nullable
        ResourceLocation area;
        double size;
        double forward;
        double up;
        double right;
        boolean aimed;
        double aim;

        void follow(AreaDefinition definition, StepRange origins) {
            if (!definition.id().equals(area)) {
                area = definition.id();
                size = definition.size().defaultValue();
                forward = 0;
                up = 0;
                right = 0;
                aimed = definition.aimed() && !definition.relative();
                aim = defaultAim(origins);
            }
        }
    }

    /** Half the furthest origin allowed, in whole steps. */
    static double defaultAim(StepRange origins) {
        return Math.max(origins.step(), Math.round(origins.max() / 2 / origins.step()) * origins.step());
    }

    /** Settings of the function in a slot, reset when the function changes. */
    static final class FunctionRow {
        @Nullable
        ResourceLocation function;
        @Nullable
        ResourceLocation entry;
        double strength;
        final Set<String> toggles = new HashSet<>();
        /** x, y and z as typed. */
        final String[] destination = { "", "", "" };

        void follow(FunctionDefinition definition) {
            if (!definition.id().equals(function)) {
                function = definition.id();
                entry = null;
                strength = definition.strength().defaultValue();
                toggles.clear();
                Arrays.fill(destination, "");
            }
        }

        /** Null until all three are numbers. */
        @Nullable
        BlockPos destination() {
            try {
                return new BlockPos(Integer.parseInt(destination[0]), Integer.parseInt(destination[1]),
                        Integer.parseInt(destination[2]));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    String name = "";
    final AreaRow[] areas = new AreaRow[SLOTS];
    final FunctionRow[] functions = new FunctionRow[SLOTS];
    double duration;
    double time;
    double mana;
    int healthSacrifice;
    int hungerSacrifice;
    int experienceSacrifice;
    @Nullable
    ResourceLocation itemSacrifice;
    int itemCount = 1;
    @Nullable
    ResourceLocation tamedSacrifice;
    final List<ResourceLocation> particles = new ArrayList<>();
    final List<ResourceLocation> sounds = new ArrayList<>();
    @Nullable
    ResourceLocation conduit;
    String trigger = "vocal";
    final List<Spell.Point> gesture = new ArrayList<>();
    String phrase = "";
    // The chalk ritual from the paint tool
    final List<RitualSketch.Shape> shapes = new ArrayList<>();
    final List<RitualSketch.Link> links = new ArrayList<>();
    final List<List<Spell.Point>> penStrokes = new ArrayList<>();
    final List<Spell.Point> candles = new ArrayList<>();
    // Settings for the next shape
    int shapeCorners = 5;
    boolean shapeCurved;

    private SpellDraft() {
        for (int i = 0; i < SLOTS; i++) {
            areas[i] = new AreaRow();
            functions[i] = new FunctionRow();
        }
    }

    /** A new draft with default values. */
    static SpellDraft start(SpellcraftingData data) {
        SpellDraft draft = new SpellDraft();
        draft.duration = data.steps(SpellPool.DURATION).defaultValue();
        draft.time = data.steps(SpellPool.TIME).defaultValue();
        draft.mana = data.steps(SpellPool.MANA).defaultValue();
        return draft;
    }

    /** Matches the settings to the components in the slots, null for empty ones. */
    void follow(SpellcraftingData data, ResourceLocation[] areaSlots, ResourceLocation[] functionSlots) {
        for (int i = 0; i < SLOTS; i++) {
            AreaDefinition area = areaSlots[i] == null ? null : data.area(areaSlots[i]);
            if (area != null) {
                areas[i].follow(area, data.steps(SpellPool.ORIGIN));
            }
            FunctionDefinition function = functionSlots[i] == null ? null : data.function(functionSlots[i]);
            if (function != null) {
                functions[i].follow(function);
            }
        }
    }

    /** The JSON written to a page. Areas and functions include their slot, for the table to check them. */
    JsonObject toJson(ResourceLocation[] areaSlots, ResourceLocation[] functionSlots) {
        JsonObject json = new JsonObject();
        json.addProperty("name", name.strip());

        JsonArray areaList = new JsonArray();
        for (int i = 0; i < SLOTS; i++) {
            AreaRow row = areas[i];
            if (areaSlots[i] == null || !areaSlots[i].equals(row.area)) {
                continue;
            }
            JsonObject area = new JsonObject();
            area.addProperty("slot", i);
            area.addProperty("area", row.area.toString());
            area.addProperty("size", row.size);
            JsonObject origin = new JsonObject();
            if (row.aimed) {
                origin.addProperty("aim", row.aim);
            } else {
                origin.addProperty("forward", row.forward);
                origin.addProperty("up", row.up);
                origin.addProperty("right", row.right);
            }
            area.add("origin", origin);
            areaList.add(area);
        }
        json.add("areas", areaList);

        JsonArray functionList = new JsonArray();
        for (int i = 0; i < SLOTS; i++) {
            FunctionRow row = functions[i];
            if (functionSlots[i] == null || !functionSlots[i].equals(row.function)) {
                continue;
            }
            JsonObject function = new JsonObject();
            function.addProperty("slot", i);
            function.addProperty("function", row.function.toString());
            if (row.entry != null) {
                function.addProperty("entry", row.entry.toString());
            }
            function.addProperty("strength", row.strength);
            if (!row.toggles.isEmpty()) {
                JsonArray toggles = new JsonArray();
                new TreeSet<>(row.toggles).forEach(toggles::add);
                function.add("toggles", toggles);
            }
            BlockPos destination = row.destination();
            if (destination != null) {
                JsonArray xyz = new JsonArray();
                xyz.add(destination.getX());
                xyz.add(destination.getY());
                xyz.add(destination.getZ());
                function.add("destination", xyz);
            }
            functionList.add(function);
        }
        json.add("functions", functionList);

        json.addProperty("duration", duration);
        json.addProperty("time", time);
        json.addProperty("mana", mana);

        JsonArray sacrifices = new JsonArray();
        if (healthSacrifice > 0) {
            sacrifices.add(sacrifice("health", null, healthSacrifice));
        }
        if (hungerSacrifice > 0) {
            sacrifices.add(sacrifice("hunger", null, hungerSacrifice));
        }
        if (experienceSacrifice > 0) {
            sacrifices.add(sacrifice("experience", null, experienceSacrifice));
        }
        if (itemSacrifice != null) {
            sacrifices.add(sacrifice("item", itemSacrifice, itemCount));
        }
        if (tamedSacrifice != null) {
            sacrifices.add(sacrifice("tamed", tamedSacrifice, 1));
        }
        json.add("sacrifices", sacrifices);

        JsonObject design = new JsonObject();
        design.add("particles", ids(particles));
        design.add("sounds", ids(sounds));
        json.add("design", design);
        json.addProperty("conduit", conduit == null ? Spell.EMPTY_HAND : conduit.toString());

        JsonObject triggerJson = new JsonObject();
        triggerJson.addProperty("type", trigger);
        switch (trigger) {
            case "gesture" -> triggerJson.add("points", points(gesture));
            case "ritual" -> {
                JsonArray strokes = new JsonArray();
                RitualSketch.strokes(shapes, links, penStrokes).forEach(stroke -> strokes.add(points(stroke)));
                triggerJson.add("strokes", strokes);
                triggerJson.add("candles", points(candles));
            }
            default -> triggerJson.addProperty("phrase", phrase.strip());
        }
        json.add("trigger", triggerJson);
        return json;
    }

    private static JsonObject sacrifice(String type, @Nullable ResourceLocation id, int amount) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        if (id != null) {
            json.addProperty("id", id.toString());
        }
        json.addProperty("amount", amount);
        return json;
    }

    private static JsonArray ids(List<ResourceLocation> ids) {
        JsonArray array = new JsonArray();
        ids.forEach(id -> array.add(id.toString()));
        return array;
    }

    private static JsonArray points(List<Spell.Point> points) {
        JsonArray array = new JsonArray();
        for (Spell.Point point : points) {
            JsonArray pair = new JsonArray();
            pair.add(point.x());
            pair.add(point.y());
            array.add(pair);
        }
        return array;
    }
}
