package mc.sayda.creraces.block;

import mc.sayda.creraces.util.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Set;

/** The way out of the fairy realm. Goes to the saved return point, or to the player's spawn. */
public class TreeGatewayBlock extends Block {

    public TreeGatewayBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && !ReturnPoint.sendBack(serverPlayer)) {
            sendToRespawnPoint(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    /** Bed or respawn anchor, otherwise the world spawn. */
    private static void sendToRespawnPoint(ServerPlayer player) {
        if (player.getRespawnConfig() != null) {
            TeleportTransition transition =
                    player.findRespawnPositionAndUseSpawnBlock(true, TeleportTransition.DO_NOTHING);
            if (!transition.missingRespawnBlock()) {
                player.teleport(transition);
                return;
            }
        }

        ServerLevel spawnLevel = player.level().getServer().findRespawnDimension();
        BlockPos spawn = spawnLevel.getRespawnData().pos();
        player.teleportTo(spawnLevel, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(),
                player.getYRot(), player.getXRot(), true);
    }
}
