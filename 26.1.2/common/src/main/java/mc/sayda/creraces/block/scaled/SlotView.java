package mc.sayda.creraces.block.scaled;

import com.google.common.collect.MapMaker;
import dev.architectury.platform.Platform;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.ScheduledTick;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Lets vanilla code run on the slots of mini and large blocks.
 * <p>Every mini block gets a cell in "virtual" space far outside the world border, where its slots
 * are full-size blocks. The SlotView mixins redirect reads and writes there to the slots, and move
 * sounds, particles and drops back to the real spot. Slots of neighbouring mini blocks appear next
 * to each other. Large blocks work the same way, with one slot for 2×2×2 real blocks. The block
 * entity behind a cell is its holder (see SlotHolder).
 * <p>A virtual position stays valid as long as its holder exists and reads as air afterwards.
 * Clients use the server's cell numbers, so positions in packets match.
 * <p>Real blocks next to a holder are visible from virtual space but never changed from there.
 * Neighbour updates reach them through relayNeighbourUpdate. Chunk lookups in virtual space return
 * an empty chunk, so nothing is ever loaded or generated out there.
 */
public final class SlotView {
    /** Lowest virtual x, past the world border at 30,000,000. */
    public static final int VIRTUAL_MIN = 31_000_000;

    // Cells are CELL x CELL columns. The grid must stay within +-33,554,431 to fit in a packed position
    private static final int CELL = 256;
    private static final int HALF = CELL / 2;
    private static final int FIRST_CENTRE_X = VIRTUAL_MIN + CELL;
    private static final int FIRST_CENTRE_Z = -33_554_048;
    private static final int COLUMNS = (33_554_431 - HALF - FIRST_CENTRE_X) / CELL;
    // How many slots around its centre a cell covers. Everything past that is air
    private static final int REACH = 112;
    // Clients use numbers from here until the server's number arrives, so the two never clash
    private static final long FIRST_CLIENT_CELL = 200_000L * COLUMNS;

    /** Used by block entities until their level is known. */
    public static final BlockPos PARKED = new BlockPos(VIRTUAL_MIN, 0, 0);

    /** What a cell holds: blocksPerSide real blocks and slotsPerSide slots along each axis. */
    public enum Kind {
        /** One real block with 4x4x4 slots. */
        MINI(MiniBlockEntity.SIZE, 1),
        /** One slot over 2×2×2 real blocks, kept at the lowest corner. */
        LARGE(1, 2);

        public final int slotsPerSide;
        public final int blocksPerSide;

        Kind(int slotsPerSide, int blocksPerSide) {
            this.slotsPerSide = slotsPerSide;
            this.blocksPerSide = blocksPerSide;
        }

        /** Real size of a virtual block. */
        public double scale() {
            return (double) blocksPerSide / slotsPerSide;
        }

        public int toIndex(int x, int y, int z) {
            return x + slotsPerSide * (y + slotsPerSide * z);
        }
    }

    /** A block entity whose slots SlotView shows as full-size blocks. */
    public interface SlotHolder {
        Kind kind();

        // Not named like BlockEntity's own methods. Those are obfuscated in released jars and wouldn't implement these
        BlockPos hostPos();

        boolean isHolderRemoved();

        void markHolderChanged();

        BlockState getSlot(int x, int y, int z);

        /** The caller takes care of the block entity and of removing an empty holder. */
        void setSlotKeepingHost(int x, int y, int z, BlockState state);

        @Nullable
        BlockEntity getSlotEntity(int index);

        /** After its block changed. */
        void settleSlotEntity(int index, BlockState old, BlockState state, @Nullable BlockPos virtualPos);

        void adoptSlotEntity(int index, BlockEntity entity);

        void removeSlotEntity(int index);

        /** To everyone tracking the holder. */
        void sendSlotsChanged();

        /** Set by Mini Build: Special. */
        default boolean isFullScale(int x, int y, int z) {
            return false;
        }

        default void setFullScale(int x, int y, int z, boolean fullScale) {
        }

        void scheduleSlotTick(int slot, Object type, long triggerTick, int priority, long subTickOrder);

        boolean hasSlotTick(int slot, Object type);

        boolean hasSlotTicks();

        /** Collects the due block or fluid ticks. */
        void takeDueTicks(long now, boolean fluids, List<SlotHolderEntity.DueTick> out);

        void runSlotTick(ServerLevel level, SlotHolderEntity.SlotTick tick);
    }

    // Set during runWithoutDrops
    private static final ThreadLocal<Removal> REMOVAL = new ThreadLocal<>();
    // The slot currently checking if its block can stay
    private static final ThreadLocal<BlockPos> STAYING = new ThreadLocal<>();
    public static final boolean PEHKUI = Platform.isModLoaded("pehkui");
    // Entities a slot spawned, such as a mini chair's seat, and where. Weak keys compare by
    // identity, since client and server entities share ids in singleplayer
    private static final Map<Entity, BlockPos> SPAWNED_AT = new MapMaker().weakKeys().makeMap();

    private SlotView() {
    }

    /** A block being taken out of a slot, with the loot that was held back. */
    private record Removal(Block block, BlockPos slot, List<ItemStack> spilled, List<ItemStack> partsLoot) {
    }

    private record Owner(BlockPos host, Kind kind) {
    }

    /** Implemented by SlotViewLevelMixin. */
    public interface CellsHolder {
        Cells creraces$slotCells();

        boolean creraces$onLevelThread();
    }

