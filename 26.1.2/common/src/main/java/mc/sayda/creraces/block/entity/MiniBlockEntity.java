package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.block.MiniBlock;
import mc.sayda.creraces.block.scaled.SlotLight;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.ISleepSlotTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/** A 4x4x4 grid of mini blocks inside one real block. Slot index: x + 4*y + 16*z, each from 0 to 3 */
@SuppressWarnings("null")
public class MiniBlockEntity extends SlotHolderEntity implements SlotLight.Lit {
    public static final int SIZE = 4;
    public static final int TOTAL = SIZE * SIZE * SIZE;

    private boolean hostStateChecked;

    // Particles as often as a normal block near the player
    private static final float ANIMATE_CHANCE = 667f / (32 * 32 * 32) + 667f / (64 * 64 * 64);
    private static final double ANIMATE_RANGE = 32.0;
    private static final int SECTION_BLOCKS = 16 * 16 * 16;

    private VoxelShape cachedOutlineShape = null;
    private VoxelShape cachedCollisionShape = null;
    // Sky light in levels, block light in hundredths of a level, see SlotLight
    private final byte[] skyLight = new byte[TOTAL];
    private final short[] blockLight = new short[TOTAL];
    // Light and openness of the real blocks on each side, as last seen by SlotLight
    private long realLightAround = -1;
    // One bit per slot that shows its full-size texture
    private long fullScaleSlots;
    private boolean brokenInCreative;
    private long lastUseTime = -1;

    public MiniBlockEntity(BlockPos pos, BlockState state) {
        super(resolveEntityType(), pos, state, SlotView.Kind.MINI);
    }

    /** Null if the type isn't registered yet. */
    private static BlockEntityType<MiniBlockEntity> resolveEntityType() {
        var supplier = ModBlocks.MINI_BLOCK_ENTITY;
        return supplier != null ? supplier.get() : null;
    }

    public static int toIndex(int x, int y, int z) {
        return x + SIZE * y + SIZE * SIZE * z;
    }

    /** Turns the fraction of a coordinate into a slot from 0 to 3. */
    public static int clampSlot(double frac) {
        double f = ((frac % 1.0) + 1.0) % 1.0;
        return Math.min((int) (f * SIZE), SIZE - 1);
    }

    /** The slot that was hit, not the one in front of it. */
    public static Vec3i slotHit(BlockHitResult hit) {
        Vec3 face = hit.getDirection().getUnitVec3();
        Vec3 inside = hit.getLocation().subtract(face.scale(0.005));
        return new Vec3i(clampSlot(inside.x), clampSlot(inside.y), clampSlot(inside.z));
    }

    /** A bit further toward the foot than in vanilla. */
    @Override
    public Vec3 sleepSpot(int slot) {
        return computeBedSleepPosition(worldPosition, getSlot(slot), slotX(slot), slotY(slot), slotZ(slot));
    }

    public static Vec3 computeBedSleepPosition(BlockPos hostPos, BlockState bedState, int x, int y, int z) {
        double scale = 1.0 / SIZE;
        Direction facing = bedState.getValue(BedBlock.FACING);
        BedPart part = bedState.getValue(BedBlock.PART);

        double subBlockX = (x * scale) + (scale / 2.0);
        double subBlockY = (y * scale);
        double subBlockZ = (z * scale) + (scale / 2.0);
        double bedPillowHeight = 0.6875 * scale;

        // 1.175 slots from the head's centre towards the foot, tuned by eye
        if (part == BedPart.HEAD) {
            subBlockX += facing.getOpposite().getStepX() * (scale * 1.175);
            subBlockZ += facing.getOpposite().getStepZ() * (scale * 1.175);
        } else {
            subBlockX += facing.getOpposite().getStepX() * (scale * 0.175);
            subBlockZ += facing.getOpposite().getStepZ() * (scale * 0.175);
        }

        return new Vec3(
                hostPos.getX() + subBlockX,
                hostPos.getY() + subBlockY + bedPillowHeight,
                hostPos.getZ() + subBlockZ);
    }

    /**
     * Sets a slot directly, without placement or removal code. Also drops the slot's old block
     * entity. For vanilla behaviour use SlotView.
     */
    public void setSlot(int x, int y, int z, @Nullable BlockState state) {
        setSlot(x, y, z, state, true);
    }

