package mc.sayda.creraces.effect;

import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Stuns and blinds the target. */
public class AsleepEffect extends MobEffect {
    private static final int REFRESH_INTERVAL = 10;

    public AsleepEffect() {
        super(MobEffectCategory.HARMFUL, 0x3B3A6B);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % REFRESH_INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        EffectQueue.addLater(entity,
                new MobEffectInstance(ModMobEffects.STUNNED, REFRESH_INTERVAL + 2, 0, false, false));
        EffectQueue.addLater(entity,
                new MobEffectInstance(MobEffects.BLINDNESS, REFRESH_INTERVAL + 30, 0, false, false));
        return true;
    }
}
