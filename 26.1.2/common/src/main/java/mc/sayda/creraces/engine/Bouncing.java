package mc.sayda.creraces.engine;

import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import virtuoel.pehkui.util.ScaleUtils;

import javax.annotation.Nullable;

/**
 * Landing like on a slime block, for races with the creraces:bouncy passive and their bodies.
 * Sneaking lands normally.
 */
public final class Bouncing {
    private Bouncing() {
    }

    public static boolean isBouncy(Entity entity) {
        Player player = passivesOf(entity);
        return player != null && !entity.isSuppressingBounce() && RacePassives.of(player).bouncy();
    }

    /** The least fall comes from the race and scales with the entity's height, so bounces die down. */
    public static boolean bouncesAfter(Entity entity, double fallen) {
        Player player = passivesOf(entity);
        return player != null
                && fallen >= RacePassives.of(player).bounceFall() * ScaleUtils.getBoundingBoxHeightScale(entity);
    }

    /** The player itself, or the owner of a body. */
    @Nullable
    private static Player passivesOf(Entity entity) {
        return entity instanceof Player self ? self
                : entity instanceof BodyEntity body ? body.owner() : null;
    }
}
