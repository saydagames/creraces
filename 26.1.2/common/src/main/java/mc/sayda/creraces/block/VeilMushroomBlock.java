package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VeilMushroomBlock extends Block {

    public static final MapCodec<VeilMushroomBlock> CODEC = simpleCodec(VeilMushroomBlock::new);
    private static final VoxelShape SHAPE = box(5.0, 0.0, 5.0, 11.0, 6.0, 11.0);

    public VeilMushroomBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends VeilMushroomBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // Same ground as a VegetationBlock, but breaks a tick later
    protected boolean mayPlaceOn(BlockState groundState, BlockGetter level, BlockPos pos) {
        return groundState.is(BlockTags.SUPPORTS_VEGETATION);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState atPos = level.getBlockState(pos);
        if (!atPos.isAir() && !atPos.is(this)) return false;
        BlockPos below = pos.below();
        return mayPlaceOn(level.getBlockState(below), level, below);
    }

    @Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction facing, BlockPos facingPos, BlockState facingState, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            ticks.scheduleTick(pos, this, 1);
        }
        return super.updateShape(state, level, ticks, pos, facing, facingPos, facingState, random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.isBrightOutside()) return;
        int count = 1 + (random.nextFloat() < 0.35f ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double x = pos.getX() + random.nextDouble() * 6.0 - 3.0;
            double y = pos.getY() + 0.5 + random.nextDouble() * 2.0;
            double z = pos.getZ() + random.nextDouble() * 6.0 - 3.0;
            level.addParticle(ModParticles.VEIL_MIST.get(), x, y, z, 0, 0, 0);
        }
    }
}
