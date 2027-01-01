package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.block.entity.ResearchTableBlockEntity;
import mc.sayda.creraces.network.BoundaryHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

public class ResearchTableBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<ResearchTablePart> PART = EnumProperty.create("part", ResearchTablePart.class);
    public static final MapCodec<ResearchTableBlock> CODEC = simpleCodec(ResearchTableBlock::new);

    private static final Map<Direction, VoxelShape> LEFT_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> RIGHT_SHAPES = new EnumMap<>(Direction.class);

    static {
        // The model faces NORTH, the other facings are the same boxes turned clockwise. LEFT NORTH:
        // legs at x=1-3, shelf extends east (x=1.1-16)
        LEFT_SHAPES.put(Direction.NORTH, Shapes.or(
            Block.box(1, 0, 1, 3, 14, 3),
            Block.box(1, 0, 13, 3, 14, 15),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(1.1, 7, 1.1, 16, 8, 14.9)
        ));
        LEFT_SHAPES.put(Direction.EAST, Shapes.or(
            Block.box(13, 0, 1, 15, 14, 3),
            Block.box(1, 0, 1, 3, 14, 3),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(1.1, 7, 1.1, 14.9, 8, 16)
        ));
        LEFT_SHAPES.put(Direction.SOUTH, Shapes.or(
            Block.box(13, 0, 13, 15, 14, 15),
            Block.box(13, 0, 1, 15, 14, 3),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(0, 7, 1.1, 14.9, 8, 14.9)
        ));
        LEFT_SHAPES.put(Direction.WEST, Shapes.or(
            Block.box(1, 0, 13, 3, 14, 15),
            Block.box(13, 0, 13, 15, 14, 15),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(1.1, 7, 0, 14.9, 8, 14.9)
        ));
        // RIGHT NORTH: legs at x=13-15, shelf extends west (x=0-14.9)
        RIGHT_SHAPES.put(Direction.NORTH, Shapes.or(
            Block.box(13, 0, 1, 15, 14, 3),
            Block.box(13, 0, 13, 15, 14, 15),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(0, 7, 1.1, 14.9, 8, 14.9)
        ));
        RIGHT_SHAPES.put(Direction.EAST, Shapes.or(
            Block.box(13, 0, 13, 15, 14, 15),
            Block.box(1, 0, 13, 3, 14, 15),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(1.1, 7, 0, 14.9, 8, 14.9)
        ));
        RIGHT_SHAPES.put(Direction.SOUTH, Shapes.or(
            Block.box(1, 0, 13, 3, 14, 15),
            Block.box(1, 0, 1, 3, 14, 3),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(1.1, 7, 1.1, 16, 8, 14.9)
        ));
        RIGHT_SHAPES.put(Direction.WEST, Shapes.or(
            Block.box(1, 0, 1, 3, 14, 3),
            Block.box(13, 0, 1, 15, 14, 3),
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(1.1, 7, 1.1, 14.9, 8, 16)
        ));
    }

    public ResearchTableBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, ResearchTablePart.LEFT));
    }

    @Override
    protected MapCodec<? extends ResearchTableBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == ResearchTablePart.LEFT
                ? LEFT_SHAPES.get(facing)
                : RIGHT_SHAPES.get(facing);
    }

    /** Mobs walk around it instead of into it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos pos = context.getClickedPos();
        BlockPos rightPos = pos.relative(facing.getClockWise());
        Level level = context.getLevel();
        if (level.getBlockState(rightPos).canBeReplaced(context) && level.getWorldBorder().isWithinBounds(rightPos)) {
            return this.defaultBlockState().setValue(FACING, facing).setValue(PART, ResearchTablePart.LEFT);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            Direction facing = state.getValue(FACING);
            BlockPos rightPos = pos.relative(facing.getClockWise());
            level.setBlock(rightPos, state.setValue(PART, ResearchTablePart.RIGHT), Block.UPDATE_ALL);
            level.blockUpdated(pos, Blocks.AIR);
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
        }
    }

    /** Only the left half drops the table, so in creative it is cleared first without drops. Doors do the same. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        boolean creative = player.getAbilities().instabuild;
        if (!level.isClientSide && creative && state.getValue(PART) == ResearchTablePart.RIGHT) {
            BlockPos leftPos = pos.relative(state.getValue(FACING).getCounterClockWise());
            BlockState leftState = level.getBlockState(leftPos);
            if (leftState.is(this) && leftState.getValue(PART) == ResearchTablePart.LEFT) {
                level.setBlock(leftPos, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, leftPos, Block.getId(leftState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The right half drops the quill and scroll. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ResearchTableBlockEntity table) {
            Containers.dropContents(level, pos, table.getInventory());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        ResearchTablePart part = state.getValue(PART);
        Direction partnerDir = part == ResearchTablePart.LEFT
                ? facing.getClockWise()
                : facing.getCounterClockWise();
        if (direction == partnerDir) {
            if (neighborState.is(this) && neighborState.getValue(PART) != part) {
                return state;
            }
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        Direction facing = state.getValue(FACING);
        ResearchTablePart part = state.getValue(PART);
        BlockPos mainPos = part == ResearchTablePart.LEFT
                ? pos.relative(facing.getClockWise())
                : pos;

        if (level.getBlockEntity(mainPos) instanceof ResearchTableBlockEntity tableEntity
                && player instanceof ServerPlayer sp) {
            MenuRegistry.openExtendedMenu(sp, tableEntity);
            BoundaryHandler.syncHexGrid(sp, tableEntity);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(PART) == ResearchTablePart.RIGHT) {
            return new ResearchTableBlockEntity(pos, state);
        }
        return null;
    }
}
