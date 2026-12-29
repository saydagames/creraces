package mc.sayda.creraces.race;

import mc.sayda.creraces.util.IPhasingPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * creraces:phasing, for walking through blocks. Based on Origins' phasing power. Those blocks also
 * don't slow down or suffocate the player. Runs on both sides with the synced passives.
 */
public final class BlockPhasing {
    private BlockPhasing() {
    }

    /** Null if the player can't phase right now. */
    @Nullable
    public static Race.Phasing of(Player player) {
        return ((IPhasingPlayer) player).creraces$phasing();
    }

    /** Whether the player can phase through this kind of block. */
    public static boolean phases(Player player, BlockState state) {
        Race.Phasing phasing = of(player);
        return phasing != null && phasing.canPhase(state);
    }

    /** False for a block the player stands on, until they phase down. */
    public static boolean passesThrough(Player player, BlockState state, BlockPos pos, VoxelShape shape) {
        Race.Phasing phasing = of(player);
        if (phasing == null || !phasing.canPhase(state)) {
            return false;
        }
        return !isAbove(player, pos, shape) || phasing.phasesDown(player);
    }

    /** On the ground, up to half a block inside still counts as above, to not sink in while walking. */
    private static boolean isAbove(Player player, BlockPos pos, VoxelShape shape) {
        double margin = player.onGround() ? 8.05 / 16.0 : 0.0015;
        return player.getY() > pos.getY() + shape.max(Direction.Axis.Y) - margin;
    }

    /** Vanilla's isInWall without the blocks the player phases through. */
    public static boolean isInSolidWall(Player player, Race.Phasing phasing) {
        float width = player.getBbWidth() * 0.8F;
        AABB eyes = AABB.ofSize(player.getEyePosition(), width, 1.0E-6, width);
        Level level = player.level();
        return BlockPos.betweenClosedStream(eyes).anyMatch(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || phasing.canPhase(state) || !state.isSuffocating(level, pos)) {
                return false;
            }
            VoxelShape shape = state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ());
            return Shapes.joinIsNotEmpty(shape, Shapes.create(eyes), BooleanOp.AND);
        });
    }
}
