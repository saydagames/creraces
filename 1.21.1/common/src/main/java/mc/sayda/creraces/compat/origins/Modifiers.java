package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Origins' attribute modifiers, with their old and new names, and Apoli's value modifiers. */
final class Modifiers {
    enum Kind { ADD, MULTIPLY_BASE, MULTIPLY_TOTAL, AT_LEAST, AT_MOST, SET }

    record Modifier(Kind kind, double value, @Nullable String attribute, String operation) {
    }

    /** An operation and value for modify_value. */
    record Change(String operation, double value) {
    }

    private Modifiers() {
    }

    /** Reads "modifier" or "modifiers", one object or a list. */
    static List<Modifier> read(@Nullable JsonElement element) {
        List<Modifier> result = new ArrayList<>();
        for (JsonObject json : Json.objects(element)) {
            String operation = Json.string(json, "operation", "addition");
            String attribute = json.has("attribute") ? Json.id(Json.string(json, "attribute", "")) : null;
            result.add(new Modifier(kind(operation), Json.number(json, 0, "amount", "value"), attribute, operation));
        }
        return result;
    }

    static List<Modifier> read(JsonObject power) {
        List<Modifier> result = read(power.get("modifier"));
        result.addAll(read(power.get("modifiers")));
        return result;
    }

    private static Kind kind(String operation) {
        return switch (operation) {
            case "addition", "add_value", "add_base_early", "add_base_late", "add_total_early",
                    "add_total_late" -> Kind.ADD;
            case "multiply_base", "add_multiplied_base", "multiply_base_additive",
                    "multiply_base_multiplicative" -> Kind.MULTIPLY_BASE;
            case "multiply_total", "add_multiplied_total", "multiply_total_additive",
                    "multiply_total_multiplicative" -> Kind.MULTIPLY_TOTAL;
            case "set_base", "set_total" -> Kind.SET;
            // In Apoli "min" is the lowest the value can be
            case "min_base", "min_total" -> Kind.AT_LEAST;
            case "max_base", "max_total" -> Kind.AT_MOST;
            default -> throw Unsupported.unknown("unknown modifier operation \"" + operation + "\"");
        };
    }

    static String attributeOperation(Modifier modifier) {
        return switch (modifier.kind()) {
            case ADD -> "add_value";
            case MULTIPLY_BASE -> "add_multiplied_base";
            case MULTIPLY_TOTAL -> "add_multiplied_total";
            case AT_LEAST -> "at_least";
            case AT_MOST -> "at_most";
            case SET -> "set";
        };
    }

    /** Whether our operation only comes close, such as for multiplicative stacking. */
    static boolean isApproximate(Modifier modifier) {
        return modifier.operation().endsWith("_multiplicative") || modifier.operation().endsWith("_late")
                || modifier.operation().equals("add_total_early");
    }

    /** The product of all modifiers. Throws if one isn't a multiplier. */
    static double factor(List<Modifier> modifiers) {
        double factor = 1;
        for (Modifier modifier : modifiers) {
            if (modifier.kind() != Kind.MULTIPLY_BASE && modifier.kind() != Kind.MULTIPLY_TOTAL) {
                throw Unsupported.feature("an \"" + modifier.operation() + "\" modifier where only multiplying works");
            }
            factor *= 1 + modifier.value();
        }
        return factor;
    }

    /**
     * The modifiers as changes in Apoli's order: base before total, and in each additions,
     * multipliers, late additions, min, max and set.
     */
    static List<Change> changes(@Nullable JsonElement element) {
        return inOrder(read(element)).stream().map(Modifiers::change).toList();
    }

    /** In the order Apoli applies them. */
    static List<Modifier> inOrder(List<Modifier> modifiers) {
        return modifiers.stream().sorted(Comparator.comparingInt(Modifiers::order)).toList();
    }

    private static Change change(Modifier modifier) {
        return switch (modifier.kind()) {
            case ADD -> new Change("add", modifier.value());
            case MULTIPLY_BASE, MULTIPLY_TOTAL -> new Change("multiply", 1 + modifier.value());
            case AT_LEAST -> new Change("at_least", modifier.value());
            case AT_MOST -> new Change("at_most", modifier.value());
            case SET -> new Change("set", modifier.value());
        };
    }

    private static int order(Modifier modifier) {
        String operation = modifier.operation();
        int phase = operation.contains("total") ? 10 : 0;
        int step = switch (modifier.kind()) {
            case ADD -> operation.endsWith("_late") ? 3 : 0;
            case MULTIPLY_BASE, MULTIPLY_TOTAL -> operation.endsWith("_multiplicative") ? 2 : 1;
            case AT_LEAST -> 4;
            case AT_MOST -> 5;
            case SET -> 6;
        };
        return phase + step;
    }
}
