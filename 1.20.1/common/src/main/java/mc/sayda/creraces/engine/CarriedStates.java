package mc.sayda.creraces.engine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Temporarily replaces some of a player's states and customizations. BodyManager uses this to
 * evaluate the owner's race with a body's values. Only works inside {@link #with}. An empty
 * customization means none.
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

    /** Null if it isn't replaced. */
    @Nullable
    public static Double get(Entity subject, ResourceLocation id) {
        StandIn standIn = CURRENT.get();
        return standIn != null && standIn.player() == subject ? standIn.states().get(id) : null;
    }

    /** Null if it isn't replaced. */
    @Nullable
    public static String customization(Entity subject, String key) {
        StandIn standIn = CURRENT.get();
        return standIn != null && standIn.player() == subject ? standIn.customizations().get(key) : null;
    }

    /** Empty if nothing is replaced. */
    public static Map<String, String> customizations(Entity subject) {
        StandIn standIn = CURRENT.get();
        return standIn != null && standIn.player() == subject ? standIn.customizations() : Map.of();
    }
}
