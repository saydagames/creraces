package mc.sayda.creraces.worldgen;

/**
 * Calculates the fairy realm's island, lake and rivers. The rest is vanilla's overworld noise.
 * {@link FairyRealmOffset} changes its height, {@link FairyRealmGround} removes noise above them,
 * {@link FairyRealmWaterTable} makes the aquifers fill them, and {@link FairyRealmBiomeSource}
 * picks the biomes.
 */
final class FairyRealmTerrain {

    /** Top water block. The sea level in the noise settings is one higher, since vanilla fills up to below it. */
    static final int WATER_LEVEL = 63;
    /** Height of the flat ground under the giant tree. */
    static final int ISLAND_TOP = 69;
    /** Height of the ground around the season trees. */
    static final int GLADE_TOP = 71;
    /** Lowest and highest ground made here, not by the noise. */
    static final int LOWEST_SHAPED_GROUND = 52;
    static final int HIGHEST_SHAPED_GROUND = GLADE_TOP;

    private static final double ISLAND_FLAT_RADIUS = 44;
    private static final double ISLAND_RADIUS = 58;
    private static final double LAKE_RADIUS = 94;
    private static final double LAKE_DEPTH = 6;
    // Land is never lower than this, to keep the noise from making other rivers and beaches
    private static final double LOWEST_LAND = WATER_LEVEL + 5;
    // Shores rise a quarter block per block at first
    private static final double BEACH_RISE = 0.25;
    // Blocks a bank gets wider per block of height
    private static final double BANK_SPREAD = 1.2;
    // Maximum slope next to the water. Less strict further away, to keep the hills
    private static final double BANK_SLOPE = 0.6;
    private static final double BANK_SLOPE_EASING = 40;
    // Aquifers are filled within this distance of water
    private static final double WET_MARGIN = 6;
    // Ground height for the aquifers near water, low enough to fill them up to sea level
    private static final int WATER_TABLE = 52;

    // Centres of the season trees and the flat ground around them
    private static final int[][] SEASON_TREES = {{250, -250}, {250, 250}, {-250, -250}, {-250, 250}};
    private static final double GLADE_FLAT_RADIUS = 24;
    private static final double GLADE_RADIUS = 64;

    private static final River EAST_WEST = new River(true, 17.3);
    private static final River NORTH_SOUTH = new River(false, 52.9);
    private static final River[] RIVERS = {EAST_WEST, NORTH_SOUTH};

    private FairyRealmTerrain() {
    }

    enum Season { SPRING, SUMMER, WINTER, AUTUMN }

    /** The borders are in the middle of the rivers. */
    static Season seasonAt(int x, int z) {
        boolean north = z < EAST_WEST.centre(x);
        boolean east = x >= NORTH_SOUTH.centre(z);
        if (east) {
            return north ? Season.SPRING : Season.SUMMER;
        }
        return north ? Season.WINTER : Season.AUTUMN;
    }

    static boolean isIsland(int x, int z) {
        double radius = Math.sqrt((double) x * x + (double) z * z);
        return radius < islandRadius(x, z, radius);
    }

    static boolean isWater(int x, int z) {
        double radius = Math.sqrt((double) x * x + (double) z * z);
        return bed(x, z, radius, islandRadius(x, z, radius)) < Double.POSITIVE_INFINITY;
    }

    /** Changes vanilla's terrain offset to the realm's shape. */
    static double shapeOffset(double offset, int x, int z) {
        return offsetFor(shapeHeight(heightFor(offset), x, z));
    }

    // In the overworld noise the ground is at y = 128 + 128 * offset
    static double heightFor(double offset) {
        return 128 + 128 * offset;
    }

    static double offsetFor(double height) {
        return (height - 128) / 128;
    }

    /** {@code natural} is the height from the noise. */
    static double shapeHeight(double natural, int x, int z) {
        double radius = Math.sqrt((double) x * x + (double) z * z);
        double islandShore = islandRadius(x, z, radius);
        if (radius < islandShore) {
            return islandHeight(radius, islandShore);
        }
        double bed = bed(x, z, radius, islandShore);
        if (bed < Double.POSITIVE_INFINITY) {
            return bed;
        }

        double land = lerp(raiseLowGround(natural), GLADE_TOP, gladeWeight(x, z));
        double bankSpread = (land - WATER_LEVEL) * BANK_SPREAD;
        double beach = beachWidth(x, z);
        double toWater = radius - lakeRadius(x, z, radius);
        double inland = (toWater - beach) / (lakeBankWidth(x, z) + bankSpread);
        for (River river : RIVERS) {
            int along = river.along(x, z);
            int across = river.across(x, z);
            double pastEdge = river.distance(along, across) - river.halfWidth(along, across);
            toWater = Math.min(toWater, pastEdge);
            inland = Math.min(inland, (pastEdge - beach) / (river.bankWidth(along) + bankSpread));
        }
        return lerp(shoreHeight(toWater, beach), land, smooth(inland));
    }

    /** Starts at the water's height and rises slowly. */
    private static double shoreHeight(double toWater, double beach) {
        return WATER_LEVEL + BEACH_RISE * Math.max(0, Math.min(toWater, beach));
    }

