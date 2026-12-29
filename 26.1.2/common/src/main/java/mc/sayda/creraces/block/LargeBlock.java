package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.NeighbourSource;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * One of the eight real blocks of a large block (see LargeBuild). They all pass everything on to
 * the block kept in the corner's LargeBlockEntity. Pistons can't move them and they drop nothing
 * themselves.
 */
public class LargeBlock extends BaseEntityBlock implements LiquidBlockContainer, BucketPickup {
    /** Shared by all eight. */
    public static final IntegerProperty LIGHT = MiniBlock.LIGHT;
    /** Makes real redstone dust point at it. */
    public static final BooleanProperty REDSTONE = MiniBlock.REDSTONE;
    /** How much this part dims light, with vanilla's values for the block. */
    public static final IntegerProperty LIGHT_BLOCK = IntegerProperty.create("light_block", 0, 15);
    /** See SlotView.blocksPaths. */
    public static final BooleanProperty BLOCKS_PATHS = MiniBlock.BLOCKS_PATHS;
    /** See SlotView.isSolid. */
    public static final BooleanProperty SOLID = MiniBlock.SOLID;

    private static final int FULL_LIGHT_BLOCK = 15;
    // Sound of the last bucket filled, for getPickupSound. One per side in singleplayer
    private static final ThreadLocal<SoundEvent> PICKUP_SOUND = new ThreadLocal<>();

    public static BlockBehaviour.Properties getDefaultProperties() {
        return BlockBehaviour.Properties.of()
                .noOcclusion()
                .instabreak()
                .lightLevel(state -> state.getValue(LIGHT))
                .isRedstoneConductor(LargeBlock::conducts)
                .emissiveRendering(LargeBlock::glows)
                .dynamicShape()
                .pushReaction(PushReaction.BLOCK)
                .noLootTable();
    }

    public static final MapCodec<LargeBlock> CODEC = simpleCodec(LargeBlock::new);

