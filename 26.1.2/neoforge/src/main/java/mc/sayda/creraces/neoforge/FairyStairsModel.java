package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.client.render.FairyStairsModels;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

import java.util.List;

/** A fairy stair in the planks from its block entity. */
public class FairyStairsModel extends DelegateBlockStateModel {
    public FairyStairsModel(BlockStateModel ramp) {
        super(ramp);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        Block planks = FairyStairsModels.planksAt(level, pos);
        int from = parts.size();
        delegate.collectParts(level, pos, state, random, parts);
        for (int i = from; i < parts.size(); i++) {
            parts.set(i, FairyStairsModels.retextured(parts.get(i), planks));
        }
    }
}
