package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * A crafted spell. The JSON is the same on pages, in spellbooks and in
 * data/&lt;namespace&gt;/spellcrafting/spells/. Size and strength default to their definitions,
 * other numbers to "steps" in the modifiers. A null conduit is the empty hand, a duration of -1 is
 * forever.
 */
@SuppressWarnings("null")
public record Spell(String name, List<AreaPart> areas, List<FunctionPart> functions, double duration, double time,
        double mana, List<Sacrifice> sacrifices, List<ResourceLocation> particles, List<ResourceLocation> sounds,
        @Nullable ResourceLocation conduit, Trigger trigger) {

    public static final int MAX_NAME_LENGTH = 32;
    public static final String EMPTY_HAND = "empty";
    /** Duration of spells that never end. */
    public static final double FOREVER = -1;

    public boolean lastsForever() {
        return duration == FOREVER;
    }

    /**
     * Where an area starts: in blocks from the caster and relative to where they face, or where
     * they look, up to {@code aim} blocks away.
     */
    public record Origin(double forward, double up, double right, double aim) {
        public static final Origin CASTER = new Origin(0, 0, 0, 0);

        public static Origin relative(double forward, double up, double right) {
            return new Origin(forward, up, right, 0);
        }

        public static Origin aimed(double range) {
            return new Origin(0, 0, 0, range);
        }

        public boolean isAimed() {
            return aim > 0;
        }

        public boolean isMoved() {
            return forward != 0 || up != 0 || right != 0;
        }

        /** Distance from the caster, for the origin pool. */
        double distance() {
            return isAimed() ? aim : Math.abs(forward) + Math.abs(up) + Math.abs(right);
        }
    }

    public record AreaPart(ResourceLocation area, double size, Origin origin) {
    }

    /**
     * {@code entry} is the effect, entity or block for functions with a registry, {@code toggles}
     * the ids of active ones.
     */
    public record FunctionPart(ResourceLocation function, @Nullable ResourceLocation entry, double strength,
            Set<String> toggles, @Nullable BlockPos destination) {
    }

    public enum SacrificeKind {
        HEALTH, HUNGER, EXPERIENCE, ITEM, TAMED
    }

    /** Health, hunger, experience levels, items or a tamed animal, taken when casting. */
    public record Sacrifice(SacrificeKind kind, @Nullable ResourceLocation id, int amount) {
    }

    public sealed interface Trigger permits Gesture, Vocal, Ritual {
        String type();
    }

    /** Points in drawing order, y points down. */
    public record Gesture(List<Point> points) implements Trigger {
        @Override
        public String type() {
            return "gesture";
        }
    }

    public record Point(float x, float y) {
    }

    /** Said in chat while holding the conduit. */
    public record Vocal(String phrase) implements Trigger {
        @Override
        public String type() {
            return "vocal";
        }
    }

    /** A chalk drawing with candles. Only its shape matters, not the size. */
    public record Ritual(List<List<Point>> strokes, List<Point> candles) implements Trigger {
        @Override
        public String type() {
            return "ritual";
        }
    }

    public static Spell fromJson(JsonObject json, SpellcraftingData data) {
        String name = GsonHelper.getAsString(json, "name", "");
        if (name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new JsonParseException("a spell needs a name of 1 to " + MAX_NAME_LENGTH + " characters");
        }

        List<AreaPart> areas = new ArrayList<>();
        for (JsonElement element : array(json, "areas")) {
            JsonObject area = element.getAsJsonObject();
            ResourceLocation id = id(area, "area");
            AreaDefinition definition = data.area(id);
            double size = GsonHelper.getAsDouble(area, "size",
                    definition != null ? definition.size().defaultValue() : 0);
            areas.add(new AreaPart(id, size, origin(area)));
        }

        List<FunctionPart> functions = new ArrayList<>();
        for (JsonElement element : array(json, "functions")) {
            JsonObject function = element.getAsJsonObject();
            ResourceLocation id = id(function, "function");
            FunctionDefinition definition = data.function(id);
            double strength = GsonHelper.getAsDouble(function, "strength",
                    definition != null ? definition.strength().defaultValue() : 0);
            ResourceLocation entry = function.has("entry") ? id(function, "entry") : null;
            Set<String> toggles = new HashSet<>();
            for (JsonElement toggle : array(function, "toggles")) {
                toggles.add(toggle.getAsString());
            }
            functions.add(new FunctionPart(id, entry, strength, Set.copyOf(toggles), destination(function)));
        }

        List<Sacrifice> sacrifices = new ArrayList<>();
        for (JsonElement element : array(json, "sacrifices")) {
            sacrifices.add(sacrifice(element.getAsJsonObject()));
        }

        JsonObject design = json.has("design") ? json.getAsJsonObject("design") : new JsonObject();
        String conduit = GsonHelper.getAsString(json, "conduit", EMPTY_HAND);

        return new Spell(name, areas, functions,
                GsonHelper.getAsDouble(json, "duration", data.steps(SpellPool.DURATION).defaultValue()),
                GsonHelper.getAsDouble(json, "time", data.steps(SpellPool.TIME).defaultValue()),
                GsonHelper.getAsDouble(json, "mana", data.steps(SpellPool.MANA).defaultValue()),
                sacrifices, ids(design, "particles"), ids(design, "sounds"),
                conduit.equals(EMPTY_HAND) ? null : parseId(conduit, "conduit"),
                trigger(json));
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("name", name);

        JsonArray areaList = new JsonArray();
        for (AreaPart part : areas) {
            JsonObject area = new JsonObject();
            area.addProperty("area", part.area().toString());
            area.addProperty("size", part.size());
            if (part.origin().isAimed()) {
                JsonObject origin = new JsonObject();
                origin.addProperty("aim", part.origin().aim());
                area.add("origin", origin);
            } else if (part.origin().isMoved()) {
                JsonObject origin = new JsonObject();
                origin.addProperty("forward", part.origin().forward());
                origin.addProperty("up", part.origin().up());
                origin.addProperty("right", part.origin().right());
                area.add("origin", origin);
            }
            areaList.add(area);
        }
        json.add("areas", areaList);

        JsonArray functionList = new JsonArray();
        for (FunctionPart part : functions) {
            JsonObject function = new JsonObject();
            function.addProperty("function", part.function().toString());
            if (part.entry() != null) {
                function.addProperty("entry", part.entry().toString());
            }
            function.addProperty("strength", part.strength());
            if (!part.toggles().isEmpty()) {
                JsonArray toggles = new JsonArray();
                new TreeSet<>(part.toggles()).forEach(toggles::add);
                function.add("toggles", toggles);
            }
            if (part.destination() != null) {
                JsonArray destination = new JsonArray();
                destination.add(part.destination().getX());
                destination.add(part.destination().getY());
                destination.add(part.destination().getZ());
                function.add("destination", destination);
            }
            functionList.add(function);
        }
        json.add("functions", functionList);

        json.addProperty("duration", duration);
        json.addProperty("time", time);
        json.addProperty("mana", mana);

        if (!sacrifices.isEmpty()) {
            JsonArray sacrificeList = new JsonArray();
            for (Sacrifice sacrifice : sacrifices) {
                JsonObject entry = new JsonObject();
                entry.addProperty("type", sacrifice.kind().name().toLowerCase(Locale.ROOT));
                if (sacrifice.id() != null) {
                    entry.addProperty("id", sacrifice.id().toString());
                }
                entry.addProperty("amount", sacrifice.amount());
                sacrificeList.add(entry);
            }
            json.add("sacrifices", sacrificeList);
        }

        JsonObject design = new JsonObject();
        design.add("particles", idArray(particles));
        design.add("sounds", idArray(sounds));
        json.add("design", design);

        json.addProperty("conduit", conduit == null ? EMPTY_HAND : conduit.toString());
        json.add("trigger", triggerJson());
        return json;
    }

    private JsonObject triggerJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", trigger.type());
        if (trigger instanceof Gesture gesture) {
            json.add("points", pointArray(gesture.points()));
        } else if (trigger instanceof Vocal vocal) {
            json.addProperty("phrase", vocal.phrase());
        } else if (trigger instanceof Ritual ritual) {
            JsonArray strokes = new JsonArray();
            ritual.strokes().forEach(stroke -> strokes.add(pointArray(stroke)));
            json.add("strokes", strokes);
            json.add("candles", pointArray(ritual.candles()));
        }
        return json;
    }

    private static Trigger trigger(JsonObject json) {
        if (!json.has("trigger") || !json.get("trigger").isJsonObject()) {
            throw new JsonParseException("a spell needs a trigger");
        }
        JsonObject trigger = json.getAsJsonObject("trigger");
        String type = GsonHelper.getAsString(trigger, "type", "");
        return switch (type) {
            case "gesture" -> new Gesture(points(array(trigger, "points")));
            case "vocal" -> new Vocal(GsonHelper.getAsString(trigger, "phrase", "").strip());
            case "ritual" -> {
                List<List<Point>> strokes = new ArrayList<>();
                for (JsonElement stroke : array(trigger, "strokes")) {
                    strokes.add(points(stroke.getAsJsonArray()));
                }
                yield new Ritual(strokes, points(array(trigger, "candles")));
            }
            default -> throw new JsonParseException("unknown trigger type '" + type + "'");
        };
    }

    private static Sacrifice sacrifice(JsonObject json) {
        String type = GsonHelper.getAsString(json, "type", "");
        return switch (type) {
            case "health" -> new Sacrifice(SacrificeKind.HEALTH, null, GsonHelper.getAsInt(json, "amount", 1));
            case "hunger" -> new Sacrifice(SacrificeKind.HUNGER, null, GsonHelper.getAsInt(json, "amount", 1));
            case "experience" -> new Sacrifice(SacrificeKind.EXPERIENCE, null, GsonHelper.getAsInt(json, "amount", 1));
            case "item" -> new Sacrifice(SacrificeKind.ITEM, id(json, "id"), GsonHelper.getAsInt(json, "amount", 1));
            case "tamed" -> new Sacrifice(SacrificeKind.TAMED, id(json, "id"), 1);
            default -> throw new JsonParseException("unknown sacrifice type '" + type + "'");
        };
    }

    /** Either { "aim": 12 } or { "forward": 2, "up": 0, "right": 0 }. */
    private static Origin origin(JsonObject area) {
        if (!area.has("origin")) {
            return Origin.CASTER;
        }
        JsonObject origin = area.getAsJsonObject("origin");
        if (origin.has("aim")) {
            double aim = GsonHelper.getAsDouble(origin, "aim", 0);
            if (aim <= 0 || origin.has("forward") || origin.has("up") || origin.has("right")) {
                throw new JsonParseException("an aimed origin needs only an 'aim' distance above 0");
            }
            return Origin.aimed(aim);
        }
        return Origin.relative(GsonHelper.getAsDouble(origin, "forward", 0), GsonHelper.getAsDouble(origin, "up", 0),
                GsonHelper.getAsDouble(origin, "right", 0));
    }

    private static List<Point> points(JsonArray array) {
        List<Point> points = new ArrayList<>();
        for (JsonElement element : array) {
            JsonArray pair = element.getAsJsonArray();
            points.add(new Point(pair.get(0).getAsFloat(), pair.get(1).getAsFloat()));
        }
        return points;
    }

    private static JsonArray pointArray(List<Point> points) {
        JsonArray array = new JsonArray();
        for (Point point : points) {
            JsonArray pair = new JsonArray();
            pair.add(Math.round(point.x() * 1000) / 1000f);
            pair.add(Math.round(point.y() * 1000) / 1000f);
            array.add(pair);
        }
        return array;
    }

    private static List<ResourceLocation> ids(JsonObject json, String key) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (JsonElement element : array(json, key)) {
            ids.add(parseId(element.getAsString(), key));
        }
        return ids;
    }

    private static JsonArray idArray(List<ResourceLocation> ids) {
        JsonArray array = new JsonArray();
        ids.forEach(id -> array.add(id.toString()));
        return array;
    }

    /** "destination" as [x, y, z], or null. */
    @Nullable
    private static BlockPos destination(JsonObject function) {
        JsonArray xyz = array(function, "destination");
        if (xyz.size() != 3) {
            return null;
        }
        return new BlockPos(xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt());
    }

    private static JsonArray array(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonArray() ? json.getAsJsonArray(key) : new JsonArray();
    }

    private static ResourceLocation id(JsonObject json, String key) {
        if (!json.has(key)) {
            throw new JsonParseException("missing '" + key + "'");
        }
        return parseId(json.get(key).getAsString(), key);
    }

    private static ResourceLocation parseId(String text, String key) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null) {
            throw new JsonParseException("'" + key + "' is not a valid id: " + text);
        }
        return id;
    }
}
