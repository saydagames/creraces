package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.LargeLight;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * One block spread over 2×2×2 real blocks (see LargeBlock). The lowest corner keeps the block in
 * its only slot, and SlotView lets it run at full size in virtual space.
 */
public class LargeBlockEntity extends SlotHolderEntity {
    // Particles as often as a normal block near the player
    private static final float ANIMATE_CHANCE = 667f / (32 * 32 * 32) + 667f / (64 * 64 * 64);
    private static final double ANIMATE_RANGE = 32.0;
    private static final int SECTION_BLOCKS = 16 * 16 * 16;
    private static final int FULL_LIGHT_BLOCK = 15;
    private static final float SHORTEST_TIME = 0.01f;

    // Replaced, never cleared: the chunk builder reads these off the main thread
    private volatile ShapeCache shapes = new ShapeCache();
    // Who is breaking it and with what, for the drops
    @Nullable
    private Player breaker;
    private ItemStack breakerTool = ItemStack.EMPTY;
    private boolean removing;
    // What the other real blocks turn into, see replacedAt
    @Nullable
    private FluidState fluidLeftBehind;
    private boolean placeholdersChecked;

    public LargeBlockEntity(BlockPos pos, BlockState state) {
        super(resolveEntityType(), pos, state, SlotView.Kind.LARGE);
    }

    /** Null if the type isn't registered yet. */
    private static BlockEntityType<LargeBlockEntity> resolveEntityType() {
        var supplier = ModBlocks.LARGE_BLOCK_ENTITY;
        return supplier != null ? supplier.get() : null;
    }

    public BlockState block() {
        return getSlot(0);
    }

    @Override
    public void setSlotKeepingHost(int x, int y, int z, BlockState state) {
        putSlot(0, state);
        forgetShapes();
        setChanged();
        sendSlotsChanged();
        syncPlaceholders();
    }

