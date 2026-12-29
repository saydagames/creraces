package mc.sayda.creraces.fabric;

import mc.sayda.creraces.client.render.FairyStairsModels;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** A fairy stair in the planks from its block entity. */
public class FairyStairsModel extends WrapperBlockStateModel {
    public FairyStairsModel(BlockStateModel ramp) {
        super(ramp);
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos, BlockState state,
            RandomSource random, Predicate<Direction> cullTest) {
        Block planks = FairyStairsModels.planksAt(blockView, pos);
        List<BlockStateModelPart> parts = new ArrayList<>();
        wrapped.collectParts(random, parts);
        for (BlockStateModelPart part : parts) {
            FairyStairsModels.retextured(part, planks).emitQuads(emitter, cullTest);
        }
    }
}
