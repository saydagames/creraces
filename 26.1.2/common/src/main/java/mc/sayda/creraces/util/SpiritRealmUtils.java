package mc.sayda.creraces.util;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.network.BoundaryHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Entering and leaving the spirit realm. */
public final class SpiritRealmUtils {

    private SpiritRealmUtils() {
    }

    /**
     * Also syncs who can see the player. The return point is only set when entering. Returns
     * whether anything changed.
     */
    public static boolean setInSpiritRealm(Player player, boolean next) {
        return DataUtils.getVariables(player).map(vars -> {
            if (vars.isInSpiritRealm() == next) {
                return false;
            }
            if (next) {
                vars.setReturnX(player.getX());
                vars.setReturnY(player.getY());
                vars.setReturnZ(player.getZ());
                vars.setReturnDim(player.level().dimension().identifier().toString());
            }
            vars.setInSpiritRealm(next);
            BoundaryHandler.resyncForAllTrackers(player);
            BoundaryHandler.resyncVariables(player, player);
            return true;
        }).orElse(false);
    }

    /** Moves all other players in the radius as well. */
    public static void applyToNearby(Player origin, double radius, boolean next) {
        if (radius <= 0) {
            return;
        }
        AABB area = origin.getBoundingBox().inflate(radius);
        for (Player nearby : origin.level().getEntitiesOfClass(Player.class, area)) {
            if (nearby != origin) {
                setInSpiritRealm(nearby, next);
            }
        }
    }
}
