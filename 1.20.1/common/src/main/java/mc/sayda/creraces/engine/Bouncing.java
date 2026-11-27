package mc.sayda.creraces.engine;

import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import virtuoel.pehkui.util.ScaleUtils;

import javax.annotation.Nullable;

/**
 * Who lands as if on a slime block (the creraces:bouncy passive), and from how high. A player is
 * bouncy through their race's passives and a body through its owner's. Sneaking lands normally,
 * as it does on a slime block.
 */
public final class Bouncing {
    private Bouncing() {
    }

    public static boolean isBouncy(Entity entity) {
        Player player = passivesOf(entity);
        return player != null && !entity.isSuppressingBounce() && RacePassives.of(player).bouncy();
    }

    /**
     * Whether landing after falling this far bounces. The race sets the least fall, which grows and
     * shrinks with the entity's height; a shorter fall lands normally, so bounces die down.
     */
    public static boolean bouncesAfter(Entity entity, float fallen) {
        Player player = passivesOf(entity);
        return player != null
                && fallen >= RacePassives.of(player).bounceFall() * ScaleUtils.getBoundingBoxHeightScale(entity);
    }

    /** The player whose passives the entity lands with: a player's own, a body's owner's. */
    @Nullable
    private static Player passivesOf(Entity entity) {
        return entity instanceof Player self ? self
                : entity instanceof BodyEntity body ? body.owner() : null;
    }
}
