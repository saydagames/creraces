package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A place in the world, read from a "position" object:
 * <pre>{ "from": "self" | "eyes" | "target" | "block" | "look" | "aim" | "origin" | "spawn", "x": 0, "y": 0, "z": 0,
 *   "forward": 0, "right": 0, "range": 10, "adjacent": false, "math": "floor" }</pre>
 * Entities use their feet and blocks their corner. "block" is the interacted block and "look" the
 * one under the crosshair ("adjacent" for the space in front of it). "aim" is the exact spot looked
 * at, or the end of the range. "origin" is 0, 0, 0. <p> Offsets are scaling values. "forward" and
 * "right" are relative to the caster's horizontal facing.
 */
@SuppressWarnings("null")
public final class Position {
    /** Where a position starts from. AUTO is the target, or the caster without one. */
    public enum Source {
        AUTO, SELF, EYES, TARGET, BLOCK, LOOK, AIM, ORIGIN, SPAWN
    }

    private static final double DEFAULT_LOOK_RANGE = 10.0;

    private final Source source;
    private final ScalingValue x;
    private final ScalingValue y;
    private final ScalingValue z;
    private final ScalingValue forward;
    private final ScalingValue right;
    private final ScalingValue range;
    private final boolean adjacent;
    private final ScalingValue.MathOp math;

    private Position(Source source, ScalingValue x, ScalingValue y, ScalingValue z, ScalingValue forward,
            ScalingValue right, ScalingValue range, boolean adjacent, ScalingValue.MathOp math) {
        this.source = source;
        this.x = x;
        this.y = y;
        this.z = z;
        this.forward = forward;
        this.right = right;
        this.range = range;
        this.adjacent = adjacent;
        this.math = math;
    }

    public static Position of(Source source) {
        return of(source, 0);
    }

    public static Position of(Source source, double yOffset) {
        return new Position(source, ScalingValue.fixed(0), ScalingValue.fixed(yOffset), ScalingValue.fixed(0),
                ScalingValue.fixed(0), ScalingValue.fixed(0), ScalingValue.fixed(DEFAULT_LOOK_RANGE), false,
                ScalingValue.MathOp.FLOOR);
    }

    public static Position fromJson(JsonObject json, String key, Position fallback) {
        if (!json.has(key) || !json.get(key).isJsonObject()) {
            return fallback;
        }
        JsonObject obj = json.getAsJsonObject(key);
        String from = GsonHelper.getAsString(obj, "from", "self");
        Source source = parseSource(from);
        if (source == null) {
            CreRaces.LOGGER.error("Unknown position source '{}' in {}; using \"self\"", from, obj);
            source = Source.SELF;
        }
        return new Position(source,
                ScalingValue.fromJson(obj, "x", 0.0),
                ScalingValue.fromJson(obj, "y", 0.0),
                ScalingValue.fromJson(obj, "z", 0.0),
                ScalingValue.fromJson(obj, "forward", 0.0),
                ScalingValue.fromJson(obj, "right", 0.0),
                ScalingValue.fromJson(obj, "range", DEFAULT_LOOK_RANGE),
                GsonHelper.getAsBoolean(obj, "adjacent", false),
                ScalingValue.parseMath(obj, ScalingValue.MathOp.FLOOR));
    }

    @Nullable
    public static Source parseSource(String name) {
        return switch (name) {
            case "self" -> Source.SELF;
            case "eyes" -> Source.EYES;
            case "target" -> Source.TARGET;
            case "block" -> Source.BLOCK;
            case "look" -> Source.LOOK;
            case "aim" -> Source.AIM;
            case "origin" -> Source.ORIGIN;
            case "spawn" -> Source.SPAWN;
            default -> null;
        };
    }

    /** Null if there is no target or block. */
    @Nullable
    public Vec3 resolve(Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Vec3 base = base(caster, target, interactPos);
        if (base == null) {
            return null;
        }
        Vec3 point = base.add(x.evaluate(caster, target, slot, interactPos),
                y.evaluate(caster, target, slot, interactPos),
                z.evaluate(caster, target, slot, interactPos));
        double ahead = forward.evaluate(caster, target, slot, interactPos);
        double aside = right.evaluate(caster, target, slot, interactPos);
        if (ahead != 0 || aside != 0) {
            double yaw = Math.toRadians(CastSource.self(caster).getYRot());
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            point = point.add(-sin * ahead - cos * aside, 0, cos * ahead - sin * aside);
        }
        return point;
    }

    @Nullable
    public BlockPos resolveBlock(Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Vec3 point = resolve(caster, target, slot, interactPos);
        return point != null ? toBlock(point, math) : null;
    }

    @Nullable
    private Vec3 base(Player caster, @Nullable LivingEntity target, @Nullable BlockPos interactPos) {
        LivingEntity self = CastSource.self(caster);
        return switch (source) {
            case AUTO -> (target != null ? target : self).position();
            case SELF -> self.position();
            case EYES -> self.getEyePosition();
            case TARGET -> target != null ? target.position() : null;
            case BLOCK -> interactPos != null ? Vec3.atLowerCornerOf(interactPos) : null;
            case LOOK -> {
                BlockHitResult hit = raycast(caster.level(), self, range.evaluate(caster, target));
                if (hit.getType() == HitResult.Type.MISS) {
                    yield null;
                }
                BlockPos block = adjacent ? hit.getBlockPos().relative(hit.getDirection()) : hit.getBlockPos();
                yield Vec3.atLowerCornerOf(block);
            }
            case AIM -> aimedAt(caster, self, range.evaluate(caster, target));
            case ORIGIN -> Vec3.ZERO;
            case SPAWN -> Vec3.atLowerCornerOf(caster.level().getRespawnData().pos());
        };
    }

    /** The position without offsets, for the position(...) scaling value. */
    @Nullable
    public static Vec3 base(Source source, Player caster, @Nullable LivingEntity target,
            @Nullable BlockPos interactPos) {
        return of(source).base(caster, target, interactPos);
    }

    public static BlockPos toBlock(Vec3 point, ScalingValue.MathOp math) {
        return new BlockPos(round(point.x, math), round(point.y, math), round(point.z, math));
    }

    private static int round(double coordinate, ScalingValue.MathOp math) {
        return switch (math) {
            case ROUND -> (int) Math.round(coordinate);
            case CEIL -> (int) Math.ceil(coordinate);
            default -> (int) Math.floor(coordinate);
        };
    }

    /**
     * What the viewer looks at within {@code range}: the feet of the first entity, or the point on
     * a solid block, or the end of the range.
     */
    public static Vec3 aimedAt(Player caster, LivingEntity viewer, double range) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 look = viewer.getViewVector(1f);
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult wall = firstSolidBlock(viewer, eye, end);
        if (wall.getType() != HitResult.Type.MISS) {
            end = wall.getLocation();
        }
        AABB swept = viewer.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer.level(), viewer, eye, end, swept,
                entity -> entity instanceof LivingEntity living && living != caster && living != viewer
                        && living.isAlive() && !living.isSpectator(), WorldUtils.LOOK_MARGIN);
        return hit != null ? hit.getEntity().position() : end;
    }

    /** The first solid block between two points, or a miss. Goes through grass and flowers. */
    public static BlockHitResult firstSolidBlock(Entity source, Vec3 start, Vec3 end) {
        return source.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                source));
    }

    /** Ignores fluids. */
    public static BlockHitResult raycast(Level level, Entity viewer, double range) {
        Vec3 eye = viewer.getEyePosition(1f);
        return level.clip(new ClipContext(eye, eye.add(viewer.getViewVector(1f).scale(range)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, viewer));
    }
}
