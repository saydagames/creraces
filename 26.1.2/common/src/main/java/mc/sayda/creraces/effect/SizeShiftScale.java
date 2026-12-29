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
 * A scale type of our own for the size potions, to stack with the race's size. Pehkui syncs it.
 * <p>Only use this with Pehkui installed.
 */
public final class SizeShiftScale {
    private static ScaleType size;

    private SizeShiftScale() {
    }

    public static void register() {
        // Types update in the order they're registered. Read BASE first so Pehkui's come before
        // ours, or hitboxes end up a step behind
        ScaleType base = ScaleTypes.BASE;
        ScaleModifier multiplier = ScaleRegistries.register(ScaleRegistries.SCALE_MODIFIERS,
                CreRaces.id("size_shift_multiplier"), new TypedScaleModifier(() -> size));
        size = ScaleRegistries.register(ScaleRegistries.SCALE_TYPES, CreRaces.id("size_shift"),
                ScaleType.Builder.create().affectsDimensions().defaultTickDelay(20)
                        .addDependentModifier(multiplier).build());
        base.getDefaultBaseValueModifiers().add(multiplier);
    }

    /** Changes size and health smoothly, as multiples of the usual ones. */
    static void set(LivingEntity entity, float scale, float health) {
        if (size == null) {
            return;
        }
        ease(size.getScaleData(entity), scale);
        ease(ScaleTypes.HEALTH.getScaleData(entity), health);
    }

    /** The final size compared to a human. */
    static float targetSize(LivingEntity entity) {
        float potion = size == null ? 1.0f : size.getScaleData(entity).getTargetScale();
        return ScaleTypes.BASE.getScaleData(entity).getTargetScale() * potion;
    }

    private static void ease(ScaleData data, float target) {
        if (data.getTargetScale() != target) {
            data.setTargetScale(target);
        }
    }
}
