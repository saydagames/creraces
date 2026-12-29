package mc.sayda.creraces.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nonnull;

/** Hurts attackers, through LivingEntityMixin. */
public class ThornsEffect extends MobEffect {

    public ThornsEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x006400);
    }

    /** 25% of the damage taken per level. */
    public static float retaliationDamage(float damageTaken, int amplifier) {
        return damageTaken * 0.25f * (1 + amplifier);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 8 == 0;
    }

    @Override
    public boolean applyEffectTick(@Nonnull LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel serverLevel)) return true;
        double x = entity.getX();
        double y = entity.getY() + entity.getBbHeight() * 0.5;
        double z = entity.getZ();

        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 3, 1.0, 1.2, 1.0, 0.02);
        serverLevel.sendParticles(ParticleTypes.COMPOSTER, x, entity.getY(), z, 2, 0.7, 0.35, 0.7, 0.01);
        serverLevel.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, x, y + 0.4, z, 4, 0.9, 0.8, 0.9, 0.01);
        return true;
    }
}
