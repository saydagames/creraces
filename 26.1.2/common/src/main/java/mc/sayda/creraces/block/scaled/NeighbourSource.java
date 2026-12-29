package mc.sayda.creraces.block.scaled;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.redstone.Orientation;

import javax.annotation.Nullable;

/**
 * Remembers which block caused a neighbour update. Vanilla doesn't say, but mini and large blocks
 * need it to know which side to update. Set by NeighbourSourceMixin.
 */
public final class NeighbourSource {
    @Nullable
    private static BlockPos updating;

    private NeighbourSource() {
    }

    /** Null when the update is over. */
    public static void set(@Nullable BlockPos source) {
        updating = source;
    }

    /** The block that updated {@code pos}, or null if unknown, as with repeaters and observers. */
    @Nullable
    public static BlockPos of(BlockPos pos, @Nullable Orientation orientation) {
        if (updating != null && updating.distManhattan(pos) == 1) {
            return updating;
        }
        return orientation != null ? pos.relative(orientation.getFront().getOpposite()) : null;
    }
}