    /**
     * The final density. Flattens the ground under the trees to about 20 blocks deep, and removes
     * noise above rivers and the lake and cliffs next to them. Doesn't change anything deeper.
     */
    static double ground(double density, int x, int y, int z) {
        Column column = column(x, z);
        density = Math.min(density, solidUpTo(column.ceiling, y));
        if (column.flatWeight > 0) {
            double weight = column.flatWeight * (1 - smooth((column.flatTop - y - 16) / 8.0));
            if (weight > 0) density = lerp(density, solidUpTo(column.flatTop, y), weight);
        }
        return density;
    }

    /**
     * Vanilla's aquifers only fill up to sea level if the ground is well below it. These rivers are
     * shallower, so use a lower ground near them. Surface rules use this too
     * (above_preliminary_surface), but only pass more often with it.
     */
    static double waterTable(double density, int x, int y, int z) {
        if (y < WATER_TABLE - 10 || !column(x, z).wet) return density;
        return Math.min(density, Math.max(-1, (WATER_TABLE - y) * 0.1));
    }

    /** Solid up to {@code top}, air above. */
    private static double solidUpTo(double top, int y) {
        return Math.max(-1, Math.min(1, (top + 0.5 - y) * 0.25));
    }

    /** Values for a column, calculated once for all of its blocks. */
    private static final class Column {
        private long key = Long.MIN_VALUE;
        // Maximum ground height
        private double ceiling;
        // Height of the flat ground under trees, and how much it applies
        private int flatTop;
        private double flatWeight;
        private boolean wet;
    }

    // Each worldgen thread keeps the columns of its current chunk, since the noise asks for every block several times
    private static final ThreadLocal<Column[]> COLUMNS = ThreadLocal.withInitial(() -> {
        Column[] columns = new Column[32 * 32];
        for (int i = 0; i < columns.length; i++) columns[i] = new Column();
        return columns;
    });

    private static Column column(int x, int z) {
        Column column = COLUMNS.get()[(x & 31) | (z & 31) << 5];
        long key = (long) x << 32 | (z & 0xFFFFFFFFL);
        if (column.key != key) {
            describe(column, x, z);
            column.key = key;
        }
        return column;
    }

    private static void describe(Column column, int x, int z) {
        double radius = Math.sqrt((double) x * x + (double) z * z);
        double islandShore = islandRadius(x, z, radius);

        if (radius < ISLAND_RADIUS) {
            column.flatTop = ISLAND_TOP;
            column.flatWeight = 1 - smooth((radius - ISLAND_FLAT_RADIUS) / 8);
        } else {
            column.flatTop = GLADE_TOP;
            column.flatWeight = 1 - smooth((distanceToSeasonTree(x, z) - GLADE_FLAT_RADIUS) / 10);
        }

        double bed = bed(x, z, radius, islandShore);
        if (bed < Double.POSITIVE_INFINITY) {
            column.ceiling = bed;
            column.wet = true;
        } else {
            // First the beach, then the bank, which can be steeper further away
            double toWater = distanceToWater(x, z, radius, islandShore);
            double beach = beachWidth(x, z);
            double bank = Math.max(0, toWater - beach);
            column.ceiling = shoreHeight(toWater, beach) + bank * (BANK_SLOPE + bank / BANK_SLOPE_EASING);
            column.wet = toWater < WET_MARGIN;
        }
    }

    /** Height of the lake's or river's bed, positive infinity on land. */
    private static double bed(int x, int z, double radius, double islandShore) {
        if (radius < islandShore) return Double.POSITIVE_INFINITY;

        // Use the deepest if there are several
        double bed = Double.POSITIVE_INFINITY;
        double lakeShore = lakeRadius(x, z, radius);
        if (radius < lakeShore) {
            double across = (radius - islandShore) / (lakeShore - islandShore);
            bed = WATER_LEVEL - 1 - LAKE_DEPTH * 4 * across * (1 - across);
        }
        for (River river : RIVERS) {
            int along = river.along(x, z);
            int across = river.across(x, z);
            double fromMiddle = river.distance(along, across) / river.halfWidth(along, across);
            if (fromMiddle < 1) {
                bed = Math.min(bed, WATER_LEVEL - 1 - river.depth(along) * (1 - fromMiddle * fromMiddle));
            }
        }
        if (bed == Double.POSITIVE_INFINITY) return bed;
        // Some noise, so it's not perfectly smooth
        double rough = 1.2 * n2(x * 0.09 + 2.1, z * 0.09) + 0.6 * n2(x * 0.23, z * 0.23 + 4.4);
        return Math.min(bed + rough, WATER_LEVEL - 1);
    }

    /** Distance to the edge of the nearest water. */
    private static double distanceToWater(int x, int z, double radius, double islandShore) {
        if (radius < islandShore) return islandShore - radius;
        double nearest = radius - lakeRadius(x, z, radius);
        for (River river : RIVERS) {
            int along = river.along(x, z);
            int across = river.across(x, z);
            nearest = Math.min(nearest, river.distance(along, across) - river.halfWidth(along, across));
        }
        return Math.max(0, nearest);
    }

