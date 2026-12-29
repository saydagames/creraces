package mc.sayda.creraces.client.waypoint;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Adds the nearest torii gate when a kitsune enters the spirit realm, by bell or taken along by someone else. */
public final class WaypointDiscovery {
    private static final double DISCOVERY_RADIUS = 8.0;

    private static boolean wasInSpiritRealm = false;

    private WaypointDiscovery() {
    }

    public static void tick(Player player) {
        boolean isInSpiritRealm = DataUtils.getVariables(player)
                .map(IPlayerVariables::isInSpiritRealm)
                .orElse(false);
        if (isInSpiritRealm && !wasInSpiritRealm && RaceUtils.isKitsune(player)) {
            scanForGate(player);
        }
        wasInSpiritRealm = isInSpiritRealm;
    }

    private static void scanForGate(Player player) {
        Level level = player.level();
        BlockPos origin = player.blockPosition();
        int r = (int) DISCOVERY_RADIUS;
        BlockPos nearest = null;
        double nearestDistSq = DISCOVERY_RADIUS * DISCOVERY_RADIUS;

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r, r))) {
            if (level.getBlockState(pos).is(ModBlocks.TORII_BELL.get())) {
                double distSq = pos.distSqr(origin);
                if (distSq <= nearestDistSq) {
                    nearestDistSq = distSq;
                    nearest = pos.immutable();
                }
            }
        }

        if (nearest != null) {
            WaypointStore.get().discoverIfNew(level.dimension().identifier().toString(), nearest);
        }
    }
}
