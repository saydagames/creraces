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
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The way out of the fairy realm. Goes to the saved return point, or to the player's spawn. */
public class TreeGatewayBlock extends Block {

    public TreeGatewayBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && !ReturnPoint.sendBack(serverPlayer)) {
            sendToRespawnPoint(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Bed or respawn anchor, otherwise the overworld spawn. */
    private static void sendToRespawnPoint(ServerPlayer player) {
        if (player.getRespawnPosition() != null) {
            DimensionTransition transition = player.findRespawnPositionAndUseSpawnBlock(false,
                    DimensionTransition.DO_NOTHING);
            if (!transition.missingRespawnBlock()) {
                Vec3 v = transition.pos();
                player.teleportTo(transition.newLevel(), v.x, v.y, v.z, transition.yRot(), transition.xRot());
                return;
            }
        }

        ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                    player.getYRot(), player.getXRot());
        }
    }
}
