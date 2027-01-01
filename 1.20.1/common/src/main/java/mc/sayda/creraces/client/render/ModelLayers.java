package mc.sayda.creraces.client.render;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A model's quads by chunk layer, as the chunk would draw them. */
public final class ModelLayers {
    // The order vanilla asks a model for its quads, null for the ones that are never culled
    private static final Direction[] SIDES_THEN_NONE = { Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST, null };

    /**
     * Vanilla's list of layers by block, which Fabric mods add to. Forge and NeoForge mods name the
     * layers in their model files instead, so those loaders replace this.
     */
    public static Source source = new Source() {
        @Override
        public Iterable<RenderType> layers(BakedModel model, BlockState state, RandomSource random) {
            return List.of(ItemBlockRenderTypes.getChunkRenderType(state));
        }

        @Override
        public List<BakedQuad> quads(BakedModel model, BlockState state, @Nullable Direction side,
                RandomSource random, RenderType layer) {
            return model.getQuads(state, side, random);
        }
    };

    private ModelLayers() {
    }

    public interface Source {
        Iterable<RenderType> layers(BakedModel model, BlockState state, RandomSource random);

        /** The model's quads toward a side, or null for the ones that are never culled, in one layer. */
        List<BakedQuad> quads(BakedModel model, BlockState state, @Nullable Direction side, RandomSource random,
                RenderType layer);
    }

    /**
     * By layer, then by side in Direction order, then the ones that are never culled. Seeded again for
     * each side like vanilla, or a weighted model would mix its variants.
     */
    public static Map<RenderType, List<List<BakedQuad>>> quadsByLayer(BakedModel model, BlockState state, long seed) {
        RandomSource random = RandomSource.create(seed);
        Map<RenderType, List<List<BakedQuad>>> byLayer = new LinkedHashMap<>();
        for (RenderType layer : source.layers(model, state, random)) {
            List<List<BakedQuad>> faces = new ArrayList<>(SIDES_THEN_NONE.length);
            for (Direction side : SIDES_THEN_NONE) {
                random.setSeed(seed);
                faces.add(source.quads(model, state, side, random, layer));
            }
            byLayer.put(layer, faces);
        }
        return byLayer;
    }
}
