package mc.sayda.creraces.block.scaled;

import com.google.common.collect.MapMaker;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import mc.sayda.creraces.block.LargeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Light from large blocks. It fades per cell instead of per block, so a large torch reaches twice
 * as far, and cells that are at least half solid stop it.
 * <p>Lit cells count as light sources in vanilla's light engine (LargeLightEngineMixin), so mobs
 * and shaders see it too. Both sides track the levels but only the server updates the light engine.
 * <p>LARGE_LIGHT_STRENGTH sets the range. Levels are kept in hundredths, and at 50 percent nothing
 * spreads because the block's own light already reaches that far.
 */
public final class LargeLight {
    private static final int SIDE = SlotView.Kind.LARGE.blocksPerSide;
    private static final int FULL_LIGHT_BLOCK = 15;
    // Half of a cell, so a wall one block thick stops light
    private static final int BLOCKING_PARTS = 4;
    // In ticks
    private static final int UNLOADED_RECHECK_TICKS = 40;
    // Light can fade by a fraction of a level
    private static final int PARTS_PER_LEVEL = 100;
    // At this strength the block's own light reaches as far
    private static final int REAL_SIZE_STRENGTH = 50;
    // Client and server levels are separate objects in singleplayer
    private static final Map<Level, Field> FIELDS = new MapMaker().weakKeys().makeMap();

    private LargeLight() {
    }

    /** The light sources of one level and the brightest light in each cell. */
    private static final class Field {
        // By the source's cell, main thread only
        final Map<Long, Source> sources = new HashMap<>();
        // Read by the light engine off the main thread
        final Map<Long, Integer> brightest = new ConcurrentHashMap<>();
    }

    private static final class Source {
        int emission;
        // Per cell, in hundredths of a level
        int fade;
        boolean stale;
        // To spread into once they load
        LongSet unloadedChunks = new LongOpenHashSet();
        // In hundredths of a level
        Long2IntMap cells = new Long2IntOpenHashMap();
    }

    /** The light a block in a lit cell gives off. Called from the light thread. */
    public static int lightIn(BlockGetter getter, long pos, BlockState state) {
        Field field = getter instanceof Level level ? FIELDS.get(level) : null;
        if (field == null || field.brightest.isEmpty() || stopsLight(state)) {
            return 0;
        }
        Integer light = field.brightest.get(cellOf(pos));
        return light == null ? 0 : light;
    }

    /** The light from one large block in whole levels, ignoring other sources. */
    public static int lightFrom(Level level, BlockPos corner, BlockPos pos) {
        Field field = FIELDS.get(level);
        Source source = field == null ? null : field.sources.get(cellOf(corner.asLong()));
        return source == null ? 0 : source.cells.getOrDefault(cellOf(pos.asLong()), 0) / PARTS_PER_LEVEL;
    }

    // The light engine can only use the state
    private static boolean stopsLight(BlockState state) {
        return state.getBlock() instanceof LargeBlock ? state.getValue(LargeBlock.LIGHT_BLOCK) >= FULL_LIGHT_BLOCK
                : state.canOcclude();
    }

    /**
     * Updates a large block's light when it changes, when something in its way does, or when an
     * unloaded chunk it reached loads.
     */
    public static void tick(Level level, BlockPos corner, int emission) {
        int strength = ScaledMining.Rules.on(level).largeLightStrength();
        int spreading = strength > REAL_SIZE_STRENGTH ? emission : 0;
        int fade = Math.max(1, Math.round(PARTS_PER_LEVEL * 100f / strength));
        Field field = FIELDS.get(level);
        Source source = field == null ? null : field.sources.get(cellOf(corner.asLong()));
        boolean due = source == null ? spreading > 0 : source.emission != spreading || source.fade != fade
                || source.stale
                || level.getGameTime() % UNLOADED_RECHECK_TICKS == 0 && anyLoaded(level, source.unloadedChunks);
        if (due) {
            spreadFrom(level, corner, spreading, fade);
        }
    }

    /** Removes its light. */
    public static void removed(Level level, BlockPos corner) {
        Field field = FIELDS.get(level);
        Source source = field == null ? null : field.sources.remove(cellOf(corner.asLong()));
        if (source != null) {
            relight(level, field, source.cells.keySet());
        }
    }

