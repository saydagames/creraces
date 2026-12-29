package mc.sayda.creraces.block;

import mc.sayda.creraces.block.entity.PhasedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * A block a spell made intangible. The original comes back on the scheduled tick, or later if
 * something stands in the way.
 */
@SuppressWarnings("null")
public class PhasedBlock extends Block implements EntityBlock {
    private static final int RETRY_TICKS = 20;

    public PhasedBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** Water would wash away the stored block. */
    @Override
    public boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhasedBlockEntity(pos, state);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState original = level.getBlockEntity(pos) instanceof PhasedBlockEntity phased
                ? phased.original() : Blocks.AIR.defaultBlockState();
        if (!level.isUnobstructed(original, pos, CollisionContext.empty())) {
            level.scheduleTick(pos, this, RETRY_TICKS);
            return;
        }
        level.setBlock(pos, original, Block.UPDATE_CLIENTS);
    }
}
