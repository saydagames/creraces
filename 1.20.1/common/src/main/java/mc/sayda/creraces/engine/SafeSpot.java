package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Finds a free spot for an entity, for teleports. Only solid blocks count, not water, cobwebs or plants. */
public final class SafeSpot {
    /** Where to look if the spot isn't free. */
    public enum Search {
        /** Use the spot anyway. */
        NONE,
        UP,
        /** Ends in the void at the latest. */
        DOWN,
        /** At the same height, up to a range. */
        SIDEWAYS;

        public static Search fromJson(JsonObject json, String key) {
            String name = GsonHelper.getAsString(json, key, "none");
            return switch (name) {
                case "none" -> NONE;
                case "up" -> UP;
                case "down" -> DOWN;
                case "sideways" -> SIDEWAYS;
                default -> throw new IllegalArgumentException("unknown " + key + " '" + name
                        + "' (none, up, down, sideways)");
            };
        }
    }

    /** How far below the world to look. */
    private static final int VOID_DEPTH = 64;

    private SafeSpot() {
    }

    /** Null if a sideways search finds nothing within {@code range}. */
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
                            // Only the edge, the rest was already checked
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
        // Unloaded chunks look empty
        level.getChunkAt(BlockPos.containing(at));
        AABB box = entity.getBoundingBox().move(at.subtract(entity.position()));
        return level.noCollision(entity, box);
    }
}
