package mc.sayda.creraces.network;

import mc.sayda.creraces.block.entity.ResearchTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/** Checks shared by the research table packets before they act on a table. */
final class ResearchTableRequests {
    /** As far as a player can be from a container and keep its screen open. */
    private static final double MAX_DISTANCE_SQR = 64.0;

    private ResearchTableRequests() {
    }

    /**
     * The research table at pos, or null if there is none or the player is too far away to be using
     * it. Positions in unloaded chunks are refused before they are looked at, so a crafted packet
     * can't make the server load chunks.
     */
    @Nullable
    static ResearchTableBlockEntity table(ServerPlayer player, BlockPos pos) {
        if (!player.level().isLoaded(pos) || pos.distToCenterSqr(player.position()) > MAX_DISTANCE_SQR) {
            return null;
        }
        return player.level().getBlockEntity(pos) instanceof ResearchTableBlockEntity table ? table : null;
    }
}