    public void setSlot(int x, int y, int z, @Nullable BlockState state, boolean triggerUpdate) {
        BlockState prev = getSlot(x, y, z);
        if (writeSlot(x, y, z, state, triggerUpdate)) {
            settleSlotEntity(toIndex(x, y, z), prev, getSlot(x, y, z), null);
            removeIfEmpty();
        }
    }

    /** Set by Mini Build: Special. */
    public boolean isFullScale(int x, int y, int z) {
        return (fullScaleSlots & (1L << toIndex(x, y, z))) != 0;
    }

    public void setFullScale(int x, int y, int z, boolean fullScale) {
        long bit = 1L << toIndex(x, y, z);
        long updated = fullScale ? fullScaleSlots | bit : fullScaleSlots & ~bit;
        if (updated == fullScaleSlots) {
            return;
        }
        fullScaleSlots = updated;
        renderVersion++;
        setChanged();
        sendSlotsChanged();
    }

    /**
     * Level.sendBlockUpdated without the collision shape check, which would rebuild the shape for
     * every slot a piston moves.
     */
    public void sendSlotsChanged() {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().blockChanged(worldPosition);
            serverLevel.getPathTypeCache().invalidate(worldPosition);
        } else if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** For SlotView, which takes care of the block entity and empty mini blocks itself. */
    public void setSlotKeepingHost(int x, int y, int z, BlockState state) {
        writeSlot(x, y, z, state, true);
    }

