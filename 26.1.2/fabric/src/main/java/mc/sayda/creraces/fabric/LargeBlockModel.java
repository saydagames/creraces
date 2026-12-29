package mc.sayda.creraces.fabric;

import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.SlotQuad;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.function.Predicate;

/**
 * Draws the placeholder's part of a large block (see LargeChunkMesh). Uses Fabric's renderer to set
 * the colour and smooth lighting of each quad.
 */
public class LargeBlockModel extends WrapperBlockStateModel {
    public LargeBlockModel(BlockStateModel placeholder) {
        super(placeholder);
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos, BlockState state,
            RandomSource random, Predicate<Direction> cullTest) {
        LargeChunkMesh.Part part = LargeChunkMesh.partAt(blockView, pos);
        for (SlotQuad quad : part.quads()) {
            emitter.fromBakedQuad(quad.quad());
            for (int i = 0; i < 4; i++) {
                emitter.color(i, quad.colour(i));
            }
            emitter.ambientOcclusion(part.smooth() ? TriState.DEFAULT : TriState.FALSE);
            emitter.emit();
        }
    }

    /** Only used for mining cracks, which the block entity draws. */
    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
    }
}