    /** Implemented by SlotViewTicksMixin. */
    public interface TicksLevel {
        void creraces$setLevel(Level level);
    }

    /** The cells of one level. */
    public static final class Cells {
        private final Long2LongOpenHashMap cellOfHost = new Long2LongOpenHashMap();
        private final Long2ObjectOpenHashMap<Owner> ownerOfCell = new Long2ObjectOpenHashMap<>();
        private final Long2ObjectOpenHashMap<LevelChunk> emptyChunks = new Long2ObjectOpenHashMap<>();
        // Holders with pending slot ticks
        private final Set<SlotHolder> withTicks = new ReferenceOpenHashSet<>();
        // Loaded mini blocks, for SlotLight
        final Set<MiniBlockEntity> lit = new ReferenceOpenHashSet<>();
        // Slots to check for light, as bits by slot index
        final Long2LongOpenHashMap uncheckedLight = new Long2LongOpenHashMap();
        // See SlotLight
        final Long2ObjectOpenHashMap<SlotLight.OpenSpot> openSpots = new Long2ObjectOpenHashMap<>();
        // Block light lost per slot
        int lightFade;
        // By the mini_light setting, unless it was stopped (see SlotLight.catchUp)
        boolean lightOn;
        boolean lightStopped;
        private final int centreY;
        // Never reused, or an old position could reach a new cell
        private long nextCell;

        public Cells(Level level) {
            cellOfHost.defaultReturnValue(-1);
            centreY = level.getMinY() + level.getHeight() / 2;
            nextCell = level.isClientSide() ? FIRST_CLIENT_CELL : 0;
            lightFade = SlotLight.fadeIn(level);
            lightOn = CreRacesConfig.MINI_LIGHT.get();
        }

        /** Creates the cell if there is none. */
        private long cellFor(BlockPos host, Kind kind) {
            long cell = cellOfHost.get(host.asLong());
            if (cell < 0) {
                cell = nextCell++;
                cellOfHost.put(host.asLong(), cell);
                ownerOfCell.put(cell, new Owner(host.immutable(), kind));
            }
            return cell;
        }
    }

    static Cells cells(Level level) {
        return ((CellsHolder) level).creraces$slotCells();
    }

    /** Whether this is the level's own thread, the only one that may change its slots' light. */
    static boolean onLevelThread(Level level) {
        return ((CellsHolder) level).creraces$onLevelThread();
    }

    /** Whether light is worked out slot by slot in this level: by the mini_light setting, unless it was stopped. */
    public static boolean miniLightOn(Level level) {
        return cells(level).lightOn;
    }

    // ---- Running code in a view ----

    /** Creates a cell if there is none. */
    public static BlockPos virtualPos(Level level, BlockPos host, int slotX, int slotY, int slotZ) {
        return virtualPos(level, Kind.MINI, host, slotX, slotY, slotZ);
    }

    /** Creates a cell of that kind if there is none. */
    public static BlockPos virtualPos(Level level, Kind kind, BlockPos host, int slotX, int slotY, int slotZ) {
        Cells cells = cells(level);
        long cell = cells.cellFor(host, kind);
        return new BlockPos(centreX(cell) + slotX, cells.centreY + slotY, centreZ(cell) + slotZ);
    }

    /**
     * Runs the action at a slot's virtual position. A cell created just for this is freed again if
     * nothing was placed.
     */
    public static <T> T run(Level level, BlockPos host, int slotX, int slotY, int slotZ, Function<BlockPos, T> action) {
        return run(level, Kind.MINI, host, slotX, slotY, slotZ, action);
    }

    public static <T> T run(Level level, Kind kind, BlockPos host, int slotX, int slotY, int slotZ,
            Function<BlockPos, T> action) {
        boolean hadCell = cells(level).cellOfHost.containsKey(host.asLong());
        try {
            return action.apply(virtualPos(level, kind, host, slotX, slotY, slotZ));
        } finally {
            if (!hadCell && !(level.getBlockEntity(host) instanceof SlotHolder)) {
                release(level, host);
            }
        }
    }

    /**
     * Runs an action that breaks a slot's block and returns the loot instead of dropping it,
     * including that of a door's or bed's other half. Blocks that fall off and the contents of
     * containers still drop as usual; those go into {@code spilled} as well.
     */
    public static List<ItemStack> runWithoutDrops(Level level, BlockPos host, int slotX, int slotY, int slotZ,
            List<ItemStack> spilled, Function<BlockPos, List<ItemStack>> action) {
        Removal outer = REMOVAL.get();
        try {
            return run(level, host, slotX, slotY, slotZ, pos -> {
                List<ItemStack> partsLoot = new ArrayList<>();
                REMOVAL.set(new Removal(level.getBlockState(pos).getBlock(), pos.immutable(), spilled, partsLoot));
                List<ItemStack> drops = new ArrayList<>(action.apply(pos));
                drops.addAll(partsLoot);
                return drops;
            });
        } finally {
            REMOVAL.set(outer);
        }
    }

    /** Whether this block's loot is held back by runWithoutDrops. */
    public static boolean holdBackLoot(BlockState state, LevelAccessor level, BlockPos pos,
            @Nullable BlockEntity entity, @Nullable Entity breaker, ItemStack tool) {
        Removal removal = REMOVAL.get();
        if (removal == null || !state.is(removal.block)) {
            return false;
        }
        if (!pos.equals(removal.slot) && level instanceof ServerLevel serverLevel) {
            removal.partsLoot.addAll(Block.getDrops(state, serverLevel, pos, entity, breaker, tool));
        }
        return true;
    }

