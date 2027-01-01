package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.block.entity.DonationBoxBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * A two-block offering box. Becomes a shrine when a player of a faith race places it, see
 * {@link DonationBoxBlockEntity}.
 */
public class DonationBoxBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<ResearchTablePart> PART = EnumProperty.create("part", ResearchTablePart.class);
    public static final MapCodec<DonationBoxBlock> CODEC = simpleCodec(DonationBoxBlock::new);

    private static final Map<Direction, VoxelShape> LEFT_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> RIGHT_SHAPES = new EnumMap<>(Direction.class);

    static {
        // The model faces NORTH. Each half is open towards the other
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            LEFT_SHAPES.put(facing, rotatedBox(1, 0, 1, 16, 10, 15, facing));
            RIGHT_SHAPES.put(facing, rotatedBox(0, 0, 1, 15, 10, 15, facing));
        }
    }

    /** The box turned from NORTH to {@code facing}. */
    private static VoxelShape rotatedBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
            Direction facing) {
        int turns = (facing.get2DDataValue() + 2) % 4;
        for (int i = 0; i < turns; i++) {
            double oldMinX = minX;
            double oldMaxX = maxX;
            minX = 16 - maxZ;
            maxX = 16 - minZ;
            minZ = oldMinX;
            maxZ = oldMaxX;
        }
        return Block.box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public DonationBoxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, ResearchTablePart.LEFT));
    }

    @Override
    protected MapCodec<? extends DonationBoxBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == ResearchTablePart.LEFT ? LEFT_SHAPES.get(facing) : RIGHT_SHAPES.get(facing);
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
        BlockPos rightPos = context.getClickedPos().relative(facing.getClockWise());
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
        if (level.isClientSide) {
            return;
        }
        BlockPos rightPos = pos.relative(state.getValue(FACING).getClockWise());
        level.setBlock(rightPos, state.setValue(PART, ResearchTablePart.RIGHT), Block.UPDATE_ALL);
        level.blockUpdated(pos, Blocks.AIR);
        state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);

        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof DonationBoxBlockEntity box) {
            box.claim(player);
        }
    }

    /** Only the left half drops the box, so in creative it is cleared first without drops. Doors do the same. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        boolean creative = player.getAbilities().instabuild;
        if (!level.isClientSide && creative && state.getValue(PART) == ResearchTablePart.RIGHT) {
            BlockPos leftPos = partnerPos(pos, state);
            BlockState leftState = level.getBlockState(leftPos);
            if (leftState.is(this) && leftState.getValue(PART) == ResearchTablePart.LEFT) {
                level.setBlock(leftPos, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, leftPos, Block.getId(leftState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Not called on chunk unload. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DonationBoxBlockEntity box) {
            box.onBroken();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        ResearchTablePart part = state.getValue(PART);
        Direction partnerDir = part == ResearchTablePart.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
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
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos leftPos = state.getValue(PART) == ResearchTablePart.LEFT ? pos : partnerPos(pos, state);
        if (player instanceof ServerPlayer sp && level.getBlockEntity(leftPos) instanceof DonationBoxBlockEntity box) {
            box.use(sp, player.getMainHandItem());
        }
        return InteractionResult.CONSUME;
    }

    /** The left half, where the block entity is, is the shrine maiden's job site. */
    public static boolean isJobSite(BlockState state) {
        return state.getValue(PART) == ResearchTablePart.LEFT;
    }

    public static BlockPos partnerPos(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == ResearchTablePart.LEFT
                ? pos.relative(facing.getClockWise())
                : pos.relative(facing.getCounterClockWise());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == ResearchTablePart.LEFT ? new DonationBoxBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlocks.DONATION_BOX_ENTITY.get(), DonationBoxBlockEntity::serverTick);
    }
}
