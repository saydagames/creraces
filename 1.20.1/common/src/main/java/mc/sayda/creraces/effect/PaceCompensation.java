package mc.sayda.creraces.effect;

import mc.sayda.creraces.CreRaces;
import net.minecraft.world.entity.LivingEntity;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleModifier;
import virtuoel.pehkui.api.ScaleRegistries;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;
import virtuoel.pehkui.api.TypedScaleModifier;

/**
 * Makes small players move at a normal pace. Pehkui's motion scale includes the base scale, so
 * small races also get a smaller step height and slower falling. Two scale types of our own
 * multiply motion and flight to make up for it.
 * <p>Only use this with Pehkui installed.
 */
public final class PaceCompensation {
    private static ScaleType walk;
    private static ScaleType flight;
    /** Compared to a normal player. */
    private static final float FLIGHT_BOOST = 2.0f;

    private PaceCompensation() {
    }

    public static void register() {
        walk = registerMultiplier("walk_compensation", ScaleTypes.MOTION);
        flight = registerMultiplier("flight_compensation", ScaleTypes.FLIGHT);
    }

    private static ScaleType registerMultiplier(String name, ScaleType target) {
        ScaleType[] type = new ScaleType[1];
        ScaleModifier multiplier = ScaleRegistries.register(ScaleRegistries.SCALE_MODIFIERS,
                CreRaces.id(name + "_multiplier"), new TypedScaleModifier(() -> type[0]));
        type[0] = ScaleRegistries.register(ScaleRegistries.SCALE_TYPES, CreRaces.id(name),
                ScaleType.Builder.create().defaultTickDelay(0).addDependentModifier(multiplier).build());
        target.getDefaultBaseValueModifiers().add(multiplier);
        return type[0];
    }

    /** Undoes the base scale's effect on motion. */
    static void normalWalk(LivingEntity entity) {
        float base = ScaleTypes.BASE.getScaleData(entity).getScale();
        set(walk, entity, base > 0 ? 1.0f / base : 1.0f);
    }

    /** Raises flight speed to FLIGHT_BOOST times normal, never lowers it. */
    static void boostFlight(LivingEntity entity) {
        if (flight == null) {
            return;
        }
        // Without our own multiplier
        float own = flight.getScaleData(entity).getScale();
        float others = own > 0 ? ScaleTypes.FLIGHT.getScaleData(entity).getScale() / own : 1.0f;
        set(flight, entity, others > 0 ? Math.max(1.0f, FLIGHT_BOOST / others) : 1.0f);
    }

    static void resetWalk(LivingEntity entity) {
        set(walk, entity, 1.0f);
    }

    static void resetFlight(LivingEntity entity) {
        set(flight, entity, 1.0f);
    }

    private static void set(ScaleType type, LivingEntity entity, float value) {
        if (type == null) {
            return;
        }
        ScaleData data = type.getScaleData(entity);
        if (data.getBaseScale() != value || data.getTargetScale() != value) {
            data.setScale(value);
            data.setTargetScale(value);
        }
    }
}