    /** Frees the holder's cell. */
    public static void release(Level level, BlockPos host) {
        Cells cells = cells(level);
        long cell = cells.cellOfHost.remove(host.asLong());
        if (cell >= 0) {
            cells.ownerOfCell.remove(cell);
        }
    }

    /** Quick check for code that runs for every entity. */
    public static boolean hasMiniBlocks(Level level) {
        return !cells(level).ownerOfCell.isEmpty();
    }

    /** Cheaper than looking up the block entity. */
    public static boolean hasCell(Level level, BlockPos host) {
        return cells(level).cellOfHost.containsKey(host.asLong());
    }

    /** Synced to clients. */
    public static long cellOf(Level level, SlotHolder holder) {
        return cells(level).cellFor(holder.hostPos(), holder.kind());
    }

    /** Takes over the server's cell number. Returns whether it changed. */
    public static boolean adoptCell(Level level, SlotHolder holder, long cell) {
        Cells cells = cells(level);
        BlockPos host = holder.hostPos();
        long current = cells.cellOfHost.get(host.asLong());
        if (current == cell) {
            return false;
        }
        if (current >= 0) {
            cells.ownerOfCell.remove(current);
        }
        Owner previous = cells.ownerOfCell.put(cell, new Owner(host.immutable(), holder.kind()));
        if (previous != null) {
            cells.cellOfHost.remove(previous.host().asLong());
        }
        cells.cellOfHost.put(host.asLong(), cell);
        return true;
    }

    public static boolean isVirtual(BlockPos pos) {
        return pos.getX() >= VIRTUAL_MIN;
    }

    public static boolean isVirtual(double x) {
        return x >= VIRTUAL_MIN;
    }

    // ---- Coordinates ----

    private static int centreX(long cell) {
        return FIRST_CENTRE_X + (int) (cell % COLUMNS) * CELL;
    }

    private static int centreZ(long cell) {
        return FIRST_CENTRE_Z + (int) (cell / COLUMNS) * CELL;
    }

    /** -1 outside the grid. */
    private static long cellAt(int x, int z) {
        int column = Math.floorDiv(x - (FIRST_CENTRE_X - HALF), CELL);
        int row = Math.floorDiv(z - (FIRST_CENTRE_Z - HALF), CELL);
        if (column < 0 || column >= COLUMNS || row < 0) {
            return -1;
        }
        return (long) row * COLUMNS + column;
    }

    /** Turns a real point into a virtual one in the host's cell. */
    public static Vec3 toVirtual(Level level, BlockPos host, Vec3 real) {
        Cells cells = cells(level);
        // Use the holder's own kind, or a large block would get a mini cell
        Kind kind = level.getBlockEntity(host) instanceof SlotHolder holder ? holder.kind() : Kind.MINI;
        long cell = cells.cellFor(host, kind);
        double scale = cells.ownerOfCell.get(cell).kind().scale();
        return new Vec3(
                centreX(cell) + (real.x - host.getX()) / scale,
                cells.centreY + (real.y - host.getY()) / scale,
                centreZ(cell) + (real.z - host.getZ()) / scale);
    }

