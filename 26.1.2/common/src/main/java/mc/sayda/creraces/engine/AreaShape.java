package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The shape of an area for entity searches and block areas:
 * <pre>{ "position": {...}, "shape": "sphere", "radius": 5, "height": 2, "angle": 60, "width": 1 }</pre>
 * <ul>
 * <li>sphere and cube are around the position.</li>
 * <li>circle and square are flat, "height" blocks tall.</li>
 * <li>ring and shell are the edge of a circle or sphere, "width" blocks thick.</li>
 * <li>cone and line go where the caster looks, "radius" blocks far. A cone opens "angle" degrees, a
 * line is "width" thick. Without "pierce_blocks" a line ends at the first solid block, which counts
 * too.</li>
 * <li>disc and wall face the caster, "width" blocks thick. A wall stays upright, with "radius" to
 * each side and "height".</li>
 * <li>dome is the top half of a shell.</li>
 * <li>pillar goes up "radius" blocks from the position, "width" blocks thick.</li>
 * <li>dot is the block at the position and the space in front of it, for placing or breaking.</li>
 * </ul>
 */
@SuppressWarnings("null")
public final class AreaShape {
    /** How far around a dot counts as touching it. */
    private static final double DOT_REACH = 1e-4;

    public enum Shape {
        SPHERE, CUBE, CIRCLE, SQUARE, RING, SHELL, DOME, CONE, LINE, DISC, WALL, PILLAR, DOT;

        /** Whether distance is only measured horizontally. */
        boolean isFlat() {
            return this == CIRCLE || this == SQUARE || this == RING;
        }

        boolean hasHeight() {
            return isFlat() || this == WALL;
        }

        /** Whether it faces the caster's view. */
        boolean standsAcross() {
            return this == DISC || this == WALL;
        }
    }

    private final Position position;
    private final Shape shape;
    private final ScalingValue radius;
    private final ScalingValue height;
    private final ScalingValue angle;
    private final ScalingValue width;
    private final boolean pierceBlocks;

    private AreaShape(Position position, Shape shape, ScalingValue radius, ScalingValue height, ScalingValue angle,
            ScalingValue width, boolean pierceBlocks) {
        this.position = position;
        this.shape = shape;
        this.radius = radius;
        this.height = height;
        this.angle = angle;
        this.width = width;
        this.pierceBlocks = pierceBlocks;
    }

