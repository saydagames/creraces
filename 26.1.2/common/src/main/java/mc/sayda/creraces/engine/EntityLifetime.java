package mc.sayda.creraces.engine;

import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Removes summoned entities after their lifetime. The end time is in their persistent data, so it
 * works across restarts. Called by EntityMixin once a second.
 */
@SuppressWarnings("null")
public final class EntityLifetime {
    private static final String EXPIRES_AT = "creraces:expires_at";

    private EntityLifetime() {
    }

    public static void expireAfter(Entity entity, int ticks) {
        if (entity instanceof IPersistentDataAccessor accessor) {
            accessor.creraces$getPersistentData().putLong(EXPIRES_AT, entity.level().getGameTime() + ticks);
        }
    }

    public static void tick(Entity entity, CompoundTag persistentData) {
        if (!persistentData.contains(EXPIRES_AT)
                || entity.level().getGameTime() < persistentData.getLongOr(EXPIRES_AT, 0L)) {
            return;
        }
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY(0.5), entity.getZ(), 8,
                    entity.getBbWidth() / 2, entity.getBbHeight() / 2, entity.getBbWidth() / 2, 0.02);
        }
        entity.discard();
    }
}
