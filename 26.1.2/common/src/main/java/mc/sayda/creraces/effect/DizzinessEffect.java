package mc.sayda.creraces.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Makes the entity stagger around randomly. */
public class DizzinessEffect extends MobEffect {
    public DizzinessEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        double randomX = (Math.random() - Math.random()) / 6.0;
        double randomZ = (Math.random() - Math.random()) / 6.0;

        Vec3 currentMovement = entity.getDeltaMovement();
        entity.setDeltaMovement(randomX, currentMovement.y, randomZ);
        entity.hurtMarked = true; // sync to the client
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
