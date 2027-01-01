package mc.sayda.creraces.block.scaled;

import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.shapes.Shapes;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Iterator;

/**
 * Light inside mini blocks. Works like vanilla's light engine, but per slot.
 * <p>Slots have sky and block light. The real blocks around a mini block light its slots, but slots
 * never light real blocks; only the mini block's own glow does (see MiniBlockEntity.syncHostState).
 * With MINI_LIGHT_STRENGTH above 100 block light fades by less than a level per slot, which is why
 * it is stored in hundredths.
 * <p>Light also passes through empty real blocks between mini blocks. An {@link OpenSpot} holds
 * their slots while they are lit.
 * <p>Changes are queued and worked through before the light is next read or drawn.
 */
public final class SlotLight {
    private static final int SIZE = MiniBlockEntity.SIZE;
    private static final int TOTAL = MiniBlockEntity.TOTAL;
    private static final long ALL_SLOTS = -1L;
    // Bits by slot index, by Direction ordinal
    private static final long[] FACE_SLOTS = new long[6];
    // In ticks
    private static final int REAL_LIGHT_CHECK_INTERVAL = 10;
    // Block light can fade by less than a level per slot
    private static final int PARTS_PER_LEVEL = 100;
    // Set when the real block beside is open space, next to its light from realLight
    private static final int OPEN = 1 << 8;
    private static final int BITS_PER_SIDE = 9;
    private static final long SIDE_MASK = (1L << BITS_PER_SIDE) - 1;

    /**
     * Steps one layer of a catch-up may take before mini light stops (see catchUp). That is about ten
     * seconds, enough to light tens of thousands of mini blocks and open spots at once. Tests lower it.
     */
    public static long maxSteps = 30_000_000L;

    static {
        for (int i = 0; i < TOTAL; i++) {
            int x = i % SIZE;
            int y = i / SIZE % SIZE;
            int z = i / (SIZE * SIZE);
            for (Direction face : Direction.values()) {
                int along = face.getAxis().choose(x, y, z);
                if (along == (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? SIZE - 1 : 0)) {
                    FACE_SLOTS[face.ordinal()] |= 1L << i;
                }
            }
        }
    }

    private SlotLight() {
    }

    /**
     * Something with 4x4x4 lit slots: a mini block or an open spot. Sky light is in levels, block
     * light in hundredths.
     */
    public interface Lit {
        int getSlotLight(int index, boolean sky);

        void setSlotLight(int index, boolean sky, int light);

        BlockState getSlot(int index);

        /** The light the slot's own block gives off. */
        int ownLight(int index, boolean sky);

        /** Returns the old value. */
        long swapRealLightAround(long light);
    }

    /** Sky light is in the high four bits, block light in the low. */
    public static int unpack(int packed, boolean sky) {
        return sky ? packed >> 4 & 15 : packed & 15;
    }

    /** From a level to what slots store. */
    private static int toHeld(int level, boolean sky) {
        return sky ? level : level * PARTS_PER_LEVEL;
    }

    /** Rounded down to a whole level. */
    private static int toLevel(int held, boolean sky) {
        return sky ? held : held / PARTS_PER_LEVEL;
    }

    /** Block light lost per slot, in hundredths of a level. Uses the server's setting on the client. */
    static int fadeIn(Level level) {
        return Math.max(1, Math.round(PARTS_PER_LEVEL * 100f / ScaledMining.Rules.on(level).miniLightStrength()));
    }

    /** An empty real block with mini light in it. Removed once its slots are no brighter than the real light. */
    static final class OpenSpot implements Lit {
        private final byte[] skyLight = new byte[TOTAL];
        private final short[] blockLight = new short[TOTAL];
        // Packed like realLight()
        private int realLight;
        // A block placed here since, or null
        @Nullable
        private BlockState filledWith;
        private long realLightAround;

