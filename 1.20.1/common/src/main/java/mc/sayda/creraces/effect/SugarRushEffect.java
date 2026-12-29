package mc.sayda.creraces.effect;

import mc.sayda.creraces.CreRaces;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

import java.util.function.Consumer;

/** Makes small players walk and jump at a normal pace, see PaceCompensation. */
public class SugarRushEffect extends MobEffect {
    public SugarRushEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF4E9F0);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        compensate(entity, PaceCompensation::normalWalk);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributeMap, int amplifier) {
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
        compensate(entity, PaceCompensation::resetWalk);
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