    /** Spreads the light again, or removes it at 0. */
    private static void spreadFrom(Level level, BlockPos corner, int emission, int fade) {
        if (emission <= 0) {
            removed(level, corner);
            return;
        }
        Field field = FIELDS.get(level);
        long key = cellOf(corner.asLong());
        Source source = field == null ? null : field.sources.get(key);
        if (field == null) {
            field = new Field();
            FIELDS.put(level, field);
        }
        if (source == null) {
            source = new Source();
            field.sources.put(key, source);
        }
        LongSet changed = new LongOpenHashSet(source.cells.keySet());
        source.emission = emission;
        source.fade = fade;
        source.stale = false;
        source.unloadedChunks.clear();
        source.cells = spread(level, key, emission, fade, source);
        changed.addAll(source.cells.keySet());
        relight(level, field, changed);
    }

    /** Updates the lights that reach this cell if the block now lets light through or stops it. */
    public static void blockChanged(Level level, BlockPos pos, BlockState before, BlockState after) {
        Field field = FIELDS.get(level);
        if (field == null || field.sources.isEmpty() || stopsLight(before) == stopsLight(after)) {
            return;
        }
        long cell = cellOf(pos.asLong());
        for (Source source : field.sources.values()) {
            if (source.stale) {
                continue;
            }
            source.stale = source.cells.containsKey(cell);
            for (Direction side : Direction.values()) {
                source.stale |= source.cells.containsKey(BlockPos.offset(cell, side));
            }
        }
    }

    /** The light of every cell in reach, in hundredths of a level. */
    private static Long2IntMap spread(Level level, long start, int emission, int fade, Source source) {
        Long2IntMap cells = new Long2IntOpenHashMap();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        cells.put(start, emission * PARTS_PER_LEVEL);
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            long cell = queue.dequeueLong();
            int light = cells.get(cell) - fade;
            if (light < PARTS_PER_LEVEL) {
                continue;
            }
            for (Direction side : Direction.values()) {
                long next = BlockPos.offset(cell, side);
                if (cells.containsKey(next)) {
                    continue;
                }
                BlockPos nextCorner = cornerOf(next);
                if (!SlotView.chunkLoaded(level, nextCorner)) {
                    source.unloadedChunks.add(ChunkPos.asLong(SectionPos.blockToSectionCoord(nextCorner.getX()),
                            SectionPos.blockToSectionCoord(nextCorner.getZ())));
                } else if (letsLightThrough(level, next)) {
                    cells.put(next, light);
                    queue.enqueue(next);
                }
            }
        }
        return cells;
    }

    private static boolean anyLoaded(Level level, LongSet chunks) {
        for (long chunk : chunks) {
            // A client level says every chunk is loaded
            if (level.getChunkSource().hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) {
                return true;
            }
        }
        return false;
    }

    private static boolean letsLightThrough(Level level, long cell) {
        BlockPos corner = cornerOf(cell);
        if (level.isOutsideBuildHeight(corner)) {
            return false;
        }
        int blocking = 0;
        for (BlockPos part : LargeBuild.parts(corner)) {
            if (level.getBlockState(part).getLightBlock(level, part) >= FULL_LIGHT_BLOCK) {
                blocking++;
            }
        }
        return blocking < BLOCKING_PARTS;
    }

    /** Updates the brightest light of these cells and tells the light engine. */
    private static void relight(Level level, Field field, LongSet cells) {
        for (long cell : cells) {
            int light = 0;
            for (Source source : field.sources.values()) {
                light = Math.max(light, source.cells.getOrDefault(cell, 0) / PARTS_PER_LEVEL);
            }
            Integer before = field.brightest.get(cell);
            if (before == null ? light == 0 : before == light) {
                continue;
            }
            if (light > 0) {
                field.brightest.put(cell, light);
            } else {
                field.brightest.remove(cell);
            }
            // Only the server relights. It does so on its light thread, while on the client a
            // bright light would freeze the frame
            if (!level.isClientSide() && SlotView.chunkLoaded(level, cornerOf(cell))) {
                for (BlockPos part : LargeBuild.parts(cornerOf(cell))) {
                    level.getLightEngine().checkBlock(part);
                }
            }
        }
    }

    private static long cellOf(long pos) {
        return BlockPos.asLong(Math.floorDiv(BlockPos.getX(pos), SIDE), Math.floorDiv(BlockPos.getY(pos), SIDE),
                Math.floorDiv(BlockPos.getZ(pos), SIDE));
    }

    private static BlockPos cornerOf(long cell) {
        return new BlockPos(BlockPos.getX(cell) * SIDE, BlockPos.getY(cell) * SIDE, BlockPos.getZ(cell) * SIDE);
    }
}