        OpenSpot(int realLight) {
            this.realLight = realLight;
            Arrays.fill(skyLight, (byte) heldRealLight(true));
            Arrays.fill(blockLight, (short) heldRealLight(false));
        }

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

        private int heldRealLight(boolean sky) {
            return toHeld(unpack(realLight, sky), sky);
        }

        @Override
        public BlockState getSlot(int index) {
            return filledWith != null ? filledWith : Blocks.AIR.defaultBlockState();
        }

        @Override
        public int ownLight(int index, boolean sky) {
            return filledWith != null ? 0 : unpack(realLight, sky);
        }

        @Override
        public long swapRealLightAround(long light) {
            long before = realLightAround;
            realLightAround = light;
            return before;
        }

        /** Whether it is no brighter than the real light. False if that changed since the last check. */
        boolean addsNothing(int realLightNow) {
            if (filledWith != null) {
                return true;
            }
            if (realLight != realLightNow) {
                return false;
            }
            int sky = heldRealLight(true);
            int block = heldRealLight(false);
            for (int i = 0; i < TOTAL; i++) {
                if (skyLight[i] != sky || blockLight[i] != block) {
                    return false;
                }
            }
            return true;
        }
    }

    // ---- What changes light ----

    /** Queues the slot if the new block gives off or blocks light differently. */
    public static void slotChanged(Level level, BlockPos host, int index, BlockState old, BlockState now) {
        if (!SlotView.onLevelThread(level)) {
            return; // See hostAdded
        }
        if (LightEngine.hasDifferentLightProperties(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, old, now)) {
            markUnchecked(level, host, 1L << index);
        }
    }

    /**
     * Lights a loaded or placed mini block and queues the slots facing it. In an open spot it takes
     * over the spot's light first.
     */
    public static void hostAdded(Level level, MiniBlockEntity mini) {
        // Off the level's own thread this is a copy, such as one a mod reads from a saved chunk. Light is only
        // changed on the level's thread
        if (!SlotView.onLevelThread(level)) {
            return;
        }
        SlotView.Cells cells = SlotView.cells(level);
        cells.lit.add(mini);
        OpenSpot spot = cells.openSpots.remove(mini.getBlockPos().asLong());
        if (spot != null) {
            copyLight(spot, mini);
        }
        markUnchecked(level, mini.getBlockPos(), ALL_SLOTS);
        markFacingSlots(level, mini.getBlockPos());
    }

