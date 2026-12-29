package mc.sayda.creraces.engine;

import mc.sayda.creraces.CreRaces;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleModifier;
import virtuoel.pehkui.api.ScaleRegistries;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;
import virtuoel.pehkui.api.TypedScaleModifier;

/**
 * Gives a spirit the reach of the body it possesses. Pehkui scales reach with size, so a scale type
 * of our own makes up the difference.
 * <p>Only use this with Pehkui installed.
 */
public final class PossessionReach {
    private static ScaleType borrowed;

    private PossessionReach() {
    }

    public static void register() {
        ScaleType[] type = new ScaleType[1];
        ScaleModifier multiplier = ScaleRegistries.register(ScaleRegistries.SCALE_MODIFIERS,
                CreRaces.id("possession_reach_multiplier"), new TypedScaleModifier(() -> type[0]));
        type[0] = ScaleRegistries.register(ScaleRegistries.SCALE_TYPES, CreRaces.id("possession_reach"),
                ScaleType.Builder.create().defaultTickDelay(0).addDependentModifier(multiplier).build());
        ScaleTypes.BLOCK_REACH.getDefaultBaseValueModifiers().add(multiplier);
        ScaleTypes.ENTITY_REACH.getDefaultBaseValueModifiers().add(multiplier);
        borrowed = type[0];
    }

    static void borrow(Player spirit, LivingEntity body) {
        if (borrowed == null) {
            return;
        }
        // Without our own multiplier
        float multiplier = borrowed.getScaleData(spirit).getScale();
        float spiritReach = multiplier > 0
                ? ScaleTypes.ENTITY_REACH.getScaleData(spirit).getScale() / multiplier : 1.0f;
        float bodyReach = ScaleTypes.ENTITY_REACH.getScaleData(body).getScale();
        set(spirit, spiritReach > 0 ? bodyReach / spiritReach : 1.0f);
    }

    /** Restores the spirit's own reach. */
    static void giveBack(Player spirit) {
        if (borrowed != null) {
            set(spirit, 1.0f);
        }
    }

    private static void set(Player spirit, float value) {
        ScaleData data = borrowed.getScaleData(spirit);
        // Avoid syncing tiny differences
        if (Math.abs(data.getBaseScale() - value) > 1.0E-4f
                || Math.abs(data.getTargetScale() - value) > 1.0E-4f) {
            data.setScale(value);
            data.setTargetScale(value);
        }
    }
}
