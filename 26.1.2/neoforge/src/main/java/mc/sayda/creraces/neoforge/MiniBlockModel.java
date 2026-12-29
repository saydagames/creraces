package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.client.render.SlotQuad;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

import java.util.ArrayList;
import java.util.List;

/** Draws a mini block's mesh with the chunk while mini light is off (see MiniChunkMesh). */
public class MiniBlockModel extends DelegateBlockStateModel {
    public MiniBlockModel(BlockStateModel placeholder) {
        super(placeholder);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        List<SlotQuad> mesh = new ArrayList<>();
        MiniChunkMesh.meshAt(level, pos).values().forEach(mesh::addAll);
        if (!mesh.isEmpty()) {
            // SlotShading already shaded the corners
            parts.add(new LargeBlockModel.Share(LargeBlockModel.coloured(mesh), false, particleMaterial()));
        }
    }

    /** Only used for mining cracks, which the block entity draws. */
    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
    }
}
