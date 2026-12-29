package mc.sayda.creraces.engine;

import com.google.common.collect.MapMaker;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/** How charged a player's swing was. Vanilla resets the attack meter before on_hit runs, so this remembers it. */
public final class AttackCharge {
    /** Weak keys compare by identity, which keeps client and server players apart in singleplayer. */
    private static final Map<Player, Swing> LAST_SWING = new MapMaker().weakKeys().makeMap();

    private record Swing(long tick, float charge) {
    }

    private AttackCharge() {
    }

    /** Called before vanilla resets the meter. */
    public static void remember(Player player) {
        LAST_SWING.put(player, new Swing(player.level().getGameTime(), player.getAttackStrengthScale(0.5f)));
    }

    /** The charge of this tick's swing, or the current attack meter. */
    public static float of(Player player) {
        Swing swing = LAST_SWING.get(player);
        return swing != null && swing.tick() == player.level().getGameTime()
                ? swing.charge()
                : player.getAttackStrengthScale(0.5f);
    }
}
