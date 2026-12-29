package mc.sayda.creraces.race;

import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.MiniBlock;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Large Mine: with the large_mine flag, mining a block breaks its whole 2×2×2 cell of the Large
 * Build grid (see LargeBuild). It takes as long as the cell's hardest block. The other blocks are
 * broken one by one like the player would, for claims, durability and drops.
 * <p>Skips air, fluids, blocks the player can't mine, and mini and large blocks. Mining one of
 * those only breaks that block.
 */
public final class LargeMining {
    // To not start another cell from inside one
    private static final ThreadLocal<Boolean> IN_CELL = ThreadLocal.withInitial(() -> false);

    private LargeMining() {
    }

    /** Whether this mines the whole cell. */
    public static boolean applies(Player player, BlockGetter level, BlockPos pos) {
        return !IN_CELL.get() && !SlotView.isVirtual(pos)
                && DataUtils.getVariables(player).map(IPlayerVariables::isLargeMine).orElse(false)
                && joins(level, pos, level.getBlockState(pos));
    }

    /** The mining progress of the cell's slowest block. */
    public static float slowest(Player player, BlockGetter level, BlockPos pos, float progress) {
        if (!applies(player, level, pos)) {
            return progress;
        }
        IN_CELL.set(true);
        try {
            float slowest = progress;
            for (BlockPos part : LargeBuild.parts(LargeBuild.cornerOf(pos))) {
                BlockState state = level.getBlockState(part);
                if (part.equals(pos) || !joins(level, part, state)) {
                    continue;
                }
                float own = state.getDestroyProgress(player, level, part);
                if (own > 0) {
                    slowest = Math.min(slowest, own);
                }
            }
            return slowest;
        } finally {
            IN_CELL.set(false);
        }
    }

    /**
     * Breaks the other blocks of the cell. {@code tool} is what was in the main hand when mining
     * started, null for nothing. Stops when it breaks.
     */
    public static void breakRest(ServerPlayer player, ServerLevel level, BlockPos pos, @Nullable ItemStack tool) {
        IN_CELL.set(true);
        try {
            for (BlockPos part : LargeBuild.parts(LargeBuild.cornerOf(pos))) {
                if (tool != null && tool.isEmpty()) {
                    break;
                }
                BlockState state = level.getBlockState(part);
                // Only checked for the mined block so far
                if (part.equals(pos) || !level.mayInteract(player, part) || !joins(level, part, state)
                        || state.getDestroyProgress(player, level, part) <= 0 || !player.gameMode.destroyBlock(part)) {
                    continue;
                }
                // Vanilla only shows the player's own break on their client
                player.connection.send(new ClientboundLevelEventPacket(LevelEvent.PARTICLES_DESTROY_BLOCK, part,
                        Block.getId(state), false));
            }
        } finally {
            IN_CELL.set(false);
        }
    }

    private static boolean joins(BlockGetter level, BlockPos pos, BlockState state) {
        return !state.isAir() && !state.liquid() && state.getDestroySpeed(level, pos) >= 0
                && !(state.getBlock() instanceof MiniBlock) && !(state.getBlock() instanceof LargeBlock);
    }
}
