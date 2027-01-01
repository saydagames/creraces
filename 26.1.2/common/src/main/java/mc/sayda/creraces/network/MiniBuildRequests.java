package mc.sayda.creraces.network;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.util.BlockProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Checks for the mini block packets. */
final class MiniBuildRequests {
    private MiniBuildRequests() {
    }

    /**
     * Whether the player can edit this slot: mini build is on and allowed, they can build there and
     * it's in reach. The client checks this too, but packets can be faked.
     */
    static boolean canTarget(ServerPlayer player, BlockPos hostPos, int slotX, int slotY, int slotZ,
            String packetName) {
        if (!CreRacesConfig.MINI_BUILD_ENABLED.get() || !DataUtils.canInteractWithMiniBuild(player)
                || !player.mayBuild() || Possession.isPossessed(player)
                || !DataUtils.getVariables(player).map(IPlayerVariables::isMiniBuild).orElse(false)
                || CreRacesConfig.MINI_BUILD_DIMENSION_BLACKLIST.get()
                        .contains(player.level().dimension().identifier().toString())) {
            return false;
        }
        double reachSq = CreRacesConfig.MINI_CRAFTING_DISTANCE_SQR.get();
        if (player.distanceToSqr(hostPos.getX() + 0.5, hostPos.getY() + 0.5, hostPos.getZ() + 0.5) > reachSq) {
            CreRaces.LOGGER.warn("{}: rejected, player {} is too far from the mini block at {}",
                    packetName, player.getName().getString(), hostPos);
            return false;
        }
        // Spawn protection, FTB Chunks claims and the world border. The client may already show the change
        BlockProtection protection = new BlockProtection(player);
        if (!protection.allows(hostPos)) {
            protection.tellIfRefused();
            sendSpot(player, hostPos);
            return false;
        }
        return isInGrid(slotX) && isInGrid(slotY) && isInGrid(slotZ);
    }

    static boolean isInGrid(int slot) {
        return slot >= 0 && slot < MiniBlockEntity.SIZE;
    }

    /** Sends the actual block and its slots to the player. */
    static void sendSpot(ServerPlayer player, BlockPos hostPos) {
        Level level = player.level();
        if (!level.hasChunkAt(hostPos)) {
            return;
        }
        player.connection.send(new ClientboundBlockUpdatePacket(level, hostPos));
        if (level.getBlockEntity(hostPos) instanceof MiniBlockEntity mini) {
            player.connection.send(mini.getUpdatePacket());
        }
    }
}
