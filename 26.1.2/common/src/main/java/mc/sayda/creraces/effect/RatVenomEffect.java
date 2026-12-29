package mc.sayda.creraces.effect;

import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nonnull;

/** Damages every half second. The amplifier adds to the config's scaling. */
public class RatVenomEffect extends MobEffect implements SourceTrackedEffect {
    private static final float BASE_DAMAGE = 0.2f;

    public RatVenomEffect() {
        super(MobEffectCategory.HARMFUL, 0x55FF55);
    }

    @Override
    public boolean applyEffectTick(@Nonnull ServerLevel level, @Nonnull LivingEntity entity, int amplifier) {
        float scaling = CreRacesConfig.RAT_VENOM_SCALING.get().floatValue();
        SourcedEffectDamage.hurt(entity, "ratvenom", SourcedEffectDamage.findSource(entity),
                BASE_DAMAGE + amplifier * scaling);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }
}
