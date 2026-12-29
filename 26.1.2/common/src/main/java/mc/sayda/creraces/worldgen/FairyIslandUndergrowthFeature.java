package mc.sayda.creraces.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import static mc.sayda.creraces.worldgen.FairyRealmTerrain.h2;
import static mc.sayda.creraces.worldgen.FairyRealmTerrain.isIsland;
import static mc.sayda.creraces.worldgen.FairyRealmTerrain.mix;

/**
 * creraces:fairy_island_undergrowth, bushes and plants for the island with the giant tree. Checks
 * each column itself, so the biome's edge doesn't matter.
 */
public class FairyIslandUndergrowthFeature extends Feature<NoneFeatureConfiguration> {

    public FairyIslandUndergrowthFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkPos chunk = ChunkPos.containing(context.origin());
        // Bushes first, plants go in between
        boolean placed = placeBushes(level, chunk);
        return placePlants(level, chunk) || placed;
    }

    /**
     * Centres are within [2..13] of the chunk, so only broad bushes reach a block into the next
     * one. Some outer leaves are left out to vary their shape.
     */
    private static boolean placeBushes(WorldGenLevel level, ChunkPos chunk) {
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false)
                .setValue(LeavesBlock.DISTANCE, 1);
        boolean placed = false;

        for (int lx = 2; lx <= 13; lx++) {
            for (int lz = 2; lz <= 13; lz++) {
                int x = chunk.getMinBlockX() + lx;
                int z = chunk.getMinBlockZ() + lz;
                if (!isIsland(x, z)) continue;

                long h = mix(((long) x * 374761393L) ^ ((long) z * 668265263L) ^ 0x50F4B5C3L);
                if ((h & 0xFF) >= 20) continue;

                int y = surfaceY(level, x, z);
                if (!level.getBlockState(new BlockPos(x, y, z)).is(Blocks.GRASS_BLOCK)) continue;

                switch ((int) ((h >>> 8) & 3)) {
                    case 0 -> wideTuft(level, x, y, z, h, leaf);
                    case 1 -> lowMound(level, x, y, z, leaf);
                    case 2 -> broadBush(level, x, y, z, log, leaf);
                    default -> fullerBush(level, x, y, z, h, log, leaf);
                }
                placed = true;
            }
        }
        return placed;
    }

    /** 3x3 leaves with some around them and often one on top, no log. */
    private static void wideTuft(WorldGenLevel level, int x, int y, int z, long h, BlockState leaf) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, x + dx, y + 1, z + dz, leaf);
            }
        }
        int[][] outer = {{-2, 0}, {2, 0}, {0, 2}, {0, -2}, {-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        int keep = (int) ((h >>> 12) & 0xFF);
        for (int i = 0; i < outer.length; i++) {
            if ((keep >>> i & 1) == 1) set(level, x + outer[i][0], y + 1, z + outer[i][1], leaf);
        }
        if (((h >>> 20) & 3) != 3) set(level, x, y + 2, z, leaf);
    }

    /** A diamond of leaves five wide with a 3x3 on top, no log. */
    private static void lowMound(WorldGenLevel level, int x, int y, int z, BlockState leaf) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 2) continue;
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (edge && h2(x * 3 + dx, z * 3 + dz) < 0) continue;
                set(level, x + dx, y + 1, z + dz, leaf);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = dx != 0 && dz != 0;
                if (corner && h2(x * 7 + dx, z * 7 + dz) < 0) continue;
                set(level, x + dx, y + 2, z + dz, leaf);
            }
        }
    }

    /** A log in a diamond of leaves seven wide, with one five wide on top. */
    private static void broadBush(WorldGenLevel level, int x, int y, int z, BlockState log, BlockState leaf) {
        set(level, x, y + 1, z, log);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int distance = Math.abs(dx) + Math.abs(dz);
                if (distance == 0 || distance > 3) continue;
                if (distance == 3 && h2(x * 5 + dx, z * 5 + dz) < 0) continue;
                set(level, x + dx, y + 1, z + dz, leaf);
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int distance = Math.abs(dx) + Math.abs(dz);
                if (distance > 2) continue;
                if (distance == 2 && h2(x * 9 + dx, z * 9 + dz) < 0) continue;
                set(level, x + dx, y + 2, z + dz, leaf);
            }
        }
    }

    /** A log in a diamond of leaves five wide, with a 3x3 on top and often another leaf. */
    private static void fullerBush(WorldGenLevel level, int x, int y, int z, long h,
            BlockState log, BlockState leaf) {
        set(level, x, y + 1, z, log);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int distance = Math.abs(dx) + Math.abs(dz);
                if (distance == 0 || distance > 2) continue;
                set(level, x + dx, y + 1, z + dz, leaf);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = dx != 0 && dz != 0;
                if (corner && h2(x * 11 + dx, z * 11 + dz) < 0) continue;
                set(level, x + dx, y + 2, z + dz, leaf);
            }
        }
        if (((h >>> 22) & 3) != 0) set(level, x, y + 3, z, leaf);
    }

    /** Grass, ferns and flowers on about a third of the grass. */
    private static boolean placePlants(WorldGenLevel level, ChunkPos chunk) {
        boolean placed = false;
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = chunk.getMinBlockX() + lx;
                int z = chunk.getMinBlockZ() + lz;
                if (!isIsland(x, z)) continue;

                long h = mix(((long) x * 1299709L) ^ ((long) z * 2147483647L) ^ 0xA3C5E7F1L);
                if ((h & 0xFF) >= 90) continue;

                int y = surfaceY(level, x, z);
                if (!level.getBlockState(new BlockPos(x, y, z)).is(Blocks.GRASS_BLOCK)) continue;
                BlockPos above = new BlockPos(x, y + 1, z);
                if (!level.getBlockState(above).isAir()) continue;

                placed |= plant(level, above, plantFor((int) ((h >>> 8) & 0xF)));
            }
        }
        return placed;
    }

    /** 5 of 16 are short grass, others 1 of 16. */
    private static Block plantFor(int pick) {
        return switch (pick) {
            case 5 -> Blocks.FERN;
            case 6 -> Blocks.ALLIUM;
            case 7 -> Blocks.LILY_OF_THE_VALLEY;
            case 8 -> Blocks.AZURE_BLUET;
            case 9 -> Blocks.BLUE_ORCHID;
            case 10 -> Blocks.OXEYE_DAISY;
            case 11 -> Blocks.CORNFLOWER;
            case 12 -> Blocks.POPPY;
            case 13 -> Blocks.TALL_GRASS;
            case 14 -> Blocks.LARGE_FERN;
            case 15 -> Blocks.DANDELION;
            default -> Blocks.SHORT_GRASS;
        };
    }

    private static boolean plant(WorldGenLevel level, BlockPos pos, Block plant) {
        if (plant instanceof DoublePlantBlock) {
            if (!level.getBlockState(pos.above()).isAir()) return false;
            DoublePlantBlock.placeAt(level, plant.defaultBlockState(), pos, 2);
        } else {
            level.setBlock(pos, plant.defaultBlockState(), 2);
        }
        return true;
    }

    /** Y of the top block. */
    private static int surfaceY(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
    }

    private static void set(WorldGenLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }
}
