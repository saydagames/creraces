package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The centre of the ritual circle, where the player stands. Active once all eight Runic Enhancers around it are. */
@SuppressWarnings("null")
public class RunicSteppingStoneBlock extends Block {
    public static final MapCodec<RunicSteppingStoneBlock> CODEC = simpleCodec(RunicSteppingStoneBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public RunicSteppingStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends RunicSteppingStoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Mobs walk over it instead of into it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    /** The enhancers' state is in their block state, so the client can check the circle itself. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!RunicStructures.ritualCircleComplete(level, pos)) {
            return;
        }
        for (BlockPos offset : RunicStructures.RITUAL_ENHANCERS) {
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                        offset.getX() + random.nextFloat() - 0.5, 1.0 + random.nextFloat(),
                        offset.getZ() + random.nextFloat() - 0.5);
            }
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.6,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.05, 0);
        }
    }
}