    private int lightToSpread() {
        return block().getLightEmission();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            LargeLight.removed(level, worldPosition);
        }
    }

    private void forgetShapes() {
        shapes = new ShapeCache();
        renderVersion++;
        redrawNeighbours();
        redrawRealNeighbours();
    }

    /** Redraws the block and its neighbours. Vanilla shades and hides their faces by our shape. */
    private void redrawRealNeighbours() {
        if (level != null && level.isClientSide()) {
            LargeChunkMesh.blockChanged(this);
            // Together these cover the cell and everything touching it
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
            level.sendBlockUpdated(worldPosition.offset(1, 1, 1), state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** Updates the states of the eight placeholders. Light, redstone, path finding and fluids only read the state. */
    private void syncPlaceholders() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState block = block();
        // As much as the block itself does
        int lightBlock = block.isAir() ? 0 : Math.min(SlotView.run(level, SlotView.Kind.LARGE, worldPosition,
                0, 0, 0, pos -> block.getLightBlock(level, pos)), FULL_LIGHT_BLOCK);
        // A large slab only stops light in its lower four blocks
        boolean byShape = LargeBlock.stopsLightByShape(block);
        for (BlockPos part : LargeBuild.parts(worldPosition)) {
            BlockState placeholder = level.getBlockState(part);
            if (!placeholder.is(ModBlocks.LARGE_BLOCK.get())) {
                continue;
            }
            boolean filled = byShape && Block.isShapeFullBlock(shapeFrom(part, false));
            BlockState updated = placeholder.setValue(LargeBlock.LIGHT, block.getLightEmission())
                    .setValue(LargeBlock.LIGHT_BLOCK, filled ? FULL_LIGHT_BLOCK : lightBlock)
                    .setValue(LargeBlock.REDSTONE, block.isSignalSource())
                    .setValue(LargeBlock.BLOCKS_PATHS, SlotView.blocksPaths(shapeFrom(part, true)))
                    .setValue(LargeBlock.SOLID, SlotView.isSolid(shapeFrom(part, true)));
            if (updated != placeholder) {
                level.setBlock(part, updated, Block.UPDATE_ALL);
            }
        }
    }

    /** Level.sendBlockUpdated without the collision shape check, since the placeholder's state doesn't change. */
    @Override
    public void sendSlotsChanged() {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().blockChanged(worldPosition);
            serverLevel.getPathTypeCache().invalidate(worldPosition);
        } else if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void slotsLoaded(CompoundTag tag, BlockState[] before) {
        forgetShapes();
    }

    // ---- Shapes ----

    /**
     * The part of the shape inside one real block. The server rejects clicks too far from the block
     * they hit. SlotOutlineMixin still draws the whole outline.
     */
    public VoxelShape shapeFrom(BlockPos part, boolean forCollision) {
        ShapeCache cache = shapes;
        int index = LargeBuild.partIndex(part);
        VoxelShape[] shares = forCollision ? cache.collisionParts : cache.outlineParts;
        VoxelShape share = shares[index];
        if (share == null) {
            share = Shapes.join(wholeShapeFrom(cache, part, forCollision), Shapes.block(), BooleanOp.AND)
                    .optimize();
            shares[index] = share;
        }
        return share;
    }

    /** The whole shape, relative to one real block. */
    public VoxelShape wholeShapeFrom(BlockPos part, boolean forCollision) {
        return wholeShapeFrom(shapes, part, forCollision);
    }

    private VoxelShape wholeShapeFrom(ShapeCache cache, BlockPos part, boolean forCollision) {
        VoxelShape whole = forCollision ? cache.collision : cache.outline;
        if (whole == null) {
            whole = grownShape(forCollision);
            if (forCollision) {
                cache.collision = whole;
            } else {
                cache.outline = whole;
            }
        }
        BlockPos offset = worldPosition.subtract(part);
        return whole.move(offset.getX(), offset.getY(), offset.getZ());
    }

    /** The block's shapes at large size, whole and per real block (see LargeBuild.partIndex). */
    private static final class ShapeCache {
        @Nullable
        VoxelShape outline;
        @Nullable
        VoxelShape collision;
        final VoxelShape[] outlineParts = new VoxelShape[8];
        final VoxelShape[] collisionParts = new VoxelShape[8];
        final Boolean[] partsLookLikeBlock = new Boolean[8];
    }

    /** Whether this part has the same full faces as the block, like large dirt. See LargeBuild.seenFromReal. */
    public boolean looksLikeItsBlock(BlockPos part) {
        ShapeCache cache = shapes;
        int index = LargeBuild.partIndex(part);
        Boolean looks = cache.partsLookLikeBlock[index];
        if (looks == null) {
            looks = sameFullFaces(shapeFrom(part, false), shapeAtOwnSize(false));
            cache.partsLookLikeBlock[index] = looks;
        }
        return looks;
    }

    private static boolean sameFullFaces(VoxelShape share, VoxelShape own) {
        for (Direction side : Direction.values()) {
            if (Block.isFaceFull(share, side) != Block.isFaceFull(own, side)) {
                return false;
            }
        }
        return true;
    }

    /** At normal size, at its virtual position. */
    private VoxelShape shapeAtOwnSize(boolean forCollision) {
        BlockState block = block();
        if (level == null || block.isAir()) {
            return Shapes.empty();
        }
        BlockPos at = SlotView.virtualPos(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0);
        return forCollision ? block.getCollisionShape(level, at) : block.getShape(level, at);
    }

    private VoxelShape grownShape(boolean forCollision) {
        VoxelShape shape = shapeAtOwnSize(forCollision);
        double scale = SlotView.Kind.LARGE.scale();
        VoxelShape grown = Shapes.empty();
        for (AABB box : shape.toAabbs()) {
            grown = Shapes.or(grown, Shapes.create(box.minX * scale, box.minY * scale, box.minZ * scale,
                    box.maxX * scale, box.maxY * scale, box.maxZ * scale));
        }
        return grown.optimize();
    }

    // ---- Using ----

    /** Uses the block, then the held item, as vanilla does. Placing blocks is left to vanilla. */
    public ItemInteractionResult use(Player player, InteractionHand hand, ItemStack held, BlockHitResult realHit) {
        if (level == null || block().isAir()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemInteractionResult ownUse = useInRealWorld(player, held, block());
        if (ownUse != null) {
            return ownUse;
        }
        return SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            BlockHitResult hit = new BlockHitResult(SlotView.toVirtual(level, worldPosition, realHit.getLocation()),
                    realHit.getDirection(), pos, realHit.isInside());
            BlockState state = level.getBlockState(pos);
            ItemInteractionResult itemResult = state.useItemOn(held, level, player, hand, hit);
            if (itemResult.consumesAction()) {
                return itemResult;
            }
            if (itemResult == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    && hand == InteractionHand.MAIN_HAND
                    && state.useWithoutItem(level, player, hit).consumesAction()) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (useBucket(player, hand, held, pos, hit)) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (held.isEmpty() || held.getItem() instanceof BlockItem
                    || player.getCooldowns().isOnCooldown(held.getItem())) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            // Creative mode doesn't use up items
            int count = held.getCount();
            InteractionResult result = held.useOn(new UseOnContext(player, hand, hit));
            if (player.isCreative()) {
                held.setCount(count);
            }
            return result.consumesAction() ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        });
    }

    /**
     * Beds, lodestones and respawn anchors need the real position. Null for anything else. See
     * MiniBlockEntity.handleSlotUse.
     */
    @Nullable
    private ItemInteractionResult useInRealWorld(Player player, ItemStack held, BlockState block) {
        // Taken or exploding beds are left to vanilla
        if (block.getBlock() instanceof BedBlock && BedBlock.canSetSpawn(level) && !block.getValue(BedBlock.OCCUPIED)) {
            if (!level.isClientSide()) {
                BlockPos head = block.getValue(BedBlock.PART) == BedPart.HEAD ? worldPosition
                        : worldPosition.relative(block.getValue(BedBlock.FACING), SlotView.Kind.LARGE.blocksPerSide);
                player.startSleepInBed(head).ifLeft(problem -> {
                    if (problem.getMessage() != null) {
                        player.displayClientMessage(problem.getMessage(), true);
                    }
                });
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (block.is(Blocks.LODESTONE) && held.is(Items.COMPASS)) {
            if (!level.isClientSide()) {
                MiniBlockEntity.bindCompass(level, held, worldPosition);
                level.playSound(null, worldPosition, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS, 1.0f,
                        1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (block.getBlock() instanceof RespawnAnchorBlock && !held.is(Items.GLOWSTONE)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return null;
    }

    /** Fills a bucket from the block or waterlogs it. The client only predicts whether it will work. */
    private boolean useBucket(Player player, InteractionHand hand, ItemStack held, BlockPos pos, BlockHitResult hit) {
        if (!(held.getItem() instanceof BucketItem bucket)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (held.is(Items.BUCKET)) {
            if (!(state.getBlock() instanceof BucketPickup pickup) || state.getFluidState().isEmpty()) {
                return false;
            }
            if (level.isClientSide()) {
                return true;
            }
            ItemStack filled = pickup.pickupBlock(player, level, pos, state);
            if (filled.isEmpty()) {
                return false;
            }
            pickup.getPickupSound().ifPresent(sound -> level.playSound(null, player.getX(), player.getY(),
                    player.getZ(), sound, SoundSource.BLOCKS, 1.0f, 1.0f));
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, filled));
            return true;
        }
        Fluid fluid = held.is(Items.LAVA_BUCKET) ? Fluids.LAVA
                : held.is(Items.WATER_BUCKET) || held.getItem() instanceof MobBucketItem ? Fluids.WATER : null;
        if (fluid == null || !(state.getBlock() instanceof LiquidBlockContainer container)
                || !container.canPlaceLiquid(player, level, pos, state, fluid)) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        if (!bucket.emptyContents(player, level, pos, hit)) {
            return false;
        }
        bucket.checkExtraContent(player, level, held, pos);
        player.setItemInHand(hand, BucketItem.getEmptySuccessItem(held, player));
        return true;
    }

    // ---- Mining and breaking ----

    /** Mining progress per tick, see ScaledMining.Rules. */
    public float destroyProgress(Player player) {
        BlockState block = block();
        if (level == null || block.isAir()) {
            return 0.0f;
        }
        ScaledMining.Rules rules = ScaledMining.Rules.on(level);
        return SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            if (!rules.largeTimed()) {
                boolean unbreakable = block.getDestroySpeed(level, pos) < 0;
                return unbreakable && rules.largeRespectHardness() ? 0.0f : 1.0f;
            }
            return block.getDestroyProgress(player, level, pos) / Math.max(rules.largeTimeMultiplier(), SHORTEST_TIME);
        });
    }

    /** Drops what {@code player} would get with their tool. */
    public void breakBy(Player player) {
        breaker = player;
        breakerTool = player.getMainHandItem().copy();
    }

    /** Something replaced one of the real blocks. Large fluid stays behind as real fluid in the other seven. */
    public void replacedAt(BlockState replacement) {
        if (!replacement.isAir() && block().getBlock() instanceof LiquidBlock) {
            fluidLeftBehind = block().getFluidState();
        }
        removeWhole();
    }

    /** One real block is gone, so the rest goes too. The block breaks at its virtual position for the usual drops. */
    public void removeWhole() {
        if (removing || level == null || level.isClientSide()) {
            return;
        }
        removing = true;
        Player player = breaker;
        ItemStack tool = breakerTool;
        breaker = null;
        breakerTool = ItemStack.EMPTY;
        if (!block().isAir()) {
            SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
                if (player != null) {
                    breakAsPlayer(player, tool, pos);
                } else {
                    level.destroyBlock(pos, true);
                }
                return null;
            });
        }
        for (BlockPos part : LargeBuild.parts(worldPosition)) {
            if (!level.getBlockState(part).is(ModBlocks.LARGE_BLOCK.get())) {
                continue;
            }
            if (fluidLeftBehind != null) {
                level.setBlock(part, fluidLeftBehind.createLegacyBlock(), Block.UPDATE_ALL);
            } else {
                SlotView.removeHolderBlock(level, part, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * ServerPlayerGameMode.destroyBlock at the virtual position, with the Large Build config for
     * drops and tool wear.
     */
    private void breakAsPlayer(Player player, ItemStack tool, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        BlockState broken = state.getBlock().playerWillDestroy(level, pos, state, player);
        boolean removed = level.removeBlock(pos, false);
        if (removed) {
            broken.getBlock().destroy(level, pos, broken);
        }
        if (player.isCreative()) {
            return;
        }
        double wear = Math.max(0.0, CreRacesConfig.LARGE_TOOL_WEAR.get());
        int uses = (int) wear + (player.getRandom().nextDouble() < wear % 1.0 ? 1 : 0);
        ItemStack held = player.getMainHandItem();
        for (int i = 0; i < uses && !held.isEmpty(); i++) {
            held.mineBlock(level, broken, pos, player);
        }
        boolean harvested = !CreRacesConfig.LARGE_TIMED_MINING.get() || player.hasCorrectToolForDrops(broken);
        if (removed && harvested && level instanceof ServerLevel serverLevel) {
            ItemStack dropTool = CreRacesConfig.LARGE_SILK_TOUCH.get() ? MiniBlockEntity.takingTool(serverLevel) : tool;
            broken.getBlock().playerDestroy(level, player, pos, broken, entity, dropTool);
        }
    }

    // ---- Redstone ----

    /** The signal for a real block next to it. {@code direction} points from that block to here. */
    public int signal(BlockPos part, Direction direction, boolean direct) {
        BlockState block = block();
        if (level == null || block.isAir()
                || LargeBuild.cornerOf(part.relative(direction.getOpposite())).equals(worldPosition)) {
            return 0;
        }
        return SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> direct
                ? block.getDirectSignal(level, pos, direction)
                : block.getSignal(level, pos, direction));
    }

    // ---- What happens around it ----

    /** Passes on updates from real blocks. Large neighbours reach each other in virtual space. */
    public void onNeighbourChanged(BlockPos part, Block neighbourBlock, BlockPos neighbourPos) {
        Direction face = Direction.fromDelta(neighbourPos.getX() - part.getX(), neighbourPos.getY() - part.getY(),
                neighbourPos.getZ() - part.getZ());
        BlockState block = block();
        if (level == null || level.isClientSide() || face == null || block.isAir()
                || level.getBlockState(neighbourPos).is(ModBlocks.LARGE_BLOCK.get())) {
            return;
        }
        SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            block.handleNeighborChanged(level, pos, neighbourBlock, pos.relative(face), false);
            return null;
        });
    }

    /** Updates the block's shape towards a changed real block, for fences and observers. It never breaks from this. */
    public void onNeighbourShapeChanged(Direction face, BlockPos neighbourPos) {
        BlockState block = block();
        if (level == null || level.isClientSide() || block.isAir()
                || level.getBlockState(neighbourPos).is(ModBlocks.LARGE_BLOCK.get())) {
            return;
        }
        SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            BlockPos beside = pos.relative(face);
            BlockState updated = block.updateShape(face, level.getBlockState(beside), level, pos, beside);
            if (!updated.isAir() && updated != block) {
                level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
            }
            return null;
        });
    }

    /** Runs the block's effect on the entity. End portals work, other portals are only for looks. */
    public void entityInside(Entity entity, BlockPos part) {
        BlockState block = block();
        if (level == null || block.isAir()) {
            return;
        }
        if (MiniBlockEntity.isEndPortal(block)) {
            AABB box = entity.getBoundingBox().move(-part.getX(), -part.getY(), -part.getZ());
            if (Shapes.joinIsNotEmpty(Shapes.create(box), shapeFrom(part, false), BooleanOp.AND)) {
                MiniBlockEntity.enterEndPortal(level, part, entity);
            }
            return;
        }
        if (MiniBlockEntity.isPortal(block)) {
            return;
        }
        SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            block.entityInside(level, pos, entity);
            return null;
        });
    }

    public void stepOn(Entity entity) {
        BlockState block = block();
        if (level == null || block.isAir()) {
            return;
        }
        SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            block.getBlock().stepOn(level, pos, block, entity);
            return null;
        });
    }

    /** False if there is no block. */
    public boolean fallOn(Entity entity, float fallDistance) {
        BlockState block = block();
        if (level == null || block.isAir()) {
            return false;
        }
        SlotView.run(level, SlotView.Kind.LARGE, worldPosition, 0, 0, 0, pos -> {
            block.getBlock().fallOn(level, block, pos, entity, fallDistance);
            return null;
        });
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LargeBlockEntity entity) {
        // A piston moved the block away
        if (entity.isEmpty()) {
            entity.removeWhole();
            return;
        }
        if (!entity.placeholdersChecked) {
            // Structures and commands may not set the placeholder states
            entity.placeholdersChecked = true;
            entity.syncPlaceholders();
        }
        // As often as any one block in a section
        int randomTickSpeed = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        RandomSource random = level.getRandom();
        BlockState block = entity.block();
        if (randomTickSpeed > 0 && random.nextInt(SECTION_BLOCKS) < randomTickSpeed
                && (block.isRandomlyTicking() || block.getFluidState().isRandomlyTicking())) {
            SlotView.run(level, SlotView.Kind.LARGE, pos, 0, 0, 0, at -> {
                if (block.isRandomlyTicking()) {
                    block.randomTick((ServerLevel) level, at, random);
                }
                if (block.getFluidState().isRandomlyTicking()) {
                    block.getFluidState().randomTick(level, at, random);
                }
                return null;
            });
        }
        entity.tickSlotEntities();
        LargeLight.tick(level, pos, entity.lightToSpread());
    }

    /** Ticks the block's own block entity and spawns its particles. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, LargeBlockEntity entity) {
        entity.tickSlotEntities();
        LargeLight.tick(level, pos, entity.lightToSpread());
        BlockState block = entity.block();
        RandomSource random = level.getRandom();
        if (!block.isAir() && random.nextFloat() < ANIMATE_CHANCE
                && level.hasNearbyAlivePlayer(pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, ANIMATE_RANGE)) {
            SlotView.run(level, SlotView.Kind.LARGE, pos, 0, 0, 0, at -> {
                block.getBlock().animateTick(block, level, at, random);
                return null;
            });
        }
    }
}