    /**
     * Builds the context vanilla's placement code expects, with the block that was clicked rather
     * than the new one. Torches need it to pick between floor and wall.
     */
    public static BlockPlaceContext placementContext(Player player, InteractionHand hand, ItemStack held,
            BlockPos host, Vec3 realHit, Direction face, BlockPos slot) {
        Vec3 hit = toVirtual(player.level(), host, realHit);
        BlockPos clicked = BlockPos.containing(hit.subtract(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.01)));
        BlockPlaceContext context = new BlockPlaceContext(player, hand, held, new BlockHitResult(hit, face, clicked,
                false));
        return context.getClickedPos().equals(slot) ? context
                : new BlockPlaceContext(player, hand, held, new BlockHitResult(hit, face, slot, false));
    }

    /** A quarter for mini blocks, 2 for large ones. */
    public static double scaleAt(Level level, double x, double z) {
        long cell = cellAt((int) Math.floor(x), (int) Math.floor(z));
        Owner owner = cell < 0 ? null : cells(level).ownerOfCell.get(cell);
        return (owner != null ? owner.kind() : Kind.MINI).scale();
    }

    /** Null if there is no holder. */
    @Nullable
    public static Vec3 toReal(Level level, double x, double y, double z) {
        Cells cells = cells(level);
        long cell = cellAt((int) Math.floor(x), (int) Math.floor(z));
        Owner owner = cell < 0 ? null : cells.ownerOfCell.get(cell);
        if (owner == null) {
            return null;
        }
        BlockPos host = owner.host();
        double localX = x - centreX(cell);
        double localZ = z - centreZ(cell);
        if (Math.abs(localX) > REACH || Math.abs(localZ) > REACH) {
            return null;
        }
        double scale = owner.kind().scale();
        return new Vec3(host.getX() + localX * scale, host.getY() + (y - cells.centreY) * scale,
                host.getZ() + localZ * scale);
    }

    /** Null if there is no holder. */
    @Nullable
    public static AABB toReal(Level level, AABB area) {
        Vec3 min = toReal(level, area.minX, area.minY, area.minZ);
        Vec3 max = toReal(level, area.maxX, area.maxY, area.maxZ);
        return min == null || max == null ? null : new AABB(min, max);
    }

    /** Null if there is no holder. */
    @Nullable
    public static BlockPos toRealBlock(Level level, BlockPos virtual) {
        Vec3 real = toReal(level, virtual.getX() + 0.5, virtual.getY() + 0.5, virtual.getZ() + 0.5);
        return real == null ? null : BlockPos.containing(real);
    }

    // ---- Slots ----

    /** A slot: its holder's kind and position, and the place in it. The holder may not exist yet. */
    record Slot(Kind kind, BlockPos host, int x, int y, int z) {
        int index() {
            return kind.toIndex(x, y, z);
        }
    }

    @Nullable
    static Slot slotAt(Level level, BlockPos pos) {
        Cells cells = cells(level);
        long cell = cellAt(pos.getX(), pos.getZ());
        Owner owner = cell < 0 ? null : cells.ownerOfCell.get(cell);
        if (owner == null) {
            return null;
        }
        BlockPos host = owner.host();
        Kind kind = owner.kind();
        int localX = pos.getX() - centreX(cell);
        int localZ = pos.getZ() - centreZ(cell);
        if (Math.abs(localX) > REACH || Math.abs(localZ) > REACH) {
            return null;
        }
        // Counted from the world's origin, so this may land in the next holder
        int sx = firstSlot(host.getX(), kind) + localX;
        int sy = firstSlot(host.getY(), kind) + pos.getY() - cells.centreY;
        int sz = firstSlot(host.getZ(), kind) + localZ;
        int size = kind.slotsPerSide;
        return new Slot(kind, new BlockPos(holderCorner(sx, kind), holderCorner(sy, kind), holderCorner(sz, kind)),
                Math.floorMod(sx, size), Math.floorMod(sy, size), Math.floorMod(sz, size));
    }

    /** The holder's first slot along one axis, counted from the world's origin. */
    private static int firstSlot(int hostCoordinate, Kind kind) {
        return Math.floorDiv(hostCoordinate, kind.blocksPerSide) * kind.slotsPerSide;
    }

    /** The holder a slot belongs to, along one axis. */
    private static int holderCorner(int slot, Kind kind) {
        return Math.floorDiv(slot, kind.slotsPerSide) * kind.blocksPerSide;
    }

    @Nullable
    private static SlotHolder holderAt(Level level, @Nullable Slot slot) {
        if (slot == null || !chunkLoaded(level, slot.host)) {
            return null;
        }
        return ownHolder(level, slot);
    }

    /**
     * The holder at the slot's host, if it is of the slot's kind. One of the other kind is a real block
     * to this slot: a mini block's cell reaches into the blocks around it, where a large block can be.
     */
    @Nullable
    private static SlotHolder ownHolder(Level level, Slot slot) {
        if (level.getBlockEntity(slot.host) instanceof SlotHolder holder && holder.kind() == slot.kind) {
            return holder;
        }
        return null;
    }

    /** The solid real block at a virtual position, or null. */
    @Nullable
    public static BlockPos realBlockAt(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        if (slot == null || !chunkLoaded(level, slot.host) || ownHolder(level, slot) != null) {
            return null;
        }
        return standIn(level, slot);
    }

    /**
     * The real block an empty slot is part of, or null. Next to a large block this is the solid
     * block the cell has most of, so a thin floor still holds a large door.
     */
    @Nullable
    private static BlockPos standIn(Level level, Slot slot) {
        if (slot.kind != Kind.LARGE) {
            return isSolid(level.getBlockState(slot.host)) ? slot.host : null;
        }
        List<BlockPos> parts = LargeBuild.parts(slot.host);
        // While a large block checks if it can stay, use the half touching it, so a sapling sees
        // the grass and not the stone below
        BlockPos staying = stayingCorner(level);
        if (staying != null) {
            BlockPos near = mostOf(level, parts.stream().filter(part -> against(part, staying)).toList());
            if (near != null) {
                return near;
            }
        }
        return mostOf(level, parts);
    }

    /** The most common solid block, or null. */
    @Nullable
    private static BlockPos mostOf(Level level, List<BlockPos> blocks) {
        BlockState[] states = new BlockState[blocks.size()];
        for (int i = 0; i < states.length; i++) {
            states[i] = level.getBlockState(blocks.get(i));
        }
        BlockPos best = null;
        int bestCount = 0;
        for (int i = 0; i < states.length; i++) {
            if (!isSolid(states[i])) {
                continue;
            }
            int count = 0;
            for (BlockState other : states) {
                count += other == states[i] ? 1 : 0;
            }
            if (count > bestCount) {
                best = blocks.get(i);
                bestCount = count;
            }
        }
        return best;
    }

    /** Runs a slot's survival check. See standIn. */
    public static boolean checkStaying(BlockPos pos, BooleanSupplier check) {
        BlockPos outer = STAYING.get();
        STAYING.set(pos);
        try {
            return check.getAsBoolean();
        } finally {
            STAYING.set(outer);
        }
    }

    /** Null if no large block is being checked. */
    @Nullable
    private static BlockPos stayingCorner(Level level) {
        BlockPos staying = STAYING.get();
        Slot slot = staying == null ? null : slotAt(level, staying);
        return slot != null && slot.kind == Kind.LARGE ? slot.host : null;
    }

    /** Whether a real block touches the large cell. */
    private static boolean against(BlockPos pos, BlockPos corner) {
        return away(pos.getX(), corner.getX()) + away(pos.getY(), corner.getY()) + away(pos.getZ(), corner.getZ()) == 1;
    }

    /** Distance from the cell along one axis, in blocks. */
    private static int away(int at, int from) {
        return Math.max(0, Math.max(from - at, at - (from + Kind.LARGE.blocksPerSide - 1)));
    }

    /** Not air or replaceable. */
    private static boolean isSolid(BlockState real) {
        return !real.isAir() && !real.canBeReplaced();
    }

    /**
     * Tells a real block next to a holder that a slot changed. Large blocks tell all four blocks on
     * that side. The side is left out when the changed slot is unknown (see NeighbourSource). False
     * if it isn't a real block.
     */
    public static boolean relayNeighbourUpdate(Level level, BlockPos pos, Block block, @Nullable BlockPos from) {
        BlockPos real = realBlockAt(level, pos);
        if (real == null) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        if (from == null) {
            tellReal(level, real, block, null);
            return true;
        }
        Slot slot = slotAt(level, pos);
        Direction towardSource = Direction.getNearest(from.subtract(pos), null);
        if (slot.kind == Kind.LARGE && isVirtual(from) && holderAt(level, slotAt(level, from)) != null) {
            for (BlockPos part : cellSide(slot.host, towardSource)) {
                if (!level.getBlockState(part).isAir()) {
                    BlockPos source = part.relative(towardSource);
                    tellReal(level, part, level.getBlockState(source).getBlock(), towardSource);
                }
            }
            return true;
        }
        BlockPos source = isVirtual(from) ? toRealBlock(level, from) : from;
        if (source != null && !source.equals(real)) {
            tellReal(level, real, level.getBlockState(source).getBlock(),
                    Direction.getNearest(source.subtract(real), null));
        }
        return true;
    }

    /**
     * Solid blocks pass the update on, since they may carry power to redstone behind them. Skips
     * the direction it came from, if known.
     */
    private static void tellReal(Level level, BlockPos real, Block sourceBlock, @Nullable Direction towardSource) {
        level.neighborChanged(real, sourceBlock, null);
        if (level.getBlockState(real).isRedstoneConductor(level, real)) {
            if (towardSource != null) {
                level.updateNeighborsAtExceptFromFacing(real, sourceBlock, towardSource, null);
            } else {
                level.updateNeighborsAt(real, sourceBlock);
            }
        }
    }

    /** The four blocks on one side of a cell. */
    private static List<BlockPos> cellSide(BlockPos host, Direction side) {
        int layer = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos part : LargeBuild.parts(host)) {
            BlockPos inside = part.subtract(host);
            if (side.getAxis().choose(inside.getX(), inside.getY(), inside.getZ()) == layer) {
                blocks.add(part);
            }
        }
        return blocks;
    }

    // ---- What the mixins ask ----

    /**
     * The strongest signal a large block gets from the real blocks in an empty cell next to it, or
     * -1. {@code direction} points from the asking block to the cell.
     */
    public static int largeCellSignal(Level level, BlockPos pos, Direction direction, boolean direct) {
        Slot slot = slotAt(level, pos);
        if (slot == null || slot.kind != Kind.LARGE || !chunkLoaded(level, slot.host)
                || holderAt(level, slot) != null) {
            return -1;
        }
        int strongest = 0;
        for (BlockPos real : cellSide(slot.host, direction.getOpposite())) {
            strongest = Math.max(strongest, direct ? level.getDirectSignal(real, direction)
                    : level.getSignal(real, direction));
        }
        return strongest;
    }

    // Vanilla looks 0.2 below the feet, and particles start 0.1 above them
    private static final double UNDERFOOT = 0.3;
    // Enough to get off the edge between two blocks
    private static final double EDGE = 1.0E-4;
    // See blocksPaths
    private static final double PATH_BLOCKING_HEIGHT = 0.5;
    // From BlockStateBase.calculateSolid
    private static final double SOLID_SIZE = 0.7291666666666666;

    /**
     * The slot block an entity runs or lands on, for its particles. Some of them sit exactly on a
     * block's edge, so both sides are tried.
     */
    @Nullable
    public static BlockState blockUnderfoot(Level level, double x, double y, double z) {
        for (double atX : edgeSides(x)) {
            for (double atZ : edgeSides(z)) {
                BlockState found = slotUnderfoot(level, atX, y, atZ);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** Both sides of an edge for a whole number. */
    private static double[] edgeSides(double coordinate) {
        return coordinate == Math.floor(coordinate) ? new double[] {coordinate, coordinate - EDGE}
                : new double[] {coordinate};
    }

    @Nullable
    private static BlockState slotUnderfoot(Level level, double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y - EDGE, z);
        for (BlockPos pos : List.of(at, at.below())) {
            BlockPos host = level.getBlockState(pos).is(ModBlocks.LARGE_BLOCK.get()) ? LargeBuild.cornerOf(pos) : pos;
            if (!(level.getBlockEntity(host) instanceof SlotHolder holder)) {
                continue;
            }
            Vec3 virtual = toVirtual(level, host, new Vec3(x, y, z));
            int lowest = Mth.floor(virtual.y - UNDERFOOT / holder.kind().scale());
            for (int slotY = Mth.floor(virtual.y - EDGE); slotY >= lowest; slotY--) {
                BlockPos slot = BlockPos.containing(virtual.x, slotY, virtual.z);
                BlockState state = getBlockState(level, slot);
                if (!state.getCollisionShape(level, slot).isEmpty()) {
                    return isHolderBlock(state) ? null : state;
                }
            }
            return null;
        }
        return null;
    }

    public static boolean isHolderBlock(BlockState state) {
        return state.is(ModBlocks.MINI_BLOCK.get()) || state.is(ModBlocks.LARGE_BLOCK.get());
    }

    /** Whether mobs should path around a block with this shape. True from half a block up. */
    public static boolean blocksPaths(VoxelShape collision) {
        return !collision.isEmpty() && collision.max(Direction.Axis.Y) >= PATH_BLOCKING_HEIGHT;
    }

    /** Vanilla's rule for solid blocks, which stop fluids and rain. */
    public static boolean isSolid(VoxelShape collision) {
        if (collision.isEmpty()) {
            return false;
        }
        AABB bounds = collision.bounds();
        return bounds.getSize() >= SOLID_SIZE || bounds.getYsize() >= 1.0;
    }

    /** Level.isUnobstructed for a slot, checked at its real place and size. */
    public static boolean isUnobstructed(Level level, BlockState state, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getCollisionShape(level, pos, context);
        VoxelShape real = Shapes.empty();
        for (AABB box : shape.toAabbs()) {
            AABB mapped = toReal(level, box.move(pos.getX(), pos.getY(), pos.getZ()));
            if (mapped != null) {
                real = Shapes.or(real, Shapes.create(mapped));
            }
        }
        return level.isUnobstructed(null, real);
    }

    public static BlockState getBlockState(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        if (slot == null || !chunkLoaded(level, slot.host)) {
            return Blocks.AIR.defaultBlockState();
        }
        SlotHolder holder = ownHolder(level, slot);
        if (holder != null) {
            return holder.getSlot(slot.x, slot.y, slot.z);
        }
        BlockPos real = standIn(level, slot);
        return real == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(real);
    }

    /**
     * The slot's fluid. Large blocks also see fluid in any real block of the cell, so a ditch
     * waters large farmland.
     */
    public static FluidState getFluidState(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        if (slot != null && slot.kind == Kind.LARGE && chunkLoaded(level, slot.host)
                && ownHolder(level, slot) == null) {
            for (BlockPos part : LargeBuild.parts(slot.host)) {
                FluidState fluid = level.getFluidState(part);
                if (!fluid.isEmpty()) {
                    return fluid;
                }
            }
        }
        return getBlockState(level, pos).getFluidState();
    }

    /**
     * A slot's address in its own cell. Neighbouring cells reach it under other positions, and
     * vanilla's block event queue needs a single one.
     */
    public static BlockPos ownAddress(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        return holderAt(level, slot) == null ? pos : virtualPos(level, slot.kind, slot.host, slot.x, slot.y, slot.z);
    }

    /** Level.setBlock for a slot, with the same updates in the same order. */
    public static boolean setBlock(Level level, BlockPos pos, BlockState state, int flags, int recursionLeft) {
        Slot slot = slotAt(level, pos);
        if (slot == null || !chunkLoaded(level, slot.host)) {
            return false;
        }
        SlotHolder holder = hostFor(level, slot, !state.isAir());
        if (holder == null) {
            return false;
        }
        BlockState old = holder.getSlot(slot.x, slot.y, slot.z);
        if (old == state) {
            return false;
        }
        holder.setSlotKeepingHost(slot.x, slot.y, slot.z, state);
        boolean blockChanged = !old.is(state.getBlock());
        if (blockChanged && !level.isClientSide() && (flags & Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS) == 0
                && !state.shouldChangedStateKeepBlockEntity(old)) {
            BlockEntity entity = holder.getSlotEntity(slot.index());
            if (entity != null) {
                entity.preRemoveSideEffects(pos, old);
            }
        }
        holder.settleSlotEntity(slot.index(), old, state, pos);
        if ((blockChanged || state.getBlock() instanceof BaseRailBlock) && level instanceof ServerLevel serverLevel
                && (flags & Block.UPDATE_NEIGHBORS) != 0) {
            old.affectNeighborsAfterRemoval(serverLevel, pos, false);
        }
        if (!level.isClientSide() && (flags & Block.UPDATE_SKIP_ON_PLACE) == 0) {
            state.onPlace(level, pos, old, false);
        }
        if ((flags & Block.UPDATE_NEIGHBORS) != 0) {
            level.updateNeighborsAt(pos, old.getBlock());
        }
        if ((flags & Block.UPDATE_KNOWN_SHAPE) == 0 && recursionLeft > 0) {
            int shapeFlags = flags & ~(Block.UPDATE_NEIGHBORS | Block.UPDATE_SUPPRESS_DROPS);
            old.updateIndirectNeighbourShapes(level, pos, shapeFlags, recursionLeft - 1);
            state.updateNeighbourShapes(level, pos, shapeFlags, recursionLeft - 1);
            state.updateIndirectNeighbourShapes(level, pos, shapeFlags, recursionLeft - 1);
            if (!level.isClientSide()) {
                updateRealShapesAround(level, slot, shapeFlags, recursionLeft - 1);
            }
        }
        return true;
    }

    /**
     * Sends shape updates to the real blocks beside a slot, so vines drop when their support is
     * gone. Slots in other holders are updated in virtual space.
     */
    private static void updateRealShapesAround(Level level, Slot slot, int flags, int recursionLeft) {
        int last = slot.kind.slotsPerSide - 1;
        List<BlockPos> parts = slot.kind == Kind.LARGE ? LargeBuild.parts(slot.host) : List.of(slot.host);
        for (BlockPos part : parts) {
            BlockState holder = level.getBlockState(part);
            for (Direction direction : Direction.values()) {
                boolean onFace = direction.getAxis().choose(slot.x, slot.y, slot.z)
                        == (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? last : 0);
                BlockPos beside = part.relative(direction);
                if (onFace && !level.getBlockState(beside).is(holder.getBlock())) {
                    level.neighborShapeChanged(direction.getOpposite(), beside, part, holder, flags, recursionLeft);
                }
            }
        }
    }

    /** Removes an emptied holder without shape updates for the holders next to it, or observers there would fire. */
    public static void removeHolderBlock(Level level, BlockPos pos, int flags) {
        Block holder = level.getBlockState(pos).getBlock();
        BlockState air = Blocks.AIR.defaultBlockState();
        if (!level.setBlock(pos, air, flags | Block.UPDATE_KNOWN_SHAPE)) {
            return;
        }
        int shapeFlags = flags & ~(Block.UPDATE_NEIGHBORS | Block.UPDATE_SUPPRESS_DROPS);
        for (Direction direction : Direction.values()) {
            BlockPos beside = pos.relative(direction);
            if (!level.getBlockState(beside).is(holder)) {
                level.neighborShapeChanged(direction.getOpposite(), beside, pos, air, shapeFlags,
                        Block.UPDATE_LIMIT - 1);
            }
        }
    }

    /** Creates the holder in an empty spot if asked to. Never replaces a real block. */
    @Nullable
    private static SlotHolder hostFor(Level level, Slot slot, boolean create) {
        BlockPos host = slot.host;
        if (level.getBlockEntity(host) instanceof SlotHolder) {
            // One of the other kind counts as a real block
            return ownHolder(level, slot);
        }
        BlockState real = level.getBlockState(host);
        if (!create || !(real.isAir() || real.canBeReplaced())) {
            return null;
        }
        if (slot.kind == Kind.LARGE) {
            return LargeBuild.makeHolder(level, host);
        }
        level.setBlock(host, ModBlocks.MINI_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        return level.getBlockEntity(host) instanceof MiniBlockEntity mini ? mini : null;
    }

    /** Also finds real block entities next to the holder, for hoppers and comparators. */
    @Nullable
    public static BlockEntity getBlockEntity(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        if (slot == null || !chunkLoaded(level, slot.host)) {
            return null;
        }
        SlotHolder holder = ownHolder(level, slot);
        if (holder != null) {
            return holder.getSlotEntity(slot.index());
        }
        if (!getBlockState(level, pos).hasBlockEntity()) {
            return null;
        }
        // A holder of the other kind only works at its real position
        BlockEntity real = level.getBlockEntity(slot.host);
        return real instanceof SlotHolder ? null : real;
    }

    public static void setBlockEntity(Level level, BlockEntity entity) {
        Slot slot = slotAt(level, entity.getBlockPos());
        SlotHolder holder = holderAt(level, slot);
        if (holder != null) {
            holder.adoptSlotEntity(slot.index(), entity);
            if (entity instanceof PistonMovingBlockEntity moving && !moving.isSourcePiston()) {
                // Pushed blocks keep their full-size texture
                BlockPos from = entity.getBlockPos().relative(moving.getMovementDirection().getOpposite());
                holder.setFullScale(slot.x, slot.y, slot.z, isFullScale(level, from));
            }
        }
    }

    private static boolean isFullScale(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        SlotHolder holder = holderAt(level, slot);
        return holder != null && holder.isFullScale(slot.x, slot.y, slot.z);
    }

    public static void removeBlockEntity(Level level, BlockPos pos) {
        Slot slot = slotAt(level, pos);
        SlotHolder holder = holderAt(level, slot);
        if (holder != null) {
            holder.removeSlotEntity(slot.index());
        }
    }

    /** Saves the holder and syncs it if needed. */
    public static void slotEntityChanged(Level level, BlockPos pos, boolean sendToPlayers) {
        SlotHolder holder = holderAt(level, slotAt(level, pos));
        if (holder != null) {
            holder.markHolderChanged();
            if (sendToPlayers) {
                holder.sendSlotsChanged();
            }
        }
    }

    /** Holders in this list get their slot ticks run. */
    public static void watchTicks(Level level, SlotHolder holder) {
        cells(level).withTicks.add(holder);
    }

    /** Runs the due block or fluid ticks of all holders, in vanilla's order. Called right after the level's own. */
    public static void runSlotTicks(ServerLevel level, boolean fluids) {
        Set<SlotHolder> watched = cells(level).withTicks;
        if (watched.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        List<SlotHolderEntity.DueTick> due = new ArrayList<>();
        Iterator<SlotHolder> iterator = watched.iterator();
        while (iterator.hasNext()) {
            SlotHolder holder = iterator.next();
            if (holder.isHolderRemoved() || !holder.hasSlotTicks()) {
                iterator.remove();
            } else if (level.shouldTickBlocksAt(holder.hostPos())) {
                holder.takeDueTicks(now, fluids, due);
            }
        }
        due.sort(Comparator.comparingLong((SlotHolderEntity.DueTick d) -> d.tick().triggerTick())
                .thenComparingInt(d -> d.tick().priority())
                .thenComparingLong(d -> d.tick().subTickOrder()));
        for (SlotHolderEntity.DueTick d : due) {
            d.host().runSlotTick(level, d.tick());
        }
    }

    public static void scheduleTick(Level level, ScheduledTick<?> tick) {
        if (!(tick.type() instanceof Block) && !(tick.type() instanceof Fluid)) {
            return;
        }
        Slot slot = slotAt(level, tick.pos());
        SlotHolder holder = holderAt(level, slot);
        if (holder != null) {
            holder.scheduleSlotTick(slot.index(), tick.type(), tick.triggerTick(), tick.priority().getValue(),
                    tick.subTickOrder());
        }
    }

    public static boolean hasScheduledTick(Level level, BlockPos pos, Object type) {
        Slot slot = slotAt(level, pos);
        SlotHolder holder = holderAt(level, slot);
        return holder != null && holder.hasSlotTick(slot.index(), type);
    }

    /**
     * Moves an entity that spawned in virtual space to the real spot. Returns false if it shouldn't
     * spawn. With Pehkui, items are scaled to their slot.
     */
    public static boolean placeSpawnedEntity(Level level, Entity entity) {
        Vec3 real = toReal(level, entity.getX(), entity.getY(), entity.getZ());
        boolean drop = entity instanceof ItemEntity || entity instanceof ExperienceOrb;
        if (real == null || drop && realBlockAt(level, BlockPos.containing(entity.position())) != null) {
            return false;
        }
        Slot slot = slotAt(level, BlockPos.containing(entity.position()));
        boolean mini = slot != null && slot.kind == Kind.MINI;
        if (!drop) {
            SPAWNED_AT.put(entity, BlockPos.containing(entity.position()));
        }
        if (mini && entity instanceof PrimedTnt) {
            entity.addTag(SlotExplosions.MINI_TNT_TAG);
        }
        entity.setPos(real.x, real.y, real.z);
        if (entity instanceof ItemEntity item) {
            Removal removal = REMOVAL.get();
            if (removal != null) {
                removal.spilled().add(item.getItem());
            }
            if (slot != null && PEHKUI) {
                PehkuiSlots.resize(item, (float) slot.kind.scale());
            }
        }
        return true;
    }

    /** Block.popResource at a slot, for drops that don't come from the block's own code. Mini blocks only. */
    public static void dropAtSlot(Level level, BlockPos host, int x, int y, int z, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel) || stack.isEmpty()
                || !serverLevel.getGameRules().get(GameRules.BLOCK_DROPS)) {
            return;
        }
        double scale = 1.0 / MiniBlockEntity.SIZE;
        double halfHeight = EntityType.ITEM.getHeight() / 2.0;
        RandomSource random = level.getRandom();
        ItemEntity item = new ItemEntity(level,
                host.getX() + (x + 0.5 + Mth.nextDouble(random, -0.25, 0.25)) * scale,
                host.getY() + (y + 0.5 + Mth.nextDouble(random, -0.25, 0.25) - halfHeight) * scale,
                host.getZ() + (z + 0.5 + Mth.nextDouble(random, -0.25, 0.25)) * scale, stack);
        item.setDefaultPickUpDelay();
        if (PEHKUI) {
            PehkuiSlots.resize(item, (float) Kind.MINI.scale());
        }
        level.addFreshEntity(item);
    }

    /**
     * Where a player gets off a mini chair. Tries the spots beside it first, like chair mods do.
     * Null for other vehicles or without room.
     */
    @Nullable
    public static Vec3 dismountBeside(Level level, Entity vehicle, LivingEntity rider) {
        BlockPos seat = SPAWNED_AT.get(vehicle);
        if (seat == null) {
            return null;
        }
        // Low seats may be a block below their chair
        Direction facing = facingOf(level.getBlockState(seat))
                .or(() -> facingOf(level.getBlockState(seat.above())))
                .orElse(rider.getDirection());
        Direction[] sides = { facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite() };
        for (int up = 0; up <= 1; up++) {
            for (Direction side : sides) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(rider.getType(), level,
                        seat.above(up).relative(side), false);
                if (spot != null) {
                    return toReal(level, spot.x, spot.y, spot.z);
                }
            }
        }
        return null;
    }

    private static Optional<Direction> facingOf(BlockState state) {
        return state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** Level.hasChunkAt is always true on the client. */
    static boolean chunkLoaded(Level level, BlockPos pos) {
        return level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()));
    }

    /** Whether the real chunks behind a virtual one are loaded. NeoForge checks this for crops, saplings and grass. */
    public static boolean hasChunk(Level level, int chunkX, int chunkZ) {
        int y = cells(level).centreY;
        for (int dx = 0; dx <= 15; dx += 15) {
            for (int dz = 0; dz <= 15; dz += 15) {
                BlockPos real = toRealBlock(level, new BlockPos((chunkX << 4) + dx, y, (chunkZ << 4) + dz));
                if (real == null || !chunkLoaded(level, real)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Keeps chunk lookups in virtual space from loading anything. */
    public static LevelChunk emptyChunk(Level level, int chunkX, int chunkZ) {
        Long2ObjectOpenHashMap<LevelChunk> chunks = cells(level).emptyChunks;
        if (chunks.size() > 64) {
            chunks.clear();
        }
        return chunks.computeIfAbsent(ChunkPos.pack(chunkX, chunkZ), key -> new SlotChunk(level,
                new ChunkPos(chunkX, chunkZ),
                level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)));
    }

    /**
     * Shows the slots to code that reads blocks straight from the chunk, such as the search for a
     * place to get up from a bed.
     */
    private static final class SlotChunk extends EmptyLevelChunk {
        SlotChunk(Level level, ChunkPos pos, Holder<Biome> biome) {
            super(level, pos, biome);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return SlotView.getBlockState(getLevel(), pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }
    }
}
