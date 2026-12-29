package mc.sayda.creraces.engine;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Who an ability's actions act from: the caster, or a clone that repeats their ability. "self",
 * positions and aim then use the clone, while stats, teams and ownership stay with the player.
 * ActionRegistry skips actions that need the real player.
 */
public final class CastSource {
    private static final ThreadLocal<Replay> CURRENT = new ThreadLocal<>();

    /** A clone repeating a cast, with its damage multiplier. */
    public record Replay(LivingEntity source, double damageMultiplier) {
    }

    private CastSource() {
    }

    @Nullable
    public static Replay current() {
        return CURRENT.get();
    }

    public static boolean isReplay() {
        return CURRENT.get() != null;
    }

    /** The clone repeating the cast, or the caster. */
    public static LivingEntity self(Player caster) {
        Replay replay = CURRENT.get();
        return replay != null ? replay.source() : caster;
    }

    /** 1 outside of a replay. */
    public static double damageMultiplier() {
        Replay replay = CURRENT.get();
        return replay != null ? replay.damageMultiplier() : 1.0;
    }

    /** Runs {@code body} as part of {@code replay}, null for none. */
    public static void run(@Nullable Replay replay, Runnable body) {
        Replay previous = CURRENT.get();
        CURRENT.set(replay);
        try {
            body.run();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }
}
