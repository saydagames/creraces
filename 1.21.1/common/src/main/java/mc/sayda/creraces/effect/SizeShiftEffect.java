package mc.sayda.creraces.effect;

import dev.architectury.platform.Platform;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shrinking and Enlargement. Level I halves or doubles the size. Level II does it twice and also
 * scales health. Does nothing without Pehkui.
 */
public class SizeShiftEffect extends MobEffect {
    // Applies the size again after a relog
    private static final int RECHECK_TICKS = 10;
    private static final boolean PEHKUI = Platform.isModLoaded("pehkui");
    private final float step;

    /** {@code step} is the size per level, 0.5 or 2. */
    public SizeShiftEffect(float step, int color) {
        super(MobEffectCategory.NEUTRAL, color);
        this.step = step;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        resize(entity, amplifier);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % RECHECK_TICKS == 0;
    }

    private void resize(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide()) {
            return;
        }
        // Nothing more past level II, even with commands
        int level = Math.min(amplifier, 1) + 1;
        float scale = (float) Math.pow(step, level);
        apply(entity, scale, level >= 2 ? scale : 1.0f);
    }

    /**
     * Whether these effects bring the entity to {@code size}, compared to a human and rounded to
     * the nearest doubling. Shrinking II makes a human Mini (1:4), Enlargement I makes one Large.
     */
    public static boolean shiftedTo(LivingEntity entity, float size) {
        boolean shifted = entity.hasEffect(ModMobEffects.SHRINKING) || entity.hasEffect(ModMobEffects.ENLARGEMENT);
        if (!PEHKUI || !shifted) {
            return false;
        }
        return Math.round(doublings(SizeShiftScale.targetSize(entity))) == Math.round(doublings(size));
    }

    private static double doublings(float size) {
        return Math.log(size) / Math.log(2.0);
    }

    /** Restores size and health. Called by LivingEntityMixin when the effect ends. */
    public static void reset(LivingEntity entity) {
        if (!entity.level().isClientSide()) {
            apply(entity, 1.0f, 1.0f);
        }
    }

    private static void apply(LivingEntity entity, float scale, float health) {
        try {
            SizeShiftScale.set(entity, scale, health);
        } catch (NoClassDefFoundError pehkuiMissing) {
            // Does nothing without Pehkui
        } catch (Exception e) {
            CreRaces.LOGGER.debug("Could not change {}'s size: {}", entity.getName().getString(), e.getMessage());
        }
    }
}
