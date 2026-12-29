package mc.sayda.creraces.engine;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * Vanilla ignores hits without damage, like snowballs. Traits such as damage_multiplier with "add"
 * can change that, so they run before vanilla's check, and this stops them from running twice.
 */
public final class TakenDamage {
    private record Hit(Player player, DamageSource source) {
    }

    private static final ThreadLocal<Hit> CHANGED = new ThreadLocal<>();

    private TakenDamage() {
    }

    /** Runs the traits early if the hit would be ignored. */
    public static float beforeZeroCheck(Player player, DamageSource source, float amount) {
        if (amount != 0 || player.level().isClientSide()) {
            return amount;
        }
        float changed = TraitDispatch.runFloatChain("modifyDamageTaken", player, amount,
                (trait, value) -> trait.modifyDamageTaken(player, source, value));
        if (changed > 0) {
            CHANGED.set(new Hit(player, source));
        }
        return changed;
    }

    /** Whether the traits already ran for this hit. Clears it as well. */
    public static boolean alreadyChanged(Player player, DamageSource source) {
        Hit hit = CHANGED.get();
        CHANGED.remove();
        return hit != null && hit.player() == player && hit.source() == source;
    }
}
