package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import mc.sayda.creraces.item.FairyStairsItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Fairy stairs from CreRaces Classic: a wooden stair with a tiny staircase down one side. Made from
 * any planks, see FairyStairsRenderer.
 */
public class FairyStairsBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    public static final MapCodec<FairyStairsBlock> CODEC = simpleCodec(FairyStairsBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Side> SIDE = EnumProperty.create("side", Side.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** The side of the tiny staircase, seen from the foot of the stair. */
    public enum Side implements StringRepresentable {
        RIGHT("right"), LEFT("left");

        private final String name;

        Side(String name) {
            this.name = name;
        }

        public Side other() {
            return this == RIGHT ? LEFT : RIGHT;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    // The boxes in models/custom/fairy_ramp.json, facing north with the staircase on the right
    private static final double[][] BOXES = {
            {3, 0, 0, 16, 8, 16},
            {0, 0, 0, 3, 2, 8},
            {0, 2, 2, 3, 4, 8},
            {0, 4, 4, 3, 6, 8},
            {0, 6, 6, 3, 8, 8},
            {0, 0, 8, 3, 8, 16},
            {3, 8, 8, 16, 16, 16},
            {0, 8, 8, 3, 10, 16},
            {0, 10, 10, 3, 12, 16},
            {0, 12, 12, 3, 14, 16},
            {0, 14, 14, 3, 16, 16}
    };
    private static final Map<Side, Map<Direction, VoxelShape>> SHAPES = new EnumMap<>(Side.class);

    static {
        for (Side side : Side.values()) {
            Map<Direction, VoxelShape> byFacing = new EnumMap<>(Direction.class);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                byFacing.put(facing, shape(side, facing));
            }
            SHAPES.put(side, byFacing);
        }
    }

    public FairyStairsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, Side.RIGHT)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends FairyStairsBlock> codec() {
        return CODEC;
    }

    private static VoxelShape shape(Side side, Direction facing) {
        int turns = (facing.get2DDataValue() + 2) % 4;
        VoxelShape shape = Shapes.empty();
        for (double[] box : BOXES) {
            double x1 = box[0], z1 = box[2], x2 = box[3], z2 = box[5];
            if (side == Side.LEFT) {
                double mirrored = 16 - x2;
                x2 = 16 - x1;
                x1 = mirrored;
            }
            for (int i = 0; i < turns; i++) {
                double nx1 = 16 - z2, nx2 = 16 - z1;
                z1 = x1;
                z2 = x2;
                x1 = nx1;
                x2 = nx2;
            }
            shape = Shapes.or(shape, box(x1, box[1], z1, x2, box[4], z2));
        }
        return shape.optimize();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE, WATERLOGGED);
    }

    /** The high end faces away from the player, as in Classic. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean inWater = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, inWater);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(SIDE)).get(state.getValue(FACING));
    }

    /** Mobs walk around it instead of into it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Drawn by FairyStairsRenderer. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FairyStairsBlockEntity(pos, state);
    }

    /** Drops with its planks and side. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FairyStairsBlockEntity stairs) {
            drops.replaceAll(stack -> stack.getItem() instanceof FairyStairsItem
                    ? FairyStairsItem.create(stairs.getMaterial(), state.getValue(SIDE), stack.getCount())
                    : stack);
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof FairyStairsBlockEntity stairs
                ? FairyStairsItem.create(stairs.getMaterial(), state.getValue(SIDE), 1)
                : super.getCloneItemStack(level, pos, state);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state.rotate(mirror.getRotation(state.getValue(FACING)));
        return mirror == Mirror.NONE ? turned : turned.setValue(SIDE, state.getValue(SIDE).other());
    }
}