    /** Raises low ground to a few blocks above the water. */
    private static double raiseLowGround(double height) {
        double knee = LOWEST_LAND + 3;
        double eased = height < knee ? knee - (knee - height) * 0.25 : height;
        return Math.max(eased, LOWEST_LAND);
    }

    private static double islandHeight(double radius, double shore) {
        if (radius <= ISLAND_FLAT_RADIUS) return ISLAND_TOP;
        return lerp(ISLAND_TOP, WATER_LEVEL, smooth((radius - ISLAND_FLAT_RADIUS) / (shore - ISLAND_FLAT_RADIUS)));
    }

    private static double islandRadius(int x, int z, double radius) {
        return ISLAND_RADIUS + 6 * aroundCentre(x, z, radius, 3.1) + 1.5 * n2(x * 0.07, z * 0.07);
    }

    private static double lakeRadius(int x, int z, double radius) {
        return LAKE_RADIUS + 12 * aroundCentre(x, z, radius, 7.9) + 2 * n2(x * 0.05 + 3.3, z * 0.05);
    }

    private static double lakeBankWidth(int x, int z) {
        return 20 + 10 * n2(x * 0.02 + 9.1, z * 0.02);
    }

    /** Width of the beach before the bank, 1 to 5 blocks. */
    private static double beachWidth(int x, int z) {
        return 3 + 2 * n2(x * 0.03 + 5.7, z * 0.03);
    }

    /** Noise by direction from the centre, for round shores without a seam. */
    private static double aroundCentre(int x, int z, double radius, double seed) {
        if (radius < 1) return 0;
        double dx = x / radius;
        double dz = z / radius;
        return 0.7 * n2(dx * 2.5 + seed, dz * 2.5 - seed) + 0.3 * n2(dx * 6 - seed, dz * 6 + seed);
    }

    private static double gladeWeight(int x, int z) {
        return 1 - smooth((distanceToSeasonTree(x, z) - GLADE_FLAT_RADIUS) / (GLADE_RADIUS - GLADE_FLAT_RADIUS));
    }

    private static double distanceToSeasonTree(int x, int z) {
        double nearest = Double.POSITIVE_INFINITY;
        for (int[] tree : SEASON_TREES) {
            double dx = x - tree[0];
            double dz = z - tree[1];
            nearest = Math.min(nearest, dx * dx + dz * dz);
        }
        return Math.sqrt(nearest);
    }

    /**
     * A river from the lake along one axis. It winds up to about 60 blocks to each side, and its
     * width, depth and banks vary.
     */
    private record River(boolean alongX, double seed) {

        int along(int x, int z) {
            return alongX ? x : z;
        }

        int across(int x, int z) {
            return alongX ? z : x;
        }

        /** Offset of the river's middle from the axis. */
        double centre(int along) {
            return 40 * n2(along * 0.003, seed)
                    + 14 * n2(along * 0.009, seed + 41.9)
                    + 5 * n2(along * 0.025, seed + 83.3);
        }

        /** Distance from the river's middle, perpendicular to it. */
        double distance(int along, int across) {
            double slope = (centre(along + 2) - centre(along - 2)) / 4;
            return Math.abs(across - centre(along)) / Math.sqrt(1 + slope * slope);
        }

        /** Half the width, which varies and gets wider towards the lake. */
        double halfWidth(int along, int across) {
            double halfWidth = 15 + 6 * n2(along * 0.0045, seed + 7.7) + 2 * n2(along * 0.013, seed + 29.3);
            halfWidth += 8 * (1 - smooth((Math.abs(along) - 80) / 120.0));
            halfWidth += 1.5 * n2(along * 0.07 + seed, across * 0.07);
            return Math.max(halfWidth, 8);
        }

        /** Additional depth in the middle. */
        double depth(int along) {
            return 4.5 + 2 * n2(along * 0.008, seed + 13.9);
        }

        /** Distance over which the land rises, from steep banks to wide meadows. */
        double bankWidth(int along) {
            return Math.max(6, 22 + 14 * n2(along * 0.005, seed + 77.7));
        }
    }

    static double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    /** Smoothstep, clamped to 0 and 1. */
    static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Mixes a hash's bits. */
    static long mix(long h) {
        h = (h ^ (h >>> 16)) * 2246822519L;
        h ^= h >>> 13;
        return h;
    }

    /** Hash in [-1, 1]. */
    static double h2(int x, int z) {
        long h = mix((long) x * 374761393L + (long) z * 668265263L);
        return (h & 0x7FFFFFFFL) / (double) 0x7FFFFFFFL * 2.0 - 1.0;
    }

    /** Value noise in [-1, 1] with a cell size of 1. */
    static double n2(double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = fade(x - ix);
        double fz = fade(z - iz);
        return lerp(lerp(h2(ix, iz), h2(ix + 1, iz), fx), lerp(h2(ix, iz + 1), h2(ix + 1, iz + 1), fx), fz);
    }

    private static double fade(double t) {
        return t * t * (3 - 2 * t);
    }
}
