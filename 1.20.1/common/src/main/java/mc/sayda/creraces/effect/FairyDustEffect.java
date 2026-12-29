package mc.sayda.creraces.effect;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

import java.util.function.Consumer;

/** Raises flight speed to twice that of a normal player (see PaceCompensation). Ends in water or with Soggy. */
public class FairyDustEffect extends MobEffect {
    public FairyDustEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xCD88D6);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isInWater() || entity.hasEffect(ModMobEffects.SOGGY.get())) {
            entity.removeEffect(ModMobEffects.FAIRY_DUST_EFFECT.get());
            return;
        }
        compensate(entity, PaceCompensation::boostFlight);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributeMap, int amplifier) {
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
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
