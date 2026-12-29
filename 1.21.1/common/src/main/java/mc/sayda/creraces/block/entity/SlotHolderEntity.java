package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.mixin.BlockEntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Base of mini and large blocks. Holds the slots, their block entities and scheduled ticks.
 * SlotView shows the slots as full-size blocks in virtual space.
 */
public abstract class SlotHolderEntity extends BlockEntity implements SlotView.SlotHolder {
    /** Set by NeoForge. */
    public static LoaderBlockEntities loaderBlockEntities = new LoaderBlockEntities() {
    };

    /** NeoForge's block entity calls that vanilla doesn't have. */
    public interface LoaderBlockEntities {
        default void loaded(BlockEntity entity) {
        }

        default void chunkUnloaded(BlockEntity entity) {
        }
    }

    // A scheduled block or fluid tick
    public record SlotTick(int slot, Object type, long triggerTick, int priority, long subTickOrder) {
    }

    /** A due tick and its holder. */
    public record DueTick(SlotView.SlotHolder host, SlotTick tick) {
    }

    private final SlotView.Kind kind;
    private final int size;
    protected final int total;
    protected final NonNullList<BlockState> slots;
    protected int occupiedCount = 0;
    // By slot index. They sit at their slot's virtual position, so their own code works unchanged
    protected final BlockEntity[] slotEntities;
    // Whether onLoad has been called; new slot block entities get it right away after that
    protected boolean loaded;
    // The server's cell number, on the client
    private long syncedCell = -1;
    // Goes up when the slots look different, for the renderer
    protected long renderVersion = 0;
    // Goes up when the slots' light changes, the renderer may lag behind a few frames
    private long lightVersion = 0;
    // The renderer's mesh. Client only, an Object so the server doesn't load the class
    @Nullable
    private Object renderCache;

    // Scheduled ticks, such as a button popping back up
    private final List<SlotTick> slotTicks = new ArrayList<>();
    // Loaded ticks store the time left until the level is known, like vanilla's chunks. The game
    // time can be behind after a crash
    private boolean slotTicksAwaitLevel;