    private boolean writeSlot(int x, int y, int z, @Nullable BlockState state, boolean triggerUpdate) {
        int idx = toIndex(x, y, z);
        if (idx < 0 || idx >= TOTAL)
            return false;

        BlockState prev = putSlot(idx, state);
        BlockState written = slots.get(idx);
        if (level != null) {
            SlotLight.slotChanged(level, worldPosition, idx, prev, written);
        }
        if (written.isAir()) {
            // Reset for a new or removed block, kept when it changes in place, like grass to dirt
            fullScaleSlots &= ~(1L << idx);
        }

        setChanged();
        invalidateShapes();
        if (level != null && triggerUpdate) {
            sendSlotsChanged();
            if (!level.isClientSide()) {
                // Before the updates, so neighbours see the new light and signal
                syncHostState();
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
        }
        return true;
    }

    /**
     * Removes the mini block once it is empty. Neighbours already heard about each slot, see
     * SlotView.removeHolderBlock.
     */
    public void removeIfEmpty() {
        if (level != null && !level.isClientSide() && isEmpty() && !isRemoved()) {
            SlotView.removeHolderBlock(level, worldPosition, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        SlotLight.hostAdded(level, this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            SlotLight.hostRemoved(level, this);
        }
    }

    /** Makes the slots drop nothing. */
    public void markBrokenInCreative() {
        brokenInCreative = true;
    }

    /**
     * The whole mini block is being removed, except by commands. Every slot drops its silk touch
     * loot and runs its own removal code, so chests still spill their contents.
     */
    @Override
    public void preRemoveSideEffects(BlockPos hostPos, BlockState hostState) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack tool = takingTool(serverLevel);
        for (int i = 0; i < TOTAL; i++) {
            BlockState state = slots.get(i);
            if (!state.isAir()) {
                SlotView.run(level, worldPosition, i % SIZE, i / SIZE % SIZE, i / (SIZE * SIZE), pos -> {
                    BlockEntity entity = level.getBlockEntity(pos);
                    if (!brokenInCreative) {
                        for (ItemStack drop : Block.getDrops(state, serverLevel, pos, entity, null, tool)) {
                            Block.popResource(level, pos, drop);
                        }
                    }
                    if (entity != null) {
                        entity.preRemoveSideEffects(pos, state);
                    }
                    state.affectNeighborsAfterRemoval(serverLevel, pos, false);
                    return null;
                });
            }
        }
    }

    /** Silk touch shears, which make nearly every block drop itself. */
    public static ItemStack takingTool(ServerLevel level) {
        ItemStack tool = new ItemStack(Items.SHEARS);
        tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        return tool;
    }

    /** Updates light, redstone, path finding and solidity in the block state. */
    private void syncHostState() {
        BlockState host = getBlockState();
        if (!host.is(ModBlocks.MINI_BLOCK.get())) {
            return;
        }
        int lightSources = 0;
        boolean signalSource = false;
        for (BlockState state : slots) {
            if (state.getLightEmission() > 0) {
                lightSources++;
            }
            signalSource |= state.isSignalSource();
        }
        int light = Math.min(lightSources * CreRacesConfig.MINI_BLOCK_LIGHT_PER_TORCH.get(),
                CreRacesConfig.MINI_BLOCK_MAX_LIGHT.get());
        VoxelShape collision = getOrCreateShape(true, level);
        BlockState updated = host.setValue(MiniBlock.LIGHT, light).setValue(MiniBlock.REDSTONE, signalSource)
                .setValue(MiniBlock.BLOCKS_PATHS, SlotView.blocksPaths(collision))
                .setValue(MiniBlock.SOLID, SlotView.isSolid(collision));
        if (updated != host) {
            level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
        }
    }

    /** The coordinates may reach into a neighbouring mini block. */
    public static BlockState getSlotGlobal(Level level, BlockPos host, int sx, int sy, int sz) {
        int mx = host.getX() * SIZE + sx;
        int my = host.getY() * SIZE + sy;
        int mz = host.getZ() * SIZE + sz;
        BlockPos targetHost = new BlockPos(Math.floorDiv(mx, SIZE), Math.floorDiv(my, SIZE), Math.floorDiv(mz, SIZE));
        if (level.getBlockEntity(targetHost) instanceof MiniBlockEntity mini) {
            return mini.getSlot(Math.floorMod(mx, SIZE), Math.floorMod(my, SIZE), Math.floorMod(mz, SIZE));
        }
        BlockState hostState = level.getBlockState(targetHost);
        return hostState.isAir() || hostState.canBeReplaced() ? Blocks.AIR.defaultBlockState() : hostState;
    }

    public void invalidateShapes() {
        this.cachedOutlineShape = null;
        this.cachedCollisionShape = null;
        this.renderVersion++;
        if (level != null && level.isClientSide()) {
            redrawMiniNeighbours();
            redrawNeighbours();
        }
    }

    /** Redraws the mini blocks around, whose faces this one may cover and whose fluids slope toward its slots. */
    private void redrawMiniNeighbours() {
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            if (!pos.equals(worldPosition) && level.getBlockEntity(pos) instanceof MiniBlockEntity neighbour
                    && (pos.distManhattan(worldPosition) == 1 || neighbour.holdsFluid())) {
                neighbour.renderVersion++;
            }
        }
    }

    private boolean holdsFluid() {
        for (int i = 0; i < TOTAL; i++) {
            if (!slots.get(i).getFluidState().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Kept up to date by SlotLight. */
    @Override
    public int getSlotLight(int index, boolean sky) {
        return sky ? skyLight[index] : blockLight[index];
    }

    @Override
    public void setSlotLight(int index, boolean sky, int light) {
        if (sky) {
            skyLight[index] = (byte) light;
        } else {
            blockLight[index] = (short) light;
        }
    }

    /** Slots only give off block light, never sky light. */
    @Override
    public int ownLight(int index, boolean sky) {
        return sky ? 0 : slots.get(index).getLightEmission();
    }

    @Override
    public long swapRealLightAround(long light) {
        long before = realLightAround;
        realLightAround = light;
        return before;
    }

    public long getLastUseTime() {
        return lastUseTime;
    }

    public void setLastUseTime(long lastUseTime) {
        this.lastUseTime = lastUseTime;
    }

    public VoxelShape getOrCreateShape(boolean isCollision, BlockGetter level) {
        if (isCollision) {
            if (cachedCollisionShape == null) {
                cachedCollisionShape = computeShape(true, level);
            }
            return cachedCollisionShape;
        }
        if (cachedOutlineShape == null) {
            cachedOutlineShape = computeShape(false, level);
        }
        return cachedOutlineShape;
    }

    /**
     * The shapes of all slots, scaled down. Read through SlotView for blocks with a random offset
     * or a shape that depends on their neighbours.
     */
    private VoxelShape computeShape(boolean isCollision, BlockGetter level) {
        if (level == null) {
            return MiniBlock.BOX;
        }
        BlockGetter view = this.level != null ? this.level : level;
        VoxelShape combined = Shapes.empty();
        for (int z = 0; z < SIZE; z++) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    VoxelShape slotShape = slotShape(x, y, z, isCollision, view);
                    if (!slotShape.isEmpty()) {
                        combined = Shapes.or(combined, slotShape);
                    }
                }
            }
        }
        return combined.isEmpty() ? MiniBlock.BOX : combined.optimize();
    }

    /** One slot's shape, scaled down and in place. */
    public VoxelShape slotShape(int x, int y, int z, boolean isCollision, BlockGetter view) {
        BlockState slotState = getSlot(x, y, z);
        if (slotState.isAir()) {
            return Shapes.empty();
        }
        BlockPos at = this.level != null ? SlotView.virtualPos(this.level, worldPosition, x, y, z) : worldPosition;
        VoxelShape shape = isCollision ? slotState.getCollisionShape(view, at) : slotState.getShape(view, at);
        float scale = 1f / SIZE;
        return scaleShape(shape, scale).move(x * scale, y * scale, z * scale);
    }

    private static VoxelShape scaleShape(VoxelShape shape, double scale) {
        final VoxelShape[] result = { Shapes.empty() };
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
            VoxelShape box = Shapes.box(x1 * scale, y1 * scale, z1 * scale, x2 * scale, y2 * scale, z2 * scale);
            result[0] = Shapes.or(result[0], box);
        });
        return result[0];
    }

    /**
     * Passes an update from a real block on to the slots facing it, for redstone. Without a known
     * source (see NeighbourSource) every face is updated. Shape updates go through
     * onNeighbourShapeChanged.
     */
    public void onNeighbourChanged(Block neighbourBlock, @Nullable BlockPos neighbourPos,
            @Nullable Orientation orientation) {
        // Slots in neighbouring mini blocks update each other directly
        if (level == null || level.isClientSide()
                || (neighbourPos != null && level.getBlockState(neighbourPos).is(ModBlocks.MINI_BLOCK.get()))) {
            return;
        }
        List<Direction> faces = neighbourPos == null ? List.of(Direction.values())
                : List.of(Direction.getNearest(neighbourPos.subtract(worldPosition), null));
        for (Direction face : faces) {
            forEachFaceSlot(face, (x, y, z) -> {
                BlockState state = getSlot(x, y, z);
                // A slot's own code may have emptied the mini block
                if (!isRemoved() && !state.isAir()) {
                    SlotView.run(level, worldPosition, x, y, z, pos -> {
                        state.handleNeighborChanged(level, pos, neighbourBlock, orientation, false);
                        return null;
                    });
                }
            });
        }
    }

    /**
     * Updates the shapes of the slots facing a changed real block, for fences and observers. They
     * never break from this.
     */
    public void onNeighbourShapeChanged(Direction face, BlockPos neighbourPos) {
        if (level == null || level.isClientSide() || level.getBlockState(neighbourPos).is(ModBlocks.MINI_BLOCK.get())) {
            return;
        }
        forEachFaceSlot(face, (x, y, z) -> {
            BlockState state = getSlot(x, y, z);
            if (isRemoved() || state.isAir()) {
                return;
            }
            SlotView.run(level, worldPosition, x, y, z, pos -> {
                BlockPos beside = pos.relative(face);
                BlockState updated = state.updateShape(level, level, pos, face, beside, level.getBlockState(beside),
                        level.getRandom());
                if (!updated.isAir() && updated != state) {
                    level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
                }
                return null;
            });
        });
    }

    /**
     * Runs the effects of the slots an entity touches, such as pressure plates and fire. End
     * portals work, other portals are only for looks.
     */
    public void entityInside(Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (level == null || occupiedCount == 0) {
            return;
        }
        AABB box = entity.getBoundingBox();
        double width = 1.0 / SIZE;
        for (int i = 0; i < TOTAL && !isRemoved(); i++) {
            BlockState state = slots.get(i);
            if (state.isAir() || isPortal(state) && !isEndPortal(state)) {
                continue;
            }
            int x = i % SIZE;
            int y = i / SIZE % SIZE;
            int z = i / (SIZE * SIZE);
            double minX = worldPosition.getX() + x * width;
            double minY = worldPosition.getY() + y * width;
            double minZ = worldPosition.getZ() + z * width;
            if (!box.intersects(minX, minY, minZ, minX + width, minY + width, minZ + width)) {
                continue;
            }
            if (isEndPortal(state)) {
                if (reachesInto(box, state, x, y, z)) {
                    enterEndPortal(level, worldPosition, entity);
                }
            } else {
                SlotView.run(level, worldPosition, x, y, z, pos -> {
                    insideSlot(level, pos, state, entity, effectApplier, isPrecise);
                    return null;
                });
            }
        }
    }

    /** The block's effect, then its fluid's. */
    static void insideSlot(Level level, BlockPos pos, BlockState state, Entity entity,
            InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        state.entityInside(level, pos, entity, effectApplier, isPrecise);
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            fluid.entityInside(level, pos, entity, effectApplier);
        }
    }

    // Same check as an end portal's, at slot scale
    private boolean reachesInto(AABB box, BlockState state, int x, int y, int z) {
        double width = 1.0 / SIZE;
        VoxelShape shape = SlotView.run(level, worldPosition, x, y, z, pos -> state.getShape(level, pos));
        for (AABB piece : shape.toAabbs()) {
            AABB real = new AABB((x + piece.minX) * width, (y + piece.minY) * width, (z + piece.minZ) * width,
                    (x + piece.maxX) * width, (y + piece.maxY) * width, (z + piece.maxZ) * width)
                    .move(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            if (real.intersects(box)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPortal(BlockState state) {
        return state.getBlock() instanceof Portal;
    }

    public static boolean isEndPortal(BlockState state) {
        return state.getBlock() instanceof EndPortalBlock;
    }

    /** Same as EndPortalBlock.entityInside, but from the real position. */
    public static void enterEndPortal(Level level, BlockPos real, Entity entity) {
        if (!entity.canUsePortal(false)) {
            return;
        }
        if (!level.isClientSide() && level.dimension() == Level.END && entity instanceof ServerPlayer player
                && !player.seenCredits) {
            player.showEndCredits();
            return;
        }
        entity.setAsInsidePortal((EndPortalBlock) Blocks.END_PORTAL, real);
    }

    /**
     * The strongest signal on one face, for MiniBlock.getSignal. {@code direction} points from the
     * asking block to here.
     */
    public int faceSignal(Direction direction, boolean direct) {
        if (level == null) {
            return 0;
        }
        int[] strongest = { 0 };
        forEachFaceSlot(direction.getOpposite(), (x, y, z) -> {
            BlockState state = getSlot(x, y, z);
            if (strongest[0] < 15 && state.isSignalSource()) {
                int signal = SlotView.run(level, worldPosition, x, y, z, pos -> direct
                        ? state.getDirectSignal(level, pos, direction)
                        : state.getSignal(level, pos, direction));
                strongest[0] = Math.max(strongest[0], signal);
            }
        });
        return strongest[0];
    }

    private interface SlotAction {
        void accept(int x, int y, int z);
    }

    private static void forEachFaceSlot(Direction face, SlotAction action) {
        int edge = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? SIZE - 1 : 0;
        for (int a = 0; a < SIZE; a++) {
            for (int b = 0; b < SIZE; b++) {
                switch (face.getAxis()) {
                    case X -> action.accept(edge, a, b);
                    case Y -> action.accept(a, edge, b);
                    case Z -> action.accept(a, b, edge);
                }
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, MiniBlockEntity entity) {
        // Emptied through SlotView, for example by a piston
        if (entity.isEmpty()) {
            entity.removeIfEmpty();
            return;
        }
        if (!entity.hostStateChecked) {
            // The saved state may not match the slots
            entity.hostStateChecked = true;
            entity.syncHostState();
        }
        int randomTickSpeed = ((ServerLevel) level).getGameRules().get(GameRules.RANDOM_TICK_SPEED);
        if (randomTickSpeed > 0) {
            entity.randomTickSlots((ServerLevel) level, randomTickSpeed);
        }
        entity.tickSlotEntities();
    }

    /** Ticks slot block entities and spawns particles. */
    public static void clientTick(Level level, BlockPos pos, BlockState blockState, MiniBlockEntity entity) {
        entity.tickSlotEntities();
        if (level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ANIMATE_RANGE)) {
            entity.animateSlots(level);
        }
    }

    private void animateSlots(Level level) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < TOTAL; i++) {
            BlockState state = slots.get(i);
            if (!state.isAir() && random.nextFloat() < ANIMATE_CHANCE) {
                SlotView.run(level, worldPosition, i % SIZE, i / SIZE % SIZE, i / (SIZE * SIZE), pos -> {
                    state.getBlock().animateTick(state, level, pos, random);
                    return null;
                });
            }
        }
    }

    /** Random ticks for the slots, each as often as a normal block gets them. */
    private void randomTickSlots(ServerLevel level, int randomTickSpeed) {
        RandomSource random = level.getRandom();
        for (int pick = 0; pick < randomTickSpeed && !isRemoved(); pick++) {
            int i = random.nextInt(SECTION_BLOCKS);
            if (i >= TOTAL) {
                continue;
            }
            BlockState state = slots.get(i);
            FluidState fluid = state.getFluidState();
            boolean blockTicks = state.isRandomlyTicking();
            boolean fluidTicks = fluid.isRandomlyTicking();
            if (blockTicks || fluidTicks) {
                SlotView.run(level, worldPosition, i % SIZE, i / SIZE % SIZE, i / (SIZE * SIZE), pos -> {
                    if (blockTicks) {
                        state.randomTick(level, pos, random);
                    }
                    if (fluidTicks) {
                        fluid.randomTick(level, pos, random);
                    }
                    return null;
                });
            }
        }
    }

    /**
     * Uses one slot through SlotView, the way vanilla would. Buckets, beds, respawn anchors and
     * lodestones are handled here because they need the real position.
     */
    public InteractionResult handleSlotUse(Player player, InteractionHand hand, int sx, int sy, int sz,
            Direction face, Vec3 hit) {
        if (level == null)
            return InteractionResult.PASS;

        BlockState slotState = getSlot(sx, sy, sz);
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide()) {
            // The client only predicts vanilla's part
            if (slotState.isAir()) {
                return InteractionResult.PASS;
            }
            return hasOwnHandling(slotState, held) ? InteractionResult.SUCCESS
                    : useLikeVanilla(player, hand, held, sx, sy, sz, face, hit);
        }
        if (slotState.isAir()) {
            return useBucket(level, worldPosition, player, hand, sx, sy, sz, face, hit) ? InteractionResult.SUCCESS
                    : InteractionResult.PASS;
        }

        Block block = slotState.getBlock();
        int slotIdx = toIndex(sx, sy, sz);
        if (block instanceof BedBlock) {
            if (player instanceof ISleepSlotTracker tracker) {
                tracker.creraces$setSleepSlot(slotIdx);
            }
            player.startSleepInBed(worldPosition);
            return InteractionResult.SUCCESS;
        }
        if (block instanceof RespawnAnchorBlock) {
            return useRespawnAnchor(slotState, player, held, sx, sy, sz);
        }
        if (block == Blocks.LODESTONE) {
            return useLodestone(held);
        }
        // The block goes first, so a bucket fills a cauldron instead of pouring
        InteractionResult result = useLikeVanilla(player, hand, held, sx, sy, sz, face, hit);
        if (!result.consumesAction() && useBucket(level, worldPosition, player, hand, sx, sy, sz, face, hit)) {
            return InteractionResult.SUCCESS;
        }
        return result;
    }

    private static boolean hasOwnHandling(BlockState slotState, ItemStack held) {
        Block block = slotState.getBlock();
        return block instanceof BedBlock || block instanceof RespawnAnchorBlock || block == Blocks.LODESTONE
                || held.getItem() instanceof BucketItem;
    }

    /** The block's own use first, then the item's. Sneaking with an item skips the block. */
    private InteractionResult useLikeVanilla(Player player, InteractionHand hand, ItemStack held,
            int sx, int sy, int sz, Direction face, Vec3 hit) {
        return SlotView.run(level, worldPosition, sx, sy, sz, pos -> {
            Vec3 virtualHit = SlotView.toVirtual(level, worldPosition, hit);
            BlockHitResult hitResult = new BlockHitResult(virtualHit, face, pos, false);
            boolean useBlock = !player.isSecondaryUseActive()
                    || (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty());
            if (useBlock) {
                InteractionResult blockResult = useBlockLikeVanilla(level.getBlockState(pos), player, hand, held,
                        hitResult);
                if (blockResult.consumesAction()) {
                    return blockResult;
                }
            }
            // Blocks are placed by the mini build code
            if (held.isEmpty() || held.getItem() instanceof BlockItem
                    || player.getCooldowns().isOnCooldown(held)) {
                return InteractionResult.PASS;
            }
            // Creative mode doesn't use up items
            UseOnContext context = new UseOnContext(player, hand, hitResult);
            if (!player.isCreative()) {
                return held.useOn(context);
            }
            int count = held.getCount();
            InteractionResult result = held.useOn(context);
            held.setCount(count);
            return result;
        });
    }

    private InteractionResult useBlockLikeVanilla(BlockState state, Player player, InteractionHand hand,
            ItemStack held, BlockHitResult hitResult) {
        InteractionResult itemResult = state.useItemOn(held, level, player, hand, hitResult);
        if (itemResult.consumesAction()) {
            return itemResult;
        }
        if (itemResult instanceof InteractionResult.TryEmptyHandInteraction && hand == InteractionHand.MAIN_HAND) {
            return state.useWithoutItem(level, player, hitResult);
        }
        return InteractionResult.PASS;
    }

    /**
     * Vanilla's bucket code on a slot: scoops up its fluid, waterlogs it, or pours next to it. The
     * host may still be empty, pouring makes a mini block there.
     */
    public static boolean useBucket(Level level, BlockPos host, Player player, InteractionHand hand,
            int sx, int sy, int sz, Direction face, Vec3 hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.mayBuild() || !(held.getItem() instanceof BucketItem bucket)) {
            return false;
        }
        return SlotView.run(level, host, sx, sy, sz, pos -> {
            BlockState slotState = level.getBlockState(pos);
            if (held.is(Items.BUCKET)) {
                if (!(slotState.getBlock() instanceof BucketPickup pickup)) {
                    return false;
                }
                ItemStack filled = pickup.pickupBlock(player, level, pos, slotState);
                if (filled.isEmpty()) {
                    return false;
                }
                pickup.getPickupSound().ifPresent(sound -> level.playSound(null, player.getX(), player.getY(),
                        player.getZ(), sound, SoundSource.BLOCKS, 1.0f, 1.0f));
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, filled));
                return true;
            }
            BlockHitResult hitResult = new BlockHitResult(SlotView.toVirtual(level, host, hit), face, pos, false);
            boolean intoSlot = slotState.isAir() || slotState.getBlock() instanceof LiquidBlockContainer;
            BlockPos target = intoSlot ? pos : pos.relative(face);
            if (!bucket.emptyContents(player, level, target, hitResult)) {
                return false;
            }
            bucket.checkExtraContent(player, level, held, target);
            player.setItemInHand(hand, BucketItem.getEmptySuccessItem(held, player));
            return true;
        });
    }

    private InteractionResult useLodestone(ItemStack held) {
        if (!held.is(Items.COMPASS)) {
            return InteractionResult.PASS;
        }
        bindCompass(level, held, worldPosition);
        level.playSound(null, worldPosition, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS, 1.0f, 1.0f);
        return InteractionResult.SUCCESS;
    }

    /** Binds to the real position. */
    public static void bindCompass(Level level, ItemStack compass, BlockPos pos) {
        compass.set(DataComponents.LODESTONE_TRACKER,
                new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), pos)), true));
    }

    private InteractionResult useRespawnAnchor(BlockState slotState, Player player, ItemStack held,
            int sx, int sy, int sz) {
        int charge = slotState.getValue(RespawnAnchorBlock.CHARGE);
        if (!held.is(Items.GLOWSTONE) || charge >= 4) {
            return InteractionResult.PASS;
        }
        setSlot(sx, sy, sz, slotState.setValue(RespawnAnchorBlock.CHARGE, charge + 1));
        if (!player.getAbilities().instabuild) held.shrink(1);
        level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0f, 1.0f);
        setChanged();
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void writeSlots(ValueOutput output) {
        super.writeSlots(output);
        if (fullScaleSlots != 0) {
            output.putLong("fullScale", fullScaleSlots);
        }
    }

    @Override
    protected void slotsLoaded(ValueInput input, BlockState[] before) {
        fullScaleSlots = input.getLongOr("fullScale", 0L);
        invalidateShapes();
        if (level != null) {
            // Updates always carry every slot, so only light the ones that changed
            for (int i = 0; i < before.length; i++) {
                SlotLight.slotChanged(level, worldPosition, i, before[i], slots.get(i));
            }
        }
    }
}
