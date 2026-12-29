package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.client.render.LargeChunkMesh;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.util.TriState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Draws the placeholder's part of a large block (see LargeChunkMesh). The part is passed as model
 * data and used for the render layer, lighting and quads.
 */
public class LargeBlockModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<LargeChunkMesh.Part> PART = new ModelProperty<>();

    public LargeBlockModel(BakedModel placeholder) {
        super(placeholder);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        return ModelData.builder().with(PART, LargeChunkMesh.partAt(level, pos)).build();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        LargeChunkMesh.Part part = data.get(PART);
        return part == null || part.layer() == null || part.quads().isEmpty() ? ChunkRenderTypeSet.none()
                : ChunkRenderTypeSet.of(part.layer());
    }

    /** Only for the part's own layer. Mining cracks have no layer and are drawn by the block entity. */
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
            ModelData data, @Nullable RenderType renderType) {
        LargeChunkMesh.Part part = data.get(PART);
        return part != null && side == null && renderType != null && renderType == part.layer() ? part.quads()
                : List.of();
    }

    // Without model data there is nothing to draw
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return List.of();
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        LargeChunkMesh.Part part = data.get(PART);
        return part != null && part.smooth() ? TriState.DEFAULT : TriState.FALSE;
    }
}