    public static AreaShape fromJson(JsonObject json, double defaultRadius) {
        String name = GsonHelper.getAsString(json, "shape", "sphere");
        Shape shape;
        try {
            shape = Shape.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown shape '" + name
                    + "' (sphere, cube, circle, square, ring, shell, dome, cone, line, disc, wall, pillar, dot)");
        }
        return new AreaShape(
                Position.fromJson(json, "position", Position.of(Position.Source.SELF)),
                shape,
                ScalingValue.fromJson(json, "radius", defaultRadius),
                ScalingValue.fromJson(json, "height", 2.0),
                ScalingValue.fromJson(json, "angle", 60.0),
                ScalingValue.fromJson(json, "width", 1.0),
                GsonHelper.getAsBoolean(json, "pierce_blocks", true));
    }

    /** The area for one cast, capped at {@code maxRadius} if it's above 0. Null if the position can't be resolved. */
    @Nullable
    public Placed place(Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos, double maxRadius) {
        Vec3 center = position.resolve(caster, target, slot, interactPos);
        if (center == null) {
            return null;
        }
        double r = cap(radius.evaluate(caster, target, slot, interactPos), maxRadius);
        double halfHeight = shape.hasHeight() ? cap(height.evaluate(caster, target, slot, interactPos) / 2, maxRadius)
                : r;
        double halfAngle =
                Math.toRadians(Math.min(180, Math.max(0, angle.evaluate(caster, target, slot, interactPos))) / 2);
        double halfWidth = Math.max(0, width.evaluate(caster, target, slot, interactPos)) / 2;
        LivingEntity source = CastSource.self(caster);
        // Walls stay upright
        Vec3 facing = shape == Shape.WALL ? Vec3.directionFromRotation(0, source.getYRot()) : source.getLookAngle();
        BlockPos stop = null;
        if (shape == Shape.LINE && !pierceBlocks) {
            BlockHitResult blocked = Position.firstSolidBlock(source, center, center.add(facing.scale(r)));
            if (blocked.getType() != HitResult.Type.MISS) {
                r = center.distanceTo(blocked.getLocation());
                stop = blocked.getBlockPos();
            }
        }
        return new Placed(shape, center, facing, r, halfHeight, Math.cos(halfAngle), halfWidth, stop);
    }

    private static double cap(double value, double max) {
        return Math.max(0, max > 0 ? Math.min(value, max) : value);
    }

    /** One cast's area, with the block a line stopped at. */
    public record Placed(Shape shape, Vec3 center, Vec3 facing, double radius, double halfHeight, double cosHalfAngle,
            double halfWidth, @Nullable BlockPos stopBlock) {

        /** The bounds. Exact for square shapes and pillars. */
        public AABB bounds() {
            if (shape == Shape.PILLAR) {
                return new AABB(center.x - halfWidth, center.y, center.z - halfWidth,
                        center.x + halfWidth, center.y + radius, center.z + halfWidth);
            }
            if (shape == Shape.DOT) {
                return new AABB(center, center).inflate(DOT_REACH);
            }
            double reach = shape.standsAcross() ? radius + halfWidth : radius;
            return new AABB(center, center).inflate(reach, shape.hasHeight() ? halfHeight : reach, reach);
        }

        /** Whether any part of the hitbox is in the area. */
        public boolean touches(LivingEntity entity) {
            AABB box = entity.getBoundingBox();
            return switch (shape) {
                case SPHERE, CIRCLE -> distanceTo(box, shape.isFlat()) <= radius;
                case CUBE, SQUARE, PILLAR, DOT -> bounds().intersects(box);
                case RING, SHELL -> distanceTo(box, shape.isFlat()) <= radius
                        && farthestFrom(box, shape.isFlat()) >= innerRadius();
                case DOME -> box.maxY >= center.y && distanceTo(box, false) <= radius
                        && farthestFrom(box, false) >= innerRadius();
                case CONE -> distanceTo(box, false) <= radius && withinAngle(box.getCenter());
                case LINE -> nearLine(box.getCenter(), entity.getBbWidth() / 2);
                case DISC -> distanceTo(box, false) <= Math.hypot(radius, halfWidth)
                        && fromPlane(box, facing) <= halfWidth;
                case WALL -> bounds().intersects(box) && fromPlane(box, facing) <= halfWidth
                        && fromPlane(box, across()) <= radius;
            };
        }

        public boolean contains(Vec3 point) {
            Vec3 offset = point.subtract(center);
            double acrossGround = offset.x * offset.x + offset.z * offset.z;
            double inner = innerRadius();
            return switch (shape) {
                case SPHERE -> offset.lengthSqr() <= radius * radius;
                case CIRCLE -> acrossGround <= radius * radius && Math.abs(offset.y) <= halfHeight;
                case CUBE, SQUARE, PILLAR -> bounds().contains(point);
                case RING -> acrossGround <= radius * radius && acrossGround >= inner * inner
                        && Math.abs(offset.y) <= halfHeight;
                case SHELL -> offset.lengthSqr() <= radius * radius && offset.lengthSqr() >= inner * inner;
                case DOME -> offset.y >= 0 && offset.lengthSqr() <= radius * radius
                        && offset.lengthSqr() >= inner * inner;
                case CONE -> offset.length() <= radius && withinAngle(point);
                case LINE -> nearLine(point, 0) || stopBlock != null && stopBlock.equals(BlockPos.containing(point));
                case DISC -> {
                    double along = offset.dot(facing);
                    yield Math.abs(along) <= halfWidth && offset.subtract(facing.scale(along)).length() <= radius;
                }
                case WALL -> Math.abs(offset.dot(facing)) <= halfWidth && Math.abs(offset.dot(across())) <= radius
                        && Math.abs(offset.y) <= halfHeight;
                case DOT -> dotBlocks().contains(BlockPos.containing(point));
            };
        }

        /** Blocks whose centre is in the area, or that a dot touches. */
        public List<BlockPos> blocks() {
            if (shape == Shape.DOT) {
                return dotBlocks();
            }
            AABB box = bounds();
            List<BlockPos> blocks = new ArrayList<>();
            BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
            BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
            for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                if (contains(Vec3.atCenterOf(pos))) {
                    blocks.add(pos.immutable());
                }
            }
            // A line's last block can be outside the bounds
            if (stopBlock != null && !blocks.contains(stopBlock)) {
                blocks.add(stopBlock);
            }
            return blocks;
        }

        /** The block a dot touches and the one in front of it. The same block if the dot isn't on a face. */
        private List<BlockPos> dotBlocks() {
            BlockPos touched = BlockPos.containing(center.add(facing.scale(DOT_REACH)));
            BlockPos before = BlockPos.containing(center.subtract(facing.scale(DOT_REACH)));
            return touched.equals(before) ? List.of(touched) : List.of(touched, before);
        }

        /** Distance to the closest point of the box. */
        public double distanceTo(AABB box, boolean flat) {
            double dx = Math.max(Math.max(box.minX - center.x, 0), center.x - box.maxX);
            double dy = flat ? 0 : Math.max(Math.max(box.minY - center.y, 0), center.y - box.maxY);
            double dz = Math.max(Math.max(box.minZ - center.z, 0), center.z - box.maxZ);
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        /** Distance to the furthest corner of the box. */
        private double farthestFrom(AABB box, boolean flat) {
            double dx = Math.max(Math.abs(box.minX - center.x), Math.abs(box.maxX - center.x));
            double dy = flat ? 0 : Math.max(Math.abs(box.minY - center.y), Math.abs(box.maxY - center.y));
            double dz = Math.max(Math.abs(box.minZ - center.z), Math.abs(box.maxZ - center.z));
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        /** The radius of a ring's or shell's hole. */
        private double innerRadius() {
            return Math.max(0, radius - 2 * halfWidth);
        }

        /** The horizontal direction along a wall. */
        private Vec3 across() {
            return new Vec3(-facing.z, 0, facing.x);
        }

        /** Distance from the box to the plane through the centre, 0 if they cross. */
        private double fromPlane(AABB box, Vec3 normal) {
            double halfDepth = (box.getXsize() * Math.abs(normal.x) + box.getYsize() * Math.abs(normal.y)
                    + box.getZsize() * Math.abs(normal.z)) / 2;
            return Math.max(0, Math.abs(box.getCenter().subtract(center).dot(normal)) - halfDepth);
        }

        private boolean withinAngle(Vec3 point) {
            Vec3 offset = point.subtract(center);
            double length = offset.length();
            // Right at the tip counts as inside
            return length < 1e-3 || offset.dot(facing) / length >= cosHalfAngle;
        }

        private boolean nearLine(Vec3 point, double extraReach) {
            Vec3 offset = point.subtract(center);
            double along = offset.dot(facing);
            if (along < -extraReach || along > radius + extraReach) {
                return false;
            }
            return offset.subtract(facing.scale(along)).length() <= halfWidth + extraReach;
        }
    }
}
