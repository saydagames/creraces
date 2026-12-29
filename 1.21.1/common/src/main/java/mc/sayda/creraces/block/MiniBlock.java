package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.ClientAccess;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Holds a 4x4x4 grid of mini blocks. Drawn by SlotHolderRenderer. */
public class MiniBlock extends BaseEntityBlock {

    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
    // Makes real redstone dust point at it.
    public static final BooleanProperty REDSTONE = BooleanProperty.create("redstone");
    // In the state because path finding can't read the block entity, see SlotView.blocksPaths
    public static final BooleanProperty BLOCKS_PATHS = BooleanProperty.create("blocks_paths");
    // In the state because vanilla caches it per state, see SlotView.isSolid and BlockStateSolidityMixin
    public static final BooleanProperty SOLID = BooleanProperty.create("solid");

    // Placeholder for an empty grid. An empty shape crashed entity collisions
    public static final VoxelShape BOX = Block.box(0.01, 0.01, 0.01, 0.02, 0.02, 0.02);

    public static final BlockBehaviour.Properties PROPERTIES = BlockBehaviour.Properties.of()
            .noOcclusion()
            .strength(0.5f)
            .lightLevel(state -> state.getValue(LIGHT))
            .dynamicShape();

    public static final MapCodec<MiniBlock> CODEC = simpleCodec(MiniBlock::new);

    public MiniBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIGHT, 0).setValue(REDSTONE, false)
                .setValue(BLOCKS_PATHS, false).setValue(SOLID, false));
    }

    @Override
    protected MapCodec<? extends MiniBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MiniBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.MINI_BLOCK_ENTITY.get(),
                level.isClientSide() ? MiniBlockEntity::clientTick : MiniBlockEntity::serverTick);
    }

    /** Drawn with the chunk while mini light is off (see MiniChunkMesh), by its block entity otherwise. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return gridShape(level, pos, false);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return gridShape(level, pos, true);
    }

    private static VoxelShape gridShape(BlockGetter level, BlockPos pos, boolean collision) {
        if (level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            VoxelShape shape = mini.getOrCreateShape(collision, level);
            return shape.isEmpty() ? BOX : shape;
        }
        return BOX;
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        boolean isMiniBuild = DataUtils.getVariables(player)
                .map(IPlayerVariables::isMiniBuild)
                .orElse(false);
        if (isMiniBuild || !player.isShiftKeyDown()) {
            return 0.0f;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    /** Mobs path around tall mini blocks and over low ones. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER ? super.isPathfindable(state, type) : !state.getValue(BLOCKS_PATHS);
    }

    @Override
    public boolean isCollisionShapeFullBlock(@Nonnull BlockState state, @Nonnull BlockGetter level,
            @Nonnull BlockPos pos) {
        return false;
    }

    @Override
    public boolean canBeReplaced(BlockState state, Fluid fluid) {
        if (CreRacesConfig.MINI_BLOCK_WATER_RESISTANT.get()) {
            return false;
        }
        return super.canBeReplaced(state, fluid);
    }

    /** Picks the slot under the crosshair. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level instanceof Level world && world.isClientSide()
                && ClientAccess.aimedAt() instanceof BlockHitResult hit && hit.getBlockPos().equals(pos)
                && world.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            Vec3i aimed = MiniBlockEntity.slotHit(hit);
            BlockState slot = mini.getSlot(aimed.getX(), aimed.getY(), aimed.getZ());
            if (!slot.isAir()) {
                return SlotView.run(world, pos, aimed.getX(), aimed.getY(), aimed.getZ(),
                        slotPos -> slot.getBlock().getCloneItemStack(world, slotPos, slot));
            }
        }
        return super.getCloneItemStack(level, pos, state);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
                mini.onHostRemoved();
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    @Override
    @SuppressWarnings("null")
    public ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }

        if (!DataUtils.canInteractWithMiniBuild(player)) {
            // Keeps vanilla from placing or picking up liquid next to the block
            boolean isBucket = held.is(Items.WATER_BUCKET) || held.is(Items.LAVA_BUCKET) || held.is(Items.BUCKET);
            return isBucket ? ItemInteractionResult.CONSUME : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!(level.getBlockEntity(pos) instanceof MiniBlockEntity mini)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // The click and MiniUsePacket can arrive in the same tick
        if (level.getGameTime() == mini.getLastUseTime()) {
            return ItemInteractionResult.SUCCESS;
        }
        mini.setLastUseTime(level.getGameTime());

        Vec3i slot = MiniBlockEntity.slotHit(hitResult);
        return toItemInteractionResult(mini.handleSlotUse(player, hand, slot.getX(), slot.getY(), slot.getZ(),
                hitResult.getDirection(), hitResult.getLocation()));
    }

    private static ItemInteractionResult toItemInteractionResult(InteractionResult result) {
        return switch (result) {
            case PASS -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> ItemInteractionResult.FAIL;
            case CONSUME, CONSUME_PARTIAL -> ItemInteractionResult.CONSUME;
            default -> ItemInteractionResult.SUCCESS;
        };
    }

    /** Drops come from onRemove. None in creative. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative() && level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            mini.markBrokenInCreative();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
            boolean isMoving) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, isMoving);
        if (level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            mini.onNeighbourChanged(neighborBlock, neighborPos);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor accessor, BlockPos pos, BlockPos neighborPos) {
        if (accessor instanceof Level level && level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            mini.onNeighbourShapeChanged(direction, neighborPos);
        }
        return state;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            mini.entityInside(entity);
        }
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return state.getValue(REDSTONE);
    }

    /** The strongest signal from the slots on that face. {@code direction} points from the asking block to here. */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return faceSignal(state, level, pos, direction, false);
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return faceSignal(state, level, pos, direction, true);
    }

    private static int faceSignal(BlockState state, BlockGetter getter, BlockPos pos, Direction direction,
            boolean direct) {
        if (state.getValue(REDSTONE) && getter instanceof Level level
                && level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            return mini.faceSignal(direction, direct);
        }
        return 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIGHT, REDSTONE, BLOCKS_PATHS, SOLID);
    }
}
