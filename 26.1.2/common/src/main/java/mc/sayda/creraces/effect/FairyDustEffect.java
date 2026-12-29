package mc.sayda.creraces.effect;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Consumer;

/** Raises flight speed to twice that of a normal player (see PaceCompensation). Ends in water or with Soggy. */
public class FairyDustEffect extends MobEffect {
    public FairyDustEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xCD88D6);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity.isInWater() || entity.hasEffect(ModMobEffects.SOGGY)) {
            entity.removeEffect(ModMobEffects.FAIRY_DUST_EFFECT);
            return true;
        }
        compensate(entity, PaceCompensation::boostFlight);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    /** Called by LivingEntityMixin when the effect ends. */
    public static void reset(LivingEntity entity) {
        compensate(entity, PaceCompensation::resetFlight);
    }

    private static void compensate(LivingEntity entity, Consumer<LivingEntity> change) {
        if (entity.level().isClientSide()) {
            return;
        }
        try {
            change.accept(entity);
        } catch (NoClassDefFoundError pehkuiMissing) {
            // No Pehkui, so nobody is small
        } catch (Exception e) {
            CreRaces.LOGGER.debug("Could not change {}'s pace: {}", entity.getName().getString(), e.getMessage());
        }
    }
}
