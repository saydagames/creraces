package mc.sayda.creraces.client.render;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;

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

    /** Each loader replaces this model. */
    public static boolean isPlaceholderModel(ResourceLocation model) {
        return model instanceof ModelResourceLocation stateModel && stateModel.getNamespace().equals(CreRaces.MODID)
                && stateModel.getPath().equals("mini_block");
    }

    /** The mesh of the mini block at {@code pos} by chunk layer, or nothing. */
    public static Map<RenderType, List<BakedQuad>> meshAt(BlockAndTintGetter view, BlockPos pos) {
        // Only vanilla's mining cracks use the Level here, the block entity draws those
        if (!active || view instanceof Level || !(view.getBlockEntity(pos) instanceof MiniBlockEntity mini)) {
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
