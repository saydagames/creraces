package mc.sayda.creraces.block;

import mc.sayda.creraces.block.entity.LevitationStoneBlockEntity;
import mc.sayda.creraces.mixin.ServerGamePacketListenerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The open shaft above a Levitation Stone. The client moves its own player (LevitationClient), the
 * server handles fall damage and fuel.
 */
public final class LevitationShaft {
    /** Step size of the height setting, in blocks. */
    public static final int HEIGHT_STEP = 8;
    public static final int MAX_HEIGHT = 128;
    // Keeps a rider bobbing at the top inside the shaft
    private static final double TOP_LEEWAY = 0.5;

    private LevitationShaft() {
    }

    /** A player's place in a shaft. {@code heightAbove} is measured from the stone to the player's feet. */
    public record Ride(BlockPos stone, boolean active, double heightAbove, int reach) {
        public boolean canRise() {
            return heightAbove < reach;
        }
    }

    /** The shaft {@code player} is in, or null. Needs an open line down to a stone in reach. */
    @Nullable
    public static Ride find(Player player) {
        Level level = player.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(player.position()).mutable();
        for (int depth = 0; depth <= MAX_HEIGHT + 1; depth++) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LevitationStoneBlock) {
                double heightAbove = player.getY() - (pos.getY() + 1);
                int reach = reach(level, pos, state);
                return heightAbove <= reach + TOP_LEEWAY
                        ? new Ride(pos.immutable(), LevitationStoneBlock.lifts(state), heightAbove, reach)
                        : null;
            }
            // A floor blocks any stone below
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                return null;
            }
            pos.move(Direction.DOWN);
        }
        return null;
    }

    /** The shaft's height in blocks: the setting, or less if something solid is in the way. */
    public static int reach(BlockGetter level, BlockPos pos, BlockState state) {
        int setting = state.getValue(LevitationStoneBlock.HEIGHT) * HEIGHT_STEP;
        BlockPos.MutableBlockPos above = pos.mutable();
        for (int open = 0; open < setting; open++) {
            above.move(Direction.UP);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                return open;
            }
        }
        return setting;
    }

    /** Protects riders from fall damage and the flying kick, and burns the stone's fuel. */
    public static void tick(ServerPlayer player) {
        if (player.getAbilities().flying || player.isSpectator() || player.isPassenger()) {
            return;
        }
        Ride ride = find(player);
        if (ride == null || !ride.active()) {
            return;
        }
        player.resetFallDistance();
        if (player.connection != null) {
            ((ServerGamePacketListenerAccessor) player.connection).creraces$setAboveGroundTickCount(0);
        }
        if (!player.onGround()
                && player.level().getBlockEntity(ride.stone()) instanceof LevitationStoneBlockEntity stone) {
            stone.ride(ride.reach());
        }
    }
}