    protected SlotHolderEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, SlotView.Kind kind) {
        super(type, pos, state);
        this.kind = kind;
        this.size = kind.slotsPerSide;
        this.total = size * size * size;
        this.slots = NonNullList.withSize(total, Blocks.AIR.defaultBlockState());
        this.slotEntities = new BlockEntity[total];
    }

    @Override
    public SlotView.Kind kind() {
        return kind;
    }

    @Override
    public BlockPos hostPos() {
        return getBlockPos();
    }

    @Override
    public boolean isHolderRemoved() {
        return isRemoved();
    }

    @Override
    public void markHolderChanged() {
        setChanged();
    }

    protected int slotX(int index) {
        return index % size;
    }

    protected int slotY(int index) {
        return index / size % size;
    }

    protected int slotZ(int index) {
        return index / (size * size);
    }

    /** See Kind.toIndex. */
    public BlockState getSlot(int index) {
        return slots.get(index);
    }

    @Override
    public BlockState getSlot(int x, int y, int z) {
        if (x < 0 || x >= size || y < 0 || y >= size || z < 0 || z >= size) {
            return Blocks.AIR.defaultBlockState();
        }
        return slots.get(kind.toIndex(x, y, z));
    }

    public boolean isEmpty() {
        return occupiedCount <= 0;
    }

    /** The first slot with a bed, or -1. */
    public int findBedSlot() {
        for (int i = 0; i < total; i++) {
            if (slots.get(i).getBlock() instanceof BedBlock) {
                return i;
            }
        }
        return -1;
    }

    /** Where a sleeper gets up and which way they face. */
    public record BedExit(Vec3 position, float yaw) {
    }

    /** Finds the spot to get up from a bed, with vanilla's search in virtual space. Null if the slot has no bed. */
    @Nullable
    public BedExit bedExit(int slot, EntityType<?> type, float yaw) {
        BlockState bed = getSlot(slot);
        Level world = level;
        if (world == null || !(bed.getBlock() instanceof BedBlock)) {
            return null;
        }
        Direction facing = bed.getValue(BedBlock.FACING);
        return SlotView.run(world, kind, worldPosition, slotX(slot), slotY(slot), slotZ(slot), pos -> {
            // Vanilla searches from the head
            BlockPos head = bed.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(facing);
            Vec3 spot = BedBlock.findStandUpPosition(type, world, head, facing, yaw)
                    .orElseGet(() -> Vec3.upFromBottomCenterOf(head.above(), 0.1));
            Vec3 look = Vec3.atBottomCenterOf(head).subtract(spot).normalize();
            float facingYaw = (float) Mth.wrapDegrees(Math.toDegrees(Mth.atan2(look.z, look.x)) - 90.0);
            Vec3 real = SlotView.toReal(world, spot.x, spot.y, spot.z);
            return real == null ? null : new BedExit(real, facingYaw);
        });
    }

    public Vec3 sleepSpot(int slot) {
        Level world = level;
        Vec3 spot = world == null ? null : SlotView.run(world, kind, worldPosition, slotX(slot), slotY(slot),
                slotZ(slot), pos -> SlotView.toReal(world, pos.getX() + 0.5, pos.getY() + 0.6875, pos.getZ() + 0.5));
        return spot != null ? spot : Vec3.atBottomCenterOf(worldPosition);
    }

    /** Includes empty slots. */
    public int slotCount() {
        return total;
    }

    public void forEachOccupied(SlotConsumer consumer) {
        for (int i = 0; i < total; i++) {
            BlockState state = slots.get(i);
            if (!state.isAir()) {
                consumer.accept(slotX(i), slotY(i), slotZ(i), state);
            }
        }
    }

    @FunctionalInterface
    public interface SlotConsumer {
        void accept(int x, int y, int z, BlockState state);
    }

    public long getRenderVersion() {
        return renderVersion;
    }

    @Nullable
    public Object getRenderCache() {
        return renderCache;
    }

    public void setRenderCache(@Nullable Object renderCache) {
        this.renderCache = renderCache;
    }

    public long getLightVersion() {
        return lightVersion;
    }

    /** Redraws right away. */
    public void redraw() {
        renderVersion++;
    }

    /** Redraws with new light, maybe a few frames late (see LightRebuilds). */
    public void relight() {
        lightVersion++;
    }

    /** Client only: redraws the holders whose corner shading depends on this one. */
    protected void redrawNeighbours() {
        if (level == null || !level.isClientSide()) {
            return;
        }
        int side = kind().blocksPerSide;
        for (BlockPos offset : BlockPos.betweenClosed(-1, -1, -1, 1, 1, 1)) {
            if (!offset.equals(BlockPos.ZERO) && level.getBlockEntity(worldPosition.offset(offset.getX() * side,
                    offset.getY() * side, offset.getZ() * side)) instanceof SlotHolderEntity neighbour
                    && cornersShaded(neighbour.kind())) {
                neighbour.redraw();
            }
        }
    }

    private static boolean cornersShaded(SlotView.Kind kind) {
        return kind == SlotView.Kind.LARGE ? CreRacesConfig.LARGE_CORNER_SHADING.get()
                : CreRacesConfig.MINI_CORNER_SHADING.get();
    }

    /** Puts a block in a slot and returns the old one. */
    protected BlockState putSlot(int index, @Nullable BlockState state) {
        BlockState previous = slots.get(index);
        BlockState written = state == null || state.isAir() ? Blocks.AIR.defaultBlockState() : state;
        if (previous.isAir() != written.isAir()) {
            occupiedCount += written.isAir() ? -1 : 1;
        }
        slots.set(index, written);
        BlockEntity entity = slotEntities[index];
        if (entity != null && written.is(entity.getBlockState().getBlock())) {
            entity.setBlockState(written);
        }
        return previous;
    }

    // ---- Slot block entities ----

    @Nullable
    @Override
    public BlockEntity getSlotEntity(int index) {
        return slotEntities[index];
    }

    /**
     * Updates a slot's block entity after its block changed, like a chunk does. Never drops
     * contents, onRemove already did.
     */
    @Override
    public void settleSlotEntity(int index, BlockState old, BlockState state, @Nullable BlockPos virtualPos) {
        BlockEntity entity = slotEntities[index];
        if (entity != null && !state.is(old.getBlock())) {
            removeSlotEntity(index);
            entity = null;
        }
        if (!state.hasBlockEntity() || !(state.getBlock() instanceof EntityBlock block)) {
            return;
        }
        if (entity == null) {
            BlockEntity created = block.newBlockEntity(virtualPos != null ? virtualPos : SlotView.PARKED, state);
            if (created != null) {
                adoptSlotEntity(index, created);
            }
        } else {
            entity.setBlockState(state);
        }
    }

    /** Moves a block entity to the slot's virtual position. */
    @Override
    public void adoptSlotEntity(int index, BlockEntity entity) {
        BlockEntity old = slotEntities[index];
        if (old != null && old != entity) {
            old.setRemoved();
        }
        slotEntities[index] = entity;
        if (level != null) {
            placeSlotEntity(index, entity);
            if (loaded && old != entity) {
                loaderBlockEntities.loaded(entity);
            }
        }
        setChanged();
    }

    /**
     * NeoForge's call when a block entity is loaded, passed on to the slots. Sophisticated
     * Backpacks needs it. No @Override in common code.
     */
    public void onLoad() {
        loaded = true;
        for (BlockEntity entity : slotEntities) {
            if (entity != null) {
                loaderBlockEntities.loaded(entity);
            }
        }
    }

    /** NeoForge's call when the chunk unloads. */
    public void onChunkUnloaded() {
        for (BlockEntity entity : slotEntities) {
            if (entity != null) {
                loaderBlockEntities.chunkUnloaded(entity);
            }
        }
    }

    private void placeSlotEntity(int index, BlockEntity entity) {
        entity.setLevel(level);
        ((BlockEntityAccessor) entity).setWorldPosition(
                SlotView.virtualPos(level, kind, worldPosition, slotX(index), slotY(index), slotZ(index)));
    }

    @Override
    public void removeSlotEntity(int index) {
        BlockEntity entity = slotEntities[index];
        if (entity != null) {
            entity.setRemoved();
            slotEntities[index] = null;
            setChanged();
        }
    }

    /** With the tickers from their blocks, like a chunk. */
    protected void tickSlotEntities() {
        for (int i = 0; i < total && !isRemoved(); i++) {
            BlockEntity slotEntity = slotEntities[i];
            if (slotEntity != null && !slotEntity.isRemoved()) {
                tickSlotEntity(level, slots.get(i), slotEntity);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void tickSlotEntity(Level level, BlockState state, T entity) {
        BlockEntityTicker<T> ticker = state.getTicker(level, (BlockEntityType<T>) entity.getType());
        if (ticker != null) {
            ticker.tick(level, entity.getBlockPos(), state, entity);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (slotTicksAwaitLevel) {
            slotTicksAwaitLevel = false;
            startSlotTicksFrom(level.getGameTime());
        }
        if (syncedCell >= 0 && level.isClientSide()) {
            SlotView.adoptCell(level, this, syncedCell);
        }
        if (!level.isClientSide() && !slotTicks.isEmpty()) {
            SlotView.watchTicks(level, this);
        }
        for (int i = 0; i < total; i++) {
            if (slotEntities[i] != null) {
                placeSlotEntity(i, slotEntities[i]);
            }
        }
    }

    /** Removes the slots' block entities and frees the cell. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        for (BlockEntity entity : slotEntities) {
            if (entity != null) {
                entity.setRemoved();
            }
        }
        if (level != null) {
            SlotView.release(level, worldPosition);
        }
    }

    // ---- Slot ticks ----

    /** Called through SlotView. Each slot has one pending tick per block or fluid, as in vanilla. */
    @Override
    public void scheduleSlotTick(int slot, Object type, long triggerTick, int priority, long subTickOrder) {
        if (!hasSlotTick(slot, type)) {
            slotTicks.add(new SlotTick(slot, type, triggerTick, priority, subTickOrder));
            setChanged();
            if (level != null) {
                SlotView.watchTicks(level, this);
            }
        }
    }

    // Turns the time left into game time
    private void startSlotTicksFrom(long now) {
        slotTicks.replaceAll(tick -> new SlotTick(tick.slot(), tick.type(), now + tick.triggerTick(), tick.priority(),
                tick.subTickOrder()));
    }

    @Override
    public boolean hasSlotTick(int slot, Object type) {
        for (SlotTick tick : slotTicks) {
            if (tick.slot() == slot && tick.type() == type) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hasSlotTicks() {
        return !slotTicks.isEmpty();
    }

    /** Collects the ticks that are due, for SlotView to run with everyone else's. */
    @Override
    public void takeDueTicks(long now, boolean fluids, List<DueTick> out) {
        if (slotTicks.removeIf(tick -> tick.triggerTick() <= now && tick.type() instanceof Fluid == fluids
                && out.add(new DueTick(this, tick)))) {
            setChanged();
        }
    }

    /** Skipped if the slot holds something else by now. */
    @Override
    public void runSlotTick(ServerLevel level, SlotTick tick) {
        if (isRemoved()) {
            return;
        }
        int x = slotX(tick.slot());
        int y = slotY(tick.slot());
        int z = slotZ(tick.slot());
        BlockState state = getSlot(x, y, z);
        boolean blockTick = tick.type() instanceof Block;
        if (blockTick ? !state.is((Block) tick.type()) : !state.getFluidState().is((Fluid) tick.type())) {
            return;
        }
        SlotView.run(level, kind, worldPosition, x, y, z, pos -> {
            if (blockTick) {
                level.getBlockState(pos).tick(level, pos, level.random);
            } else {
                level.getFluidState(pos).tick(level, pos);
            }
            return null;
        });
    }

    // ---- Saving and sending ----

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeSlots(tag);

        CompoundTag entities = new CompoundTag();
        for (int i = 0; i < total; i++) {
            if (slotEntities[i] != null) {
                entities.put("e" + i, slotEntities[i].saveWithId(registries));
            }
        }
        tag.put("blockEntities", entities);

        ListTag ticksTag = new ListTag();
        for (SlotTick tick : slotTicks) {
            CompoundTag tickTag = new CompoundTag();
            tickTag.putInt("Slot", tick.slot());
            if (tick.type() instanceof Block block) {
                tickTag.putString("Block", BuiltInRegistries.BLOCK.getKey(block).toString());
            } else {
                tickTag.putString("Fluid", BuiltInRegistries.FLUID.getKey((Fluid) tick.type()).toString());
            }
            tickTag.putLong("Delay", tick.triggerTick() - (level != null ? level.getGameTime() : 0));
            tickTag.putInt("Priority", tick.priority());
            tickTag.putLong("Order", tick.subTickOrder());
            ticksTag.add(tickTag);
        }
        tag.put("slotTicks", ticksTag);
    }

    /** Used for saving and syncing. */
    protected void writeSlots(CompoundTag tag) {
        CompoundTag slotsTag = new CompoundTag();
        for (int i = 0; i < total; i++) {
            BlockState s = slots.get(i);
            if (!s.isAir()) {
                slotsTag.put("s" + i, NbtUtils.writeBlockState(s));
            }
        }
        tag.put("slots", slotsTag);
        tag.putInt("count", occupiedCount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        slotTicks.clear();
        ListTag ticksTag = tag.getList("slotTicks", Tag.TAG_COMPOUND);
        for (int i = 0; i < ticksTag.size(); i++) {
            CompoundTag tickTag = ticksTag.getCompound(i);
            Object type = readTickType(tickTag);
            if (type != null) {
                slotTicks.add(new SlotTick(tickTag.getInt("Slot"), type, tickTag.getLong("Delay"),
                        tickTag.getInt("Priority"), tickTag.getLong("Order")));
            }
        }
        if (level != null) {
            startSlotTicksFrom(level.getGameTime());
        } else {
            slotTicksAwaitLevel = true;
        }
        // What the slots held before
        BlockState[] before = slots.toArray(new BlockState[0]);
        for (int i = 0; i < total; i++) {
            slots.set(i, Blocks.AIR.defaultBlockState());
        }
        occupiedCount = 0;

        CompoundTag slotsTag = tag.getCompound("slots");
        for (String key : slotsTag.getAllKeys()) {
            try {
                int index = Integer.parseInt(key.substring(1)); // without the "s"
                BlockState slotState = readSlotState(slotsTag, key);
                if (slotState != null && index < total) {
                    slots.set(index, slotState);
                    occupiedCount++;
                }
            } catch (Exception e) {
                CreRaces.LOGGER.warn("Slot holder at {}: failed to load slot {}", worldPosition, key, e);
            }
        }
        // Keeps the holder if none of its slots could be read
        if (occupiedCount == 0 && tag.contains("count")) {
            occupiedCount = tag.getInt("count");
        }
        // Virtual positions must match the server's
        if (tag.contains("cell", Tag.TAG_LONG)) {
            syncedCell = tag.getLong("cell");
            if (level != null && level.isClientSide()) {
                SlotView.adoptCell(level, this, syncedCell);
            }
        }
        slotsLoaded(tag, before);
        loadSlotEntities(tag.getCompound("blockEntities"), registries);
    }

    /** Called after the slots were read from a save or an update. */
    protected void slotsLoaded(CompoundTag tag, BlockState[] before) {
    }

    /** Creates or updates the slots' block entities. Existing ones are reused on the client. */
    private void loadSlotEntities(CompoundTag entities, HolderLookup.Provider registries) {
        for (int i = 0; i < total; i++) {
            BlockState state = slots.get(i);
            BlockEntity entity = slotEntities[i];
            boolean fresh = false;
            if (!state.hasBlockEntity() || !(state.getBlock() instanceof EntityBlock block)) {
                if (entity != null) {
                    entity.setRemoved();
                    slotEntities[i] = null;
                }
                continue;
            }
            if (entity == null || !entity.getType().isValid(state)) {
                if (entity != null) {
                    entity.setRemoved();
                }
                entity = block.newBlockEntity(SlotView.PARKED, state);
                if (entity == null) {
                    entity = fromSavedType(entities.getCompound("e" + i), state);
                }
                slotEntities[i] = entity;
                if (entity == null) {
                    continue;
                }
                fresh = true;
            } else {
                entity.setBlockState(state);
            }
            if (entities.contains("e" + i, Tag.TAG_COMPOUND)) {
                try {
                    entity.loadWithComponents(entities.getCompound("e" + i), registries);
                } catch (Exception e) {
                    CreRaces.LOGGER.warn("Slot holder at {}: failed to load the block entity of slot {}",
                            worldPosition, i, e);
                }
            }
            if (level != null) {
                placeSlotEntity(i, entity);
                if (loaded && fresh) {
                    loaderBlockEntities.loaded(entity);
                }
            }
        }
    }

    /**
     * For block entities the block can't create itself. Without this, a moving piston would be
     * stuck after a reload.
     */
    @Nullable
    private static BlockEntity fromSavedType(CompoundTag saved, BlockState state) {
        ResourceLocation id = ResourceLocation.tryParse(saved.getString("id"));
        BlockEntityType<?> type = id == null ? null : BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id);
        return type != null && type.isValid(state) ? type.create(SlotView.PARKED, state) : null;
    }

    /** Clients need the type for block entities the block can't create. */
    private static CompoundTag withTypeId(CompoundTag tag, BlockEntity entity) {
        ResourceLocation id = BlockEntityType.getKey(entity.getType());
        if (id != null) {
            tag.putString("id", id.toString());
        }
        return tag;
    }

    /** Null if it no longer exists. */
    @Nullable
    private static Object readTickType(CompoundTag tickTag) {
        if (tickTag.contains("Fluid", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(tickTag.getString("Fluid"));
            Fluid fluid = id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
            return fluid == Fluids.EMPTY ? null : fluid;
        }
        ResourceLocation id = ResourceLocation.tryParse(tickTag.getString("Block"));
        Block block = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(id);
        return block == Blocks.AIR ? null : block;
    }

    /** Reads a block state or a plain block id. Null for air. */
    @Nullable
    private static BlockState readSlotState(CompoundTag slotsTag, String key) {
        if (slotsTag.contains(key, Tag.TAG_COMPOUND)) {
            return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), slotsTag.getCompound(key));
        }
        if (slotsTag.contains(key, Tag.TAG_STRING)) {
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(slotsTag.getString(key)));
            if (block != Blocks.AIR) {
                return block.defaultBlockState();
            }
        }
        return null;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The slots and the update tags of their block entities. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeSlots(tag);
        CompoundTag entities = new CompoundTag();
        for (int i = 0; i < total; i++) {
            if (slotEntities[i] != null) {
                entities.put("e" + i, withTypeId(slotEntities[i].getUpdateTag(registries), slotEntities[i]));
            }
        }
        tag.put("blockEntities", entities);
        if (level != null) {
            tag.putLong("cell", SlotView.cellOf(level, this));
        }
        return tag;
    }
}
