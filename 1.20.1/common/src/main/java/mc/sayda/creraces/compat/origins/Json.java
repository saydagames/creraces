package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.NbtOps;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Helpers for reading Origins JSON and writing our own. */
final class Json {
    private Json() {
    }

    /** Takes alternating keys and values: JsonElements, strings, numbers or booleans. */
    static JsonObject obj(Object... keysAndValues) {
        JsonObject json = new JsonObject();
        for (int i = 0; i + 1 < keysAndValues.length; i += 2) {
            json.add((String) keysAndValues[i], element(keysAndValues[i + 1]));
        }
        return json;
    }

    /** Copies all keys of {@code from} into {@code into}. */
    static JsonObject merge(JsonObject into, JsonObject from) {
        from.entrySet().forEach(entry -> into.add(entry.getKey(), entry.getValue()));
        return into;
    }

    static JsonArray array(Collection<?> values) {
        JsonArray array = new JsonArray();
        values.forEach(value -> array.add(element(value)));
        return array;
    }

    static JsonArray array(Object... values) {
        return array(List.of(values));
    }

    static JsonElement element(Object value) {
        if (value instanceof JsonElement element) {
            return element;
        }
        if (value instanceof String text) {
            return new JsonPrimitive(text);
        }
        if (value instanceof Number number) {
            return new JsonPrimitive(number);
        }
        if (value instanceof Boolean bool) {
            return new JsonPrimitive(bool);
        }
        throw new IllegalArgumentException("Not a JSON value: " + value);
    }

    /** The type without its namespace. */
    static String type(JsonObject json) {
        String type = string(json, "type", "");
        int colon = type.indexOf(':');
        return (colon >= 0 ? type.substring(colon + 1) : type).toLowerCase(Locale.ROOT);
    }

    /** The type with its namespace, for logging. */
    static String fullType(JsonObject json) {
        return string(json, "type", "<no type>");
    }

    static String string(JsonObject json, String key, String fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    /** The first of these keys that is present, for fields with several names. */
    @Nullable
    static JsonElement first(JsonObject json, String... keys) {
        for (String key : keys) {
            JsonElement element = json.get(key);
            if (element != null && !element.isJsonNull()) {
                return element;
            }
        }
        return null;
    }

    static double number(JsonObject json, double fallback, String... keys) {
        JsonElement element = first(json, keys);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        try {
            return element.getAsDouble();
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static boolean bool(JsonObject json, String key, boolean fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        // Some addons write booleans as strings
        return Boolean.parseBoolean(element.getAsString());
    }

    @Nullable
    static JsonObject object(JsonObject json, String... keys) {
        JsonElement element = first(json, keys);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    /** Takes one object or a list. */
    static List<JsonObject> objects(@Nullable JsonElement element) {
        List<JsonObject> result = new ArrayList<>();
        if (element == null) {
            return result;
        }
        if (element.isJsonObject()) {
            result.add(element.getAsJsonObject());
        } else if (element.isJsonArray()) {
            for (JsonElement entry : element.getAsJsonArray()) {
                if (entry.isJsonObject()) {
                    result.add(entry.getAsJsonObject());
                }
            }
        }
        return result;
    }

    /** Takes one string or a list. */
    static List<String> strings(@Nullable JsonElement element) {
        List<String> result = new ArrayList<>();
        if (element == null) {
            return result;
        }
        if (element.isJsonPrimitive()) {
            result.add(element.getAsString());
        } else if (element.isJsonArray()) {
            for (JsonElement entry : element.getAsJsonArray()) {
                if (entry.isJsonPrimitive()) {
                    result.add(entry.getAsString());
                }
            }
        }
        return result;
    }

    /** A vector under {@code key}, or in three separate fields. Missing ones are {@code fallback}. */
    static double[] vector(JsonObject json, String key, String xKey, String yKey, String zKey, double[] fallback) {
        JsonObject vector = object(json, key);
        JsonObject from = vector != null ? vector : json;
        String[] keys = vector != null ? new String[] { "x", "y", "z" } : new String[] { xKey, yKey, zKey };
        return new double[] { number(from, fallback[0], keys[0]), number(from, fallback[1], keys[1]),
                number(from, fallback[2], keys[2]) };
    }

    /** A vector under {@code key}, zero if missing. */
    static double[] vector(JsonObject json, String key) {
        return vector(json, key, "", "", "", new double[3]);
    }

    /** Takes SNBT or a JSON object. */
    static String snbt(@Nullable JsonElement nbt) {
        if (nbt == null || nbt.isJsonNull()) {
            return "{}";
        }
        if (nbt.isJsonPrimitive()) {
            return nbt.getAsString();
        }
        return Dynamic.convert(JsonOps.INSTANCE, NbtOps.INSTANCE, nbt).toString();
    }

    /** Adds "minecraft:" to ids without a namespace. Tags keep their '#'. */
    static String id(String id) {
        boolean tag = id.startsWith("#");
        String bare = tag ? id.substring(1) : id;
        String full = bare.contains(":") ? bare : "minecraft:" + bare;
        return tag ? "#" + full : full;
    }

    /** Turns "kitsune_fox" into "Kitsune Fox". */
    static String pretty(String path) {
        String last = path.substring(path.lastIndexOf('/') + 1);
        StringBuilder out = new StringBuilder();
        for (String word : last.split("[_\\-]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
