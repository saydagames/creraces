package mc.sayda.creraces.engine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Stands other values in for some of a player's states and customizations while something is
 * worked out, so a body can ask its owner's race what it makes of the body's own. Only "state:"
 * lookups, customization conditions and customization tints on that player see the stand-ins,
 * and only inside {@link #with}. An empty customization stands in for none.
 */
public final class CarriedStates {
    private record StandIn(Player player, Map<ResourceLocation, Double> states, Map<String, String> customizations) {
    }

    private static final ThreadLocal<StandIn> CURRENT = new ThreadLocal<>();

    private CarriedStates() {
    }

    public static <T> T with(Player player, Map<ResourceLocation, Double> states, Map<String, String> customizations,
            Supplier<T> work) {
        StandIn previous = CURRENT.get();
        CURRENT.set(new StandIn(player, states, customizations));
        try {
            return work.get();
        } finally {
            if (previous != null) {
                CURRENT.set(previous);
            } else {
                CURRENT.remove();
            }
        }
    }

    /** The value standing in for the subject's state, or null to read the real one. */
    @Nullable
    public static Double get(Entity subject, ResourceLocation id) {
        StandIn standIn = CURRENT.get();
        return standIn != null && standIn.player() == subject ? standIn.states().get(id) : null;
    }

    /** The value standing in for the subject's customization, or null to read the real one. */
    @Nullable
    public static String customization(Entity subject, String key) {
        StandIn standIn = CURRENT.get();
        return standIn != null && standIn.player() == subject ? standIn.customizations().get(key) : null;
    }

    /** Every customization standing in for the subject's; empty when there is no stand-in. */
    public static Map<String, String> customizations(Entity subject) {
        StandIn standIn = CURRENT.get();
        return standIn != null && standIn.player() == subject ? standIn.customizations() : Map.of();
    }
}