    public LargeBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIGHT, 0).setValue(REDSTONE, false)
                .setValue(LIGHT_BLOCK, 0).setValue(BLOCKS_PATHS, false).setValue(SOLID, false));
    }

    @Override
    protected MapCodec<? extends LargeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIGHT, REDSTONE, LIGHT_BLOCK, BLOCKS_PATHS, SOLID);
    }

    /** Only the corner has one. */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return LargeBuild.isCorner(pos) ? new LargeBlockEntity(pos, state) : null;
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.LARGE_BLOCK_ENTITY.get(),
                level.isClientSide() ? LargeBlockEntity::clientTick : LargeBlockEntity::serverTick);
    }

    @Nullable
    private static LargeBlockEntity largeBlock(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(LargeBuild.cornerOf(pos)) instanceof LargeBlockEntity large ? large : null;
    }

    /**
     * Drawn with the chunk (LargeChunkMesh). The block entity only draws fluids, its own block
     * entity and the cracks.
     */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    private static boolean glows(BlockState state, BlockGetter level, BlockPos pos) {
        LargeBlockEntity large = largeBlock(level, pos);
        return large != null && large.block().emissiveRendering(level, pos);
    }

    // ---- Shape and light ----

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(level, pos, false);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(level, pos, true);
    }

    private static VoxelShape shapeOf(BlockGetter level, BlockPos pos, boolean collision) {
        LargeBlockEntity large = largeBlock(level, pos);
        if (large == null) {
            return MiniBlock.BOX;
        }
        VoxelShape shape = large.shapeFrom(pos, collision);
        // Keeps a block without a shape breakable, except fluids
        boolean unseen = shape.isEmpty() && !collision && large.wholeShapeFrom(pos, false).isEmpty();
        return unseen && !(large.block().getBlock() instanceof LiquidBlock) ? MiniBlock.BOX : shape;
    }

    // Asked off the main thread, so this can't use the block entity
    @Override
    public int getLightDampening(BlockState state) {
        return state.getValue(LIGHT_BLOCK);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state) {
        return state.getValue(LIGHT_BLOCK) == 0;
    }

    /** Slabs and stairs block light by their shape, most other blocks don't. */
    public static boolean stopsLightByShape(BlockState block) {
        return block.canOcclude() && block.useShapeForLightOcclusion();
    }

    /** Whether redstone power passes through, as with stone. */
    private static boolean conducts(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.getValue(LIGHT_BLOCK) < FULL_LIGHT_BLOCK || state.getValue(REDSTONE)) {
            return false;
        }
        LargeBlockEntity large = largeBlock(level, pos);
        return large == null || !stopsLightByShape(large.block());
    }

    /** Mobs path around tall parts and over low ones, such as a carpet. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER ? super.isPathfindable(state, type) : !state.getValue(BLOCKS_PATHS);
    }

    // ---- Redstone ----

    @Override
    public boolean isSignalSource(BlockState state) {
        return state.getValue(REDSTONE);
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        LargeBlockEntity large = state.getValue(REDSTONE) ? largeBlock(level, pos) : null;
        return large != null ? large.signal(pos, direction, false) : 0;
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        LargeBlockEntity large = state.getValue(REDSTONE) ? largeBlock(level, pos) : null;
        return large != null ? large.signal(pos, direction, true) : 0;
    }

    // ---- Mining ----

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        LargeBlockEntity large = largeBlock(level, pos);
        return large != null ? large.destroyProgress(player) : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        LargeBlockEntity large = largeBlock(level, pos);
        if (large != null) {
            large.breakBy(player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // Particles come from the block itself, see LargeBlockEntity.removeWhole
    @Override
    protected void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state) {
    }

    // Already done in removeWhole
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity, ItemStack tool) {
    }

    // ---- Fluids ----

    /**
     * Whether water or lava can flow in. Waterloggable blocks decide for themselves, the rest
     * follow vanilla's FlowingFluid.
     */
    @Override
    public boolean canPlaceLiquid(@Nullable LivingEntity user, BlockGetter getter, BlockPos pos, BlockState state,
            Fluid fluid) {
        LargeBlockEntity large = largeBlock(getter, pos);
        if (large == null || large.block().isAir() || !(getter instanceof Level level)) {
            return false;
        }
        BlockState block = large.block();
        if (block.getBlock() instanceof LiquidBlockContainer container) {
            return SlotView.run(level, SlotView.Kind.LARGE, LargeBuild.cornerOf(pos), 0, 0, 0,
                    at -> container.canPlaceLiquid(user, level, at, block, fluid));
        }
        return washesAway(block);
    }

    /** Waterlogs the block, or washes it away. */
    @Override
    public boolean placeLiquid(LevelAccessor accessor, BlockPos pos, BlockState state, FluidState fluid) {
        LargeBlockEntity large = largeBlock(accessor, pos);
        if (large == null || large.block().isAir() || !(accessor instanceof Level level)) {
            return false;
        }
        BlockState block = large.block();
        if (block.getBlock() instanceof LiquidBlockContainer container) {
            return SlotView.run(level, SlotView.Kind.LARGE, LargeBuild.cornerOf(pos), 0, 0, 0,
                    at -> container.placeLiquid(level, at, block, fluid));
        }
        // Breaks the whole large block, which drops its loot
        return washesAway(block) && level.setBlock(pos, fluid.createLegacyBlock(), Block.UPDATE_ALL);
    }

    /** The rule FlowingFluid uses for blocks it washes away. Large fluids mix with real ones instead. */
    private static boolean washesAway(BlockState block) {
        boolean keepsFluidOut = block.getBlock() instanceof DoorBlock || block.getBlock() instanceof LiquidBlock
                || block.is(BlockTags.SIGNS)
                || block.is(Blocks.LADDER) || block.is(Blocks.SUGAR_CANE) || block.is(Blocks.BUBBLE_COLUMN)
                || block.is(Blocks.NETHER_PORTAL) || block.is(Blocks.END_PORTAL) || block.is(Blocks.END_GATEWAY)
                || block.is(Blocks.STRUCTURE_VOID);
        return !keepsFluidOut && !block.blocksMotion();
    }

    /** Works on large water and waterlogged blocks. */
    @Override
    public ItemStack pickupBlock(@Nullable LivingEntity user, LevelAccessor accessor, BlockPos pos, BlockState state) {
        LargeBlockEntity large = largeBlock(accessor, pos);
        if (large == null || !(accessor instanceof Level level)
                || !(large.block().getBlock() instanceof BucketPickup pickup)) {
            return ItemStack.EMPTY;
        }
        BlockState block = large.block();
        ItemStack filled = SlotView.run(level, SlotView.Kind.LARGE, LargeBuild.cornerOf(pos), 0, 0, 0,
                at -> pickup.pickupBlock(user, level, at, block));
        PICKUP_SOUND.set(filled.isEmpty() ? null : pickup.getPickupSound().orElse(null));
        return filled;
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.ofNullable(PICKUP_SOUND.get());
    }

    // ---- Use and neighbours ----

    @Override
    public InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        LargeBlockEntity large = largeBlock(level, pos);
        return large != null && DataUtils.canInteractWithLargeBuild(player) ? large.use(player, hand, held, hitResult)
                : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // Already handled in useItemOn
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
            @Nullable Orientation orientation, boolean isMoving) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, isMoving);
        LargeBlockEntity large = largeBlock(level, pos);
        if (large != null) {
            large.onNeighbourChanged(neighborBlock, NeighbourSource.of(pos, orientation), orientation);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, LevelReader reader, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        LargeBlockEntity large = reader instanceof Level ? largeBlock(reader, pos) : null;
        if (large != null) {
            large.onNeighbourShapeChanged(direction, neighborPos);
        }
        return state;
    }

    // ---- Entities on and in it ----

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        LargeBlockEntity large = largeBlock(level, pos);
        if (large != null) {
            large.entityInside(entity, pos, effectApplier, isPrecise);
        }
    }

    /** Magma burns, for example. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        LargeBlockEntity large = largeBlock(level, pos);
        if (large != null) {
            large.stepOn(entity);
        }
    }

    /** Hay softens the fall, slime cancels it. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        LargeBlockEntity large = largeBlock(level, pos);
        if (large == null || !large.fallOn(entity, fallDistance)) {
            super.fallOn(level, state, pos, entity, fallDistance);
        }
    }

    /** Slime and beds bounce. */
    @Override
    public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
        LargeBlockEntity large = largeBlock(level, entity.getOnPosLegacy());
        if (large == null || large.block().isAir()) {
            super.updateEntityMovementAfterFallOn(level, entity);
        } else {
            large.block().getBlock().updateEntityMovementAfterFallOn(level, entity);
        }
    }

    /** NeoForge's version of getSoundType, so no @Override here. Fabric uses LargeBlockStepSoundMixin. */
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        LargeBlockEntity large = largeBlock(level, pos);
        return large != null && !large.block().isAir() ? large.block().getSoundType() : state.getSoundType();
    }

    // ---- Everything else ----

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        LargeBlockEntity large = largeBlock(level, pos);
        if (large != null && level instanceof Level world && !large.block().isAir()) {
            BlockState block = large.block();
            return SlotView.run(world, SlotView.Kind.LARGE, LargeBuild.cornerOf(pos), 0, 0, 0,
                    at -> block.getCloneItemStack(world, at, includeData));
        }
        return super.getCloneItemStack(level, pos, state, includeData);
    }

    @Override
    public boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    /**
     * Large water and grass can be built over, like their vanilla blocks. See
     * LargeBlockEntity.replacedAt and LargeBuild.fits.
     */
    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        LargeBlockEntity large = largeBlock(context.getLevel(), context.getClickedPos());
        return large != null && givesWay(large.block())
                && !context.getItemInHand().is(large.block().getBlock().asItem());
    }

    public static boolean givesWay(BlockState block) {
        return !block.isAir() && block.canBeReplaced();
    }
}
