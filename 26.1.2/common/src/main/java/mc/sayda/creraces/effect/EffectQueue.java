package mc.sayda.creraces.effect;

import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Adds an effect from another effect's tick. The effect list can't change while it ticks, so this
 * waits for the server's next task.
 */
public final class EffectQueue {
    private EffectQueue() {
    }

    public static void addLater(LivingEntity entity, MobEffectInstance instance) {
        if (entity.level() instanceof ServerLevel level) {
            var server = level.getServer();
            server.schedule(new TickTask(server.getTickCount(), () -> {
                if (entity.isAlive()) {
                    entity.addEffect(instance);
                }
            }));
        }
    }
}
