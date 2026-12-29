package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.client.render.MiniChunkMesh;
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
import java.util.Map;

/** Draws a mini block's mesh with the chunk while mini light is off (see MiniChunkMesh). */
public class MiniBlockModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Map<RenderType, List<BakedQuad>>> MESH = new ModelProperty<>();

    public MiniBlockModel(BakedModel placeholder) {
        super(placeholder);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        return ModelData.builder().with(MESH, MiniChunkMesh.meshAt(level, pos)).build();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        Map<RenderType, List<BakedQuad>> mesh = data.get(MESH);
        return mesh == null || mesh.isEmpty() ? ChunkRenderTypeSet.none() : ChunkRenderTypeSet.of(mesh.keySet());
    }

    /** Only for the mesh's own layers. Mining cracks have no layer and are drawn by the block entity. */
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
            ModelData data, @Nullable RenderType renderType) {
        Map<RenderType, List<BakedQuad>> mesh = data.get(MESH);
        return mesh == null || side != null || renderType == null ? List.of()
                : mesh.getOrDefault(renderType, List.of());
    }

    // Without model data there is nothing to draw
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return List.of();
    }

    // SlotShading already shaded the corners
    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        return TriState.FALSE;
    }
}
