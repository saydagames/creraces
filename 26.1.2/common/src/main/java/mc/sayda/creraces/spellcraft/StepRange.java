package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Default, step size and limits of a number in a spell:
 * {@code { "default": 3, "step": 1, "min": 1, "max": 16 }}. Fixed at 0 if missing.
 */
public record StepRange(double defaultValue, double step, double min, double max) {
    public static final StepRange FIXED = new StepRange(0, 1, 0, 0);

    private static final double EPSILON = 1e-6;

    public static StepRange fromJson(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        if (element == null || !element.isJsonObject()) {
            return FIXED;
        }
        JsonObject json = element.getAsJsonObject();
        double defaultValue = CostTable.number(json, "default", 0);
        double step = CostTable.number(json, "step", 1);
        if (step <= 0) {
            throw new IllegalArgumentException("'" + key + "' needs a step above 0, not " + step);
        }
        return new StepRange(defaultValue, step,
                CostTable.number(json, "min", defaultValue),
                CostTable.number(json, "max", defaultValue));
    }

    public boolean isFixed() {
        return min == max;
    }

    /** Steps from the default, can be negative. */
    public int steps(double value) {
        return (int) Math.round((value - defaultValue) / step);
    }

    public double valueAt(int steps) {
        return defaultValue + steps * step;
    }

    /** Whether the value is on a step and within the limits. */
    public boolean allows(double value) {
        return value >= min - EPSILON && value <= max + EPSILON
                && Math.abs(valueAt(steps(value)) - value) < EPSILON;
    }
}
