package mc.sayda.creraces.engine;

import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

/** Protects one entity from an explosion, for "damage_self" in creraces:explode. */
public final class ExplosionSafety {
    private static final ThreadLocal<Entity> SPARED = new ThreadLocal<>();

    private ExplosionSafety() {
    }

    public static void spare(@Nullable Entity entity, Runnable explosion) {
        SPARED.set(entity);
        try {
            explosion.run();
        } finally {
            SPARED.remove();
        }
    }

    public static boolean isSpared(Entity entity) {
        return SPARED.get() == entity;
    }
}