    /** A broken mini block leaves an open spot behind, so its light is removed from there. */
    public static void hostRemoved(Level level, MiniBlockEntity mini) {
        if (!SlotView.onLevelThread(level)) {
            return; // See hostAdded
        }
        SlotView.Cells cells = SlotView.cells(level);
        cells.lit.remove(mini);
        if (!cells.lightOn) {
            return;
        }
        BlockPos pos = mini.getBlockPos();
        // Only look at loaded chunks. Reading the block while its chunk unloads would load it again
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()));
        BlockState now = chunk != null ? chunk.getBlockState(pos) : null;
        if (now == null || now.is(ModBlocks.MINI_BLOCK.get())) {
            return; // Unloaded with its chunk
        }
        OpenSpot spot = new OpenSpot(realLight(level, pos));
        copyLight(mini, spot);
        if (!isEmptySpace(now)) {
            spot.filledWith = now;
        }
        cells.openSpots.put(pos.asLong(), spot);
        markUnchecked(level, pos, ALL_SLOTS);
        markFacingSlots(level, pos);
    }

    private static void copyLight(Lit from, Lit to) {
        for (int i = 0; i < TOTAL; i++) {
            to.setSlotLight(i, false, from.getSlotLight(i, false));
            to.setSlotLight(i, true, from.getSlotLight(i, true));
        }
    }

    private static void markFacingSlots(Level level, BlockPos host) {
        for (Direction side : Direction.values()) {
            markUnchecked(level, host.relative(side), FACE_SLOTS[side.getOpposite().ordinal()]);
        }
    }

    private static void markUnchecked(Level level, BlockPos host, long slots) {
        SlotView.Cells cells = SlotView.cells(level);
        if (!cells.lightOn) {
            return;
        }
        Long2LongOpenHashMap unchecked = cells.uncheckedLight;
        long key = host.asLong();
        unchecked.put(key, unchecked.get(key) | slots);
    }

    /**
     * Checks the real light around each mini block and open spot every REAL_LIGHT_CHECK_INTERVAL
     * ticks, spread over those ticks.
     */
    public static void tick(Level level) {
        SlotView.Cells cells = SlotView.cells(level);
        boolean on = switchOnOrOff(level, cells);
        int fade = fadeIn(level);
        if (on && fade != cells.lightFade) {
            cells.lightFade = fade;
            for (MiniBlockEntity mini : cells.lit) {
                cells.uncheckedLight.put(mini.getBlockPos().asLong(), ALL_SLOTS);
            }
            for (long spot : cells.openSpots.keySet()) {
                cells.uncheckedLight.put(spot, ALL_SLOTS);
            }
        }
        int turn = (int) (level.getGameTime() % REAL_LIGHT_CHECK_INTERVAL);
        // A copy, as looking up a block entity can create one, which joins lit
        for (MiniBlockEntity mini : cells.lit.toArray(new MiniBlockEntity[0])) {
            BlockPos pos = mini.getBlockPos();
            if (checkTurn(pos.asLong()) != turn) {
                continue;
            }
            if (mini.isRemoved() || !SlotView.chunkLoaded(level, pos) || level.getBlockEntity(pos) != mini) {
                cells.lit.remove(mini); // Not the one in the level, so nothing took it out
            } else if (on) {
                noticeRealLightAround(level, pos, mini);
            }
        }
        Iterator<Long2ObjectMap.Entry<OpenSpot>> spots = cells.openSpots.long2ObjectEntrySet().iterator();
        while (spots.hasNext()) {
            Long2ObjectMap.Entry<OpenSpot> entry = spots.next();
            if (checkTurn(entry.getLongKey()) != turn) {
                continue;
            }
            BlockPos pos = BlockPos.of(entry.getLongKey());
            if (!SlotView.chunkLoaded(level, pos)) {
                spots.remove();
            } else {
                noticeRealLight(level, pos, entry.getValue());
            }
        }
        catchUp(level);
    }

    /**
     * Follows the mini_light setting. Off, slots take the real light around their mini block. Back on, every
     * mini block is lit again from scratch. Once stopped (see catchUp) light stays off until the level is
     * loaded again or the setting is turned off and on.
     */
    private static boolean switchOnOrOff(Level level, SlotView.Cells cells) {
        boolean wanted = CreRacesConfig.MINI_LIGHT.get();
        if (!wanted) {
            cells.lightStopped = false;
        }
        boolean on = wanted && !cells.lightStopped;
        if (on == cells.lightOn) {
            return on;
        }
        cells.lightOn = on;
        cells.uncheckedLight.clear();
        cells.openSpots.clear();
        for (MiniBlockEntity mini : cells.lit) {
            if (on) {
                cells.uncheckedLight.put(mini.getBlockPos().asLong(), ALL_SLOTS);
            }
            mini.relight();
        }
        return on;
    }

    /** Whether the light engine follows this mini block. Tests check it. */
    public static boolean follows(Level level, MiniBlockEntity mini) {
        return SlotView.cells(level).lit.contains(mini);
    }

    /** Spreads the checks over REAL_LIGHT_CHECK_INTERVAL ticks. */
    private static int checkTurn(long pos) {
        return Math.floorMod(HashCommon.mix(pos), REAL_LIGHT_CHECK_INTERVAL);
    }

    /** Queues the slots next to real blocks whose light or openness changed. */
    private static void noticeRealLightAround(Level level, BlockPos host, Lit holder) {
        long around = realLightAround(level, host);
        long before = holder.swapRealLightAround(around);
        if (before == around) {
            return;
        }
        long changedSlots = 0;
        for (Direction side : Direction.values()) {
            int shift = side.ordinal() * BITS_PER_SIDE;
            if ((before >>> shift & SIDE_MASK) != (around >>> shift & SIDE_MASK)) {
                changedSlots |= FACE_SLOTS[side.ordinal()];
            }
        }
        markUnchecked(level, host, changedSlots);
    }

    /** The real light and openness of the six blocks around, by side. Blocks not lit yet are closed and dark. */
    private static long realLightAround(Level level, BlockPos host) {
        long around = 0;
        for (Direction side : Direction.values()) {
            BlockPos beside = host.relative(side);
            int light = lightReady(level, beside) ? realLight(level, beside) : 0;
            boolean open = isOpenSpace(level, beside);
            around |= (long) (light | (open ? OPEN : 0)) << (side.ordinal() * BITS_PER_SIDE);
        }
        return around;
    }

    /** Updates an open spot after a change in or around it. */
    private static void noticeRealLight(Level level, BlockPos pos, OpenSpot spot) {
        if (spot.filledWith != null) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!isEmptySpace(state)) {
            spot.filledWith = state;
            markUnchecked(level, pos, ALL_SLOTS);
            return;
        }
        noticeRealLightAround(level, pos, spot);
        int light = realLight(level, pos);
        if (light != spot.realLight) {
            spot.realLight = light;
            markUnchecked(level, pos, ALL_SLOTS);
        }
    }

    // ---- Reading it ----

    /** At a virtual position, including the real blocks there. */
    public static int lightAt(Level level, BlockPos virtual, LightLayer layer) {
        SlotView.Slot slot = SlotView.slotAt(level, virtual);
        if (slot == null || !SlotView.chunkLoaded(level, slot.host())) {
            return 0;
        }
        SlotView.Cells cells = SlotView.cells(level);
        catchUp(level);
        if (!cells.lightOn) {
            return brightestRealLight(level, slot.host(), layer);
        }
        // Large slots take the real light, also where their cell reaches a mini block or an open spot
        if (slot.kind() != SlotView.Kind.MINI) {
            return level.getBrightness(layer, slot.host());
        }
        boolean sky = layer == LightLayer.SKY;
        if (level.getBlockEntity(slot.host()) instanceof MiniBlockEntity mini) {
            return toLevel(mini.getSlotLight(slot.index(), sky), sky);
        }
        // Only the level's own thread may read the open spots, as it changes them
        OpenSpot spot = SlotView.onLevelThread(level) ? cells.openSpots.get(slot.host().asLong()) : null;
        if (spot != null) {
            return toLevel(spot.getSlotLight(slot.index(), sky), sky);
        }
        return level.getBrightness(layer, slot.host());
    }

    /** What a slot takes with mini light off: the brightest real light in or beside its real block. */
    private static int brightestRealLight(Level level, BlockPos pos, LightLayer layer) {
        int light = level.getBrightness(layer, pos);
        for (Direction side : Direction.values()) {
            light = Math.max(light, level.getBrightness(layer, pos.relative(side)));
        }
        return light;
    }

    /** Works through all queued changes. Only the level's own thread does, as only it changes light. */
    public static void catchUp(Level level) {
        SlotView.Cells cells = SlotView.cells(level);
        if (cells.uncheckedLight.isEmpty() || !SlotView.onLevelThread(level)) {
            return;
        }
        Long2LongOpenHashMap batch = new Long2LongOpenHashMap(cells.uncheckedLight);
        cells.uncheckedLight.clear();
        LongOpenHashSet changed = new LongOpenHashSet();
        if (!new Spread(level, LightLayer.BLOCK, changed).check(batch)
                || !new Spread(level, LightLayer.SKY, changed).check(batch)) {
            stop(level, cells, batch.size());
            return;
        }

        // Remove open spots that are no brighter than their real block
        LongOpenHashSet touched = new LongOpenHashSet(changed);
        touched.addAll(batch.keySet());
        for (long host : touched) {
            OpenSpot spot = cells.openSpots.get(host);
            if (spot != null && spot.addsNothing(realLight(level, BlockPos.of(host)))) {
                cells.openSpots.remove(host);
            }
        }
        // Neighbours draw their faces with this light
        if (level.isClientSide()) {
            for (long host : changed) {
                relight(level, host);
                for (Direction side : Direction.values()) {
                    relight(level, BlockPos.offset(host, side));
                }
            }
        }
    }

    /** A catch-up ran out of steps, so something went wrong: mini light stops in this level (see switchOnOrOff). */
    private static void stop(Level level, SlotView.Cells cells, int queued) {
        CreRaces.LOGGER.error("Mini light stopped in {} on the {} after {} steps for {} queued mini blocks and open "
                + "spots, with {} mini blocks loaded, {} open spots and a fade of {}. It stays off there until the "
                + "world is loaded again; turn mini_light off in the config if this keeps happening.",
                level.dimension(), level.isClientSide() ? "client" : "server", maxSteps, queued, cells.lit.size(),
                cells.openSpots.size(), cells.lightFade);
        cells.lightStopped = true;
        switchOnOrOff(level, cells);
    }

    private static void relight(Level level, long host) {
        BlockPos pos = BlockPos.of(host);
        if (SlotView.chunkLoaded(level, pos) && level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            mini.relight();
        }
    }

    // ---- Working it out ----

    /** Packed like a slot's. */
    private static int realLight(Level level, BlockPos pos) {
        return level.getBrightness(LightLayer.SKY, pos) << 4 | level.getBrightness(LightLayer.BLOCK, pos);
    }

    /** As SlotView sees it. */
    private static boolean isEmptySpace(BlockState state) {
        return state.isAir() || state.canBeReplaced();
    }

    /** Empty, lit and inside the world. Without the height check sky light would fall through the void forever. */
    private static boolean isOpenSpace(Level level, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && lightReady(level, pos) && isEmptySpace(level.getBlockState(pos));
    }

    /** Loaded, with its real light worked out. Until a chunk's light arrives its sky reads 15, even underground. */
    private static boolean lightReady(Level level, BlockPos pos) {
        if (level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ())) == null) {
            return false;
        }
        // A server's chunks are lit before they count as loaded, and its light engine runs on another thread
        return !level.isClientSide() || level.getLightEngine().lightOnInSection(SectionPos.of(pos));
    }

    /** Whether the touching faces block light, like those of slabs. */
    private static boolean facesStopLight(BlockState from, BlockState to, Direction towards) {
        // The position doesn't matter for light, vanilla caches this too
        return Shapes.faceShapeOccludes(
                LightEngine.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, from, towards),
                LightEngine.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, to, towards.getOpposite()));
    }

    private static int lightBlock(BlockState state) {
        return state.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** Updates block or sky light for a batch of changed slots. Slots are identified by host position and index. */
    private static final class Spread {
        // Not looked up yet. Null means there is nothing there
        private static final Lit NOT_LOOKED_AT = new OpenSpot(0);

        private final Level level;
        private final LightLayer layer;
        private final boolean sky;
        private final Long2ObjectOpenHashMap<OpenSpot> openSpots;
        // Positions with changed light
        private final LongOpenHashSet changed;
        // Light lost per slot
        private final int fade;
        // Null where there are no slots
        private final Long2ObjectOpenHashMap<Lit> holders = new Long2ObjectOpenHashMap<>();
        // Slots to darken: hosts, then index << 16 | light
        private final LongArrayFIFOQueue darkenHosts = new LongArrayFIFOQueue();
        private final IntArrayFIFOQueue darkenSlots = new IntArrayFIFOQueue();
        // Slots to spread from, stored the same way
        private final LongArrayFIFOQueue spreadHosts = new LongArrayFIFOQueue();
        private final IntArrayFIFOQueue spreadSlots = new IntArrayFIFOQueue();
        // Darkened slots to light again
        private final LongArrayList darkenedHosts = new LongArrayList();
        private final IntArrayList darkenedSlots = new IntArrayList();
        // Set by step()
        private long stepHost;
        private int stepIndex;
        // Counts down from maxSteps
        private long stepsLeft = maxSteps;

        Spread(Level level, LightLayer layer, LongOpenHashSet changed) {
            this.level = level;
            this.layer = layer;
            this.sky = layer == LightLayer.SKY;
            this.openSpots = SlotView.cells(level).openSpots;
            this.fade = sky ? 1 : SlotView.cells(level).lightFade;
            this.changed = changed;
            holders.defaultReturnValue(NOT_LOOKED_AT);
        }

        /** False if it ran out of steps. */
        boolean check(Long2LongOpenHashMap batch) {
            for (Long2LongMap.Entry entry : batch.long2LongEntrySet()) {
                long host = entry.getLongKey();
                Lit holder = holder(host);
                if (holder == null) {
                    continue;
                }
                long slots = entry.getLongValue();
                for (int i = 0; i < TOTAL; i++) {
                    if ((slots >>> i & 1) != 0) {
                        darken(host, holder, i);
                    }
                }
            }
            takeAwayLight();
            if (stepsLeft < 0) {
                return false;
            }
            for (int i = 0; i < darkenedHosts.size(); i++) {
                lightAgain(darkenedHosts.getLong(i), darkenedSlots.getInt(i));
            }
            spreadLight();
            return stepsLeft >= 0;
        }

        private void darken(long host, Lit holder, int index) {
            int old = holder.getSlotLight(index, sky);
            setLight(host, holder, index, 0);
            darkenedHosts.add(host);
            darkenedSlots.add(index);
            if (old > 0) {
                darkenHosts.enqueue(host);
                darkenSlots.enqueue(index << 16 | old);
            }
        }

        /**
         * Darkens everything that got its light from the darkened slots. Brighter neighbours have
         * another source and relight the area later.
         */
        private void takeAwayLight() {
            while (!darkenHosts.isEmpty()) {
                if (--stepsLeft < 0) {
                    return;
                }
                long host = darkenHosts.dequeueLong();
                int slot = darkenSlots.dequeueInt();
                int index = slot >>> 16;
                int old = slot & 0xFFFF;
                for (Direction towards : Direction.values()) {
                    step(host, index, towards);
                    Lit next = holder(stepHost);
                    if (next == null) {
                        continue;
                    }
                    int light = next.getSlotLight(stepIndex, sky);
                    boolean litFromHere = light < old
                            || sky && towards == Direction.DOWN && old == 15 && light == 15;
                    if (light > 0 && litFromHere) {
                        darken(stepHost, next, stepIndex);
                    }
                }
            }
        }

        /** Takes light from the slot's own block and its neighbours. */
        private void lightAgain(long host, int index) {
            Lit holder = holder(host);
            BlockState state = holder.getSlot(index);
            raise(host, holder, index, toHeld(holder.ownLight(index, sky), sky));
            for (Direction side : Direction.values()) {
                step(host, index, side);
                Lit next = holder(stepHost);
                if (next != null) {
                    int light = next.getSlotLight(stepIndex, sky);
                    if (light > 0) {
                        spreadHosts.enqueue(stepHost);
                        spreadSlots.enqueue(stepIndex << 16 | light);
                    }
                    continue;
                }
                BlockPos real = BlockPos.of(stepHost);
                if (lightReady(level, real)) {
                    int fromReal = toHeld(level.getBrightness(layer, real), sky);
                    raise(host, holder, index,
                            passed(fromReal, level.getBlockState(real), state, side.getOpposite()));
                }
            }
        }

        private void spreadLight() {
            while (!spreadHosts.isEmpty()) {
                if (--stepsLeft < 0) {
                    return;
                }
                long host = spreadHosts.dequeueLong();
                int slot = spreadSlots.dequeueInt();
                int index = slot >>> 16;
                int light = slot & 0xFFFF;
                Lit holder = holder(host);
                // Out of date, the slot was queued again
                if (holder == null || holder.getSlotLight(index, sky) != light) {
                    continue;
                }
                BlockState state = holder.getSlot(index);
                for (Direction towards : Direction.values()) {
                    step(host, index, towards);
                    Lit next = holder(stepHost);
                    if (next != null) {
                        raise(stepHost, next, stepIndex, passed(light, state, next.getSlot(stepIndex), towards));
                    } else {
                        lightEmptySpace(stepHost, stepIndex, passed(light, state, Blocks.AIR.defaultBlockState(),
                                towards));
                    }
                }
            }
        }

        /** Light going from a slot into a real block. Creates an open spot if it is brighter than the real light. */
        private void lightEmptySpace(long host, int index, int light) {
            BlockPos pos = BlockPos.of(host);
            if (light == 0 || !isOpenSpace(level, pos)) {
                return;
            }
            int real = realLight(level, pos);
            if (light <= toHeld(unpack(real, sky), sky)) {
                return;
            }
            OpenSpot spot = new OpenSpot(real);
            // Read now, or its first check would find it changed and queue its sides again
            spot.swapRealLightAround(realLightAround(level, pos));
            openSpots.put(host, spot);
            holders.put(host, spot);
            raise(host, spot, index, light);
        }

        /** Brightens a slot and queues it to spread. */
        private void raise(long host, Lit holder, int index, int light) {
            if (light > holder.getSlotLight(index, sky)) {
                setLight(host, holder, index, light);
                spreadHosts.enqueue(host);
                spreadSlots.enqueue(index << 16 | light);
            }
        }

        private void setLight(long host, Lit holder, int index, int light) {
            if (holder.getSlotLight(index, sky) != light) {
                holder.setSlotLight(index, sky, light);
                changed.add(host);
            }
        }

        /** The light left after passing into the next block, like in vanilla's light engine but with our fade. */
        private int passed(int light, BlockState from, BlockState to, Direction towards) {
            int blocked = lightBlock(to);
            // Opaque at any strength
            if (light == 0 || blocked >= LightEngine.MAX_LEVEL || facesStopLight(from, to, towards)) {
                return 0;
            }
            if (sky && towards == Direction.DOWN && light == 15 && blocked == 0) {
                return 15;
            }
            return Math.max(0, light - Math.max(1, blocked) * fade);
        }

        /** Sets stepHost and stepIndex to the neighbouring slot. */
        private void step(long host, int index, Direction towards) {
            int x = index % SIZE + towards.getStepX();
            int y = index / SIZE % SIZE + towards.getStepY();
            int z = index / (SIZE * SIZE) + towards.getStepZ();
            boolean leaves = x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE;
            stepHost = leaves ? BlockPos.offset(host, towards) : host;
            stepIndex = MiniBlockEntity.toIndex(Math.floorMod(x, SIZE), Math.floorMod(y, SIZE),
                    Math.floorMod(z, SIZE));
        }

        @Nullable
        private Lit holder(long host) {
            Lit known = holders.get(host);
            if (known != NOT_LOOKED_AT) {
                return known;
            }
            BlockPos pos = BlockPos.of(host);
            Lit holder = null;
            if (SlotView.chunkLoaded(level, pos)) {
                holder = level.getBlockEntity(pos) instanceof MiniBlockEntity mini && !mini.isRemoved() ? mini
                        : openSpots.get(host);
            }
            holders.put(host, holder);
            return holder;
        }
    }
}
