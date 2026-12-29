package mc.sayda.creraces.client;

import mc.sayda.creraces.race.BlockPhasing;
import mc.sayda.creraces.race.Race;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Clears the view of a creraces:phasing race inside a block. With view_distance it gets black fog
 * instead of the block texture.
 */
public final class PhasingView {
    private PhasingView() {
    }

    public static boolean insidePhasedBlock(@Nullable Entity camera) {
        return phasingInside(camera) != null;
    }

    /** 0 leaves the view alone. */
    public static float fogDistance(@Nullable Entity camera) {
        Race.Phasing phasing = phasingInside(camera);
        return phasing != null ? (float) Math.max(0, phasing.viewDistance()) : 0;
    }

    @Nullable
    private static Race.Phasing phasingInside(@Nullable Entity camera) {
        if (!(camera instanceof Player player) || player.noPhysics) {
            return null;
        }
        Race.Phasing phasing = BlockPhasing.of(player);
        if (phasing == null) {
            return null;
        }
        BlockState inView = viewBlockingState(player);
        return inView != null && phasing.canPhase(inView) ? phasing : null;
    }

    /** Same search as in vanilla's ScreenEffectRenderer, which NeoForge patches to throw if there is no block. */
    @Nullable
    private static BlockState viewBlockingState(Player player) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int corner = 0; corner < 8; corner++) {
            double x = player.getX() + ((corner % 2) - 0.5F) * player.getBbWidth() * 0.8F;
            double y = player.getEyeY() + (((corner >> 1) % 2) - 0.5F) * 0.1F;
            double z = player.getZ() + (((corner >> 2) % 2) - 0.5F) * player.getBbWidth() * 0.8F;
            pos.set(x, y, z);
            BlockState state = player.level().getBlockState(pos);
            if (state.getRenderShape() != RenderShape.INVISIBLE && state.isViewBlocking(player.level(), pos)) {
                return state;
            }
        }
        return null;
    }
}
