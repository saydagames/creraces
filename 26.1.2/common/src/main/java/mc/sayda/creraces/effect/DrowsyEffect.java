package mc.sayda.creraces.effect;

import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Slows the target, then puts it to sleep when it runs out. */
public class DrowsyEffect extends MobEffect {
    /** In ticks. */
    public static final int SLEEP_TICKS = 60;

    public DrowsyEffect() {
        super(MobEffectCategory.HARMFUL, 0x8C7BB8);
    }

    /** Only on the last tick. */
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration == 1;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        EffectQueue.addLater(entity, new MobEffectInstance(ModMobEffects.ASLEEP, SLEEP_TICKS, 0, false, true));
        return true;
    }
}
