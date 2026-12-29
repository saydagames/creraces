package mc.sayda.creraces.client.render;

import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/**
 * Draws mini blocks with the chunk while mini light is off, which is faster. SlotHolderRenderer bakes the mesh on
 * the main thread and still draws block entities and cracks. A loader-specific MiniBlockModel hands the mesh to
 * the chunk.
 * <p>With mini light on this would be too bright: the chunk never lights a quad darker than the real light at its
 * mini block.
 */
public final class MiniChunkMesh {
    // Read by the chunk builder
    private static volatile boolean active;

    private MiniChunkMesh() {
    }

    /** Whether the chunk draws mini blocks now. */
    public static boolean active() {
        return active;
    }

    /** Whether the chunk draws this holder's mesh. */
    public static boolean draws(SlotHolderEntity holder) {
        return active && holder.kind() == SlotView.Kind.MINI;
    }

    /** Each loader replaces this block's model. */
    public static boolean isPlaceholder(BlockState state) {
        return state.is(ModBlocks.MINI_BLOCK.get());
    }

    /** The mesh of the mini block at {@code pos} by layer, or nothing. */
    public static Map<ChunkSectionLayer, List<SlotQuad>> meshAt(BlockAndTintGetter view, BlockPos pos) {
        if (!active || !(view.getBlockEntity(pos) instanceof MiniBlockEntity mini)) {
            return Map.of();
        }
        return SlotHolderRenderer.chunkMesh(mini);
    }

    /** Moves mini blocks between the chunk and their renderer when mini light is turned off or on. */
    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null) {
            return;
        }
        boolean chunkDraws = !SlotView.miniLightOn(minecraft.level);
        if (chunkDraws != active) {
            active = chunkDraws;
            minecraft.levelRenderer.allChanged();
        }
    }
}
