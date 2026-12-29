package mc.sayda.creraces.effect;

import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nonnull;

/** Damages every second in water. Scales with the source's Ability Power. */
public class BoilingEffect extends MobEffect implements SourceTrackedEffect {
    private static final float BASE_DAMAGE = 1.0f;

    public BoilingEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF4500);
    }

    @Override
    public boolean applyEffectTick(@Nonnull ServerLevel level, @Nonnull LivingEntity entity, int amplifier) {
        if (!entity.isInWater())
            return true;

        Entity source = SourcedEffectDamage.findSource(entity);
        float damage = BASE_DAMAGE
                + (float) (SourcedEffectDamage.abilityPowerOf(source) * CreRacesConfig.BOILING_SCALING.get());
        SourcedEffectDamage.hurt(entity, "boiling", source, damage);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
