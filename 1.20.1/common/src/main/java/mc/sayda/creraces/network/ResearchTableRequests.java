package mc.sayda.creraces.network;

import mc.sayda.creraces.block.entity.ResearchTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Checks for the research table packets. */
final class ResearchTableRequests {
    /** 8 blocks squared, about vanilla's reach for containers. */
    private static final double MAX_DISTANCE_SQR = 64.0;

    private ResearchTableRequests() {
    }

    /** The research table at pos, or null if there is none or it's too far away. Doesn't load chunks. */
    @Nullable
    static ResearchTableBlockEntity table(ServerPlayer player, BlockPos pos) {
        if (!player.level().isLoaded(pos) || player.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_DISTANCE_SQR) {
            return null;
        }
        return player.level().getBlockEntity(pos) instanceof ResearchTableBlockEntity table ? table : null;
    }
}
