package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Finds room for an entity near a spot, so a teleport doesn't leave it stuck in a wall. A spot has
 * room when the entity's hitbox, at its current size, overlaps nothing solid: water, cobwebs and
 * plants all count.
 */
public final class SafeSpot {
    /** Which way to look for room when the spot itself has none. */
    public enum Search {
        /** Go there regardless. */
        NONE,
        /** Straight up, a block at a time. Above the build limit there is always room. */
        UP,
        /** Straight down, a block at a time. Below the world there is always room: the void. */
        DOWN,
        /** Around the spot at the same height, in widening squares, up to a range. */
        SIDEWAYS;

        public static Search fromJson(JsonObject json, String key) {
            String name = GsonHelper.getAsString(json, key, "none");
            return switch (name) {
                case "none" -> NONE;
                case "up" -> UP;
                case "down" -> DOWN;
                case "sideways" -> SIDEWAYS;
                default -> throw new IllegalArgumentException("unknown " + key + " '" + name + "' (none, up, down, sideways)");
            };
        }
    }

    /** How far below the world a downward search goes; there is nothing to stand on down there. */
    private static final int VOID_DEPTH = 64;

    private SafeSpot() {
    }

    /**
     * The nearest spot with room for the entity, searching from {@code spot} the given way, or
     * null if a sideways search finds none within {@code range} blocks.
     */
    @Nullable
    public static Vec3 find(Entity entity, ServerLevel level, Vec3 spot, Search search, int range) {
        if (search == Search.NONE || fits(entity, level, spot)) {
            return spot;
        }
        switch (search) {
            case UP -> {
                for (int dy = 1; spot.y + dy <= level.getMaxBuildHeight(); dy++) {
                    Vec3 candidate = spot.add(0, dy, 0);
                    if (fits(entity, level, candidate)) {
                        return candidate;
                    }
                }
            }
            case DOWN -> {
                for (int dy = 1; spot.y - dy >= level.getMinBuildHeight() - VOID_DEPTH; dy++) {
                    Vec3 candidate = spot.add(0, -dy, 0);
                    if (fits(entity, level, candidate)) {
                        return candidate;
                    }
                }
            }
            case SIDEWAYS -> {
                for (int ring = 1; ring <= range; ring++) {
                    for (int dx = -ring; dx <= ring; dx++) {
                        for (int dz = -ring; dz <= ring; dz++) {
                            // Only the edge of this square; the inside was tried already.
                            if (Math.abs(dx) != ring && Math.abs(dz) != ring) {
                                continue;
                            }
                            Vec3 candidate = spot.add(dx, 0, dz);
                            if (fits(entity, level, candidate)) {
                                return candidate;
                            }
                        }
                    }
                }
            }
            default -> {
            }
        }
        return null;
    }

    private static boolean fits(Entity entity, ServerLevel level, Vec3 at) {
        // Loads the chunk first: an unloaded one would look empty.
        level.getChunkAt(BlockPos.containing(at));
        AABB box = entity.getBoundingBox().move(at.subtract(entity.position()));
        return level.noCollision(entity, box);
    }
}
