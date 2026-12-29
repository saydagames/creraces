package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AimOffset;
import mc.sayda.creraces.engine.CastSource;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.SpiritMobilityHandler;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Spawns "count" particles at "position". "spread" scatters them and "speed" is their motion.
 * <p>A "shape" places them in a pattern instead, with "radius", "points" or "spacing", "axis",
 * "height", "fill", "rotations" and "spin". "line" and "cone" go where the caster looks, "length"
 * blocks far. Without "count" each point gets one particle.
 * <p>Some particles need a "block", "item" or "color", or "particle" can be in vanilla's own
 * format. "viewer_condition" limits who sees them.
 */
@SuppressWarnings("null")
public class SpawnParticlesAction implements ActionRegistry.RaceAction {
    /** One particle per point, for shapes without "count". */
    private static final int ONE_PER_POINT = -1;
    /** Limits "spacing", for the network's sake. */
    private static final int MAX_POINTS = 400;

    private interface ParticlePattern {
        void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center, ParticleSpec particle,
                int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos);
    }

    /** A particle, with an entity_effect's colour as RGB from 0 to 1. */
    private record ParticleSpec(ParticleOptions options, @Nullable Vec3 tint) {
    }

    private final ParticleSpec particle;
    @Nullable
    private final ScalingValue count;
    private final ScalingValue speed;
    private final ScalingValue spreadX;
    private final ScalingValue spreadY;
    private final ScalingValue spreadZ;
    private final ScalingValue spin;
    private final Position position;
    @Nullable
    private final ParticlePattern pattern;
    /** Checked with each player nearby as the target, null for everyone. */
    @Nullable
    private final Condition viewers;

    private SpawnParticlesAction(ParticleSpec particle, @Nullable ScalingValue count, ScalingValue speed,
            ScalingValue spreadX, ScalingValue spreadY, ScalingValue spreadZ, ScalingValue spin, Position position,
            @Nullable ParticlePattern pattern, @Nullable Condition viewers) {
        this.particle = particle;
        this.count = count;
        this.speed = speed;
        this.spreadX = spreadX;
        this.spreadY = spreadY;
        this.spreadZ = spreadZ;
        this.spin = spin;
        this.position = position;
        this.pattern = pattern;
        this.viewers = viewers;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(player.level() instanceof ServerLevel level)) {
            return true;
        }
        int particleCount = count == null ? ONE_PER_POINT : (int) count.evaluate(player, target, slot, interactPos);
        Vec3 center = position.resolve(player, target, slot, interactPos);
        if (count != null && particleCount <= 0 || center == null) {
            return true;
        }
        double motion = speed.evaluate(player, target, slot, interactPos);
        if (pattern != null) {
            pattern.spawn(level, player, viewers, center, particle, particleCount, motion,
                    spin.evaluate(player, target, slot, interactPos), target, slot, interactPos);
        } else {
            send(level, player, viewers, particle, center, particleCount,
                    spreadX.evaluate(player, target, slot, interactPos),
                    spreadY.evaluate(player, target, slot, interactPos),
                    spreadZ.evaluate(player, target, slot, interactPos), motion);
        }
        return true;
    }

    private static void send(ServerLevel level, Player caster, @Nullable Condition viewers, ParticleSpec particle,
            Vec3 at, int count, double spreadX, double spreadY, double spreadZ, double speed) {
        Vec3 tint = particle.tint();
        if (tint == null) {
            sendToViewers(level, caster, viewers, particle.options(), at.x, at.y, at.z, count, spreadX, spreadY,
                    spreadZ, speed);
            return;
        }
        // entity_effect's colour is its motion, which only works with a count of 0. So send these
        // one by one with our own spread
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            sendToViewers(level, caster, viewers, particle.options(), at.x + random.nextGaussian() * spreadX,
                    at.y + random.nextGaussian() * spreadY, at.z + random.nextGaussian() * spreadZ,
                    0, tint.x, tint.y, tint.z, 1.0);
        }
    }

    private static void sendToViewers(ServerLevel level, Player caster, @Nullable Condition viewers,
            ParticleOptions particle, double x, double y, double z, int count, double spreadX, double spreadY,
            double spreadZ, double speed) {
        if (viewers != null) {
            sendToChosen(level, caster, viewers, particle, x, y, z, count, spreadX, spreadY, spreadZ, speed);
        } else if (SpiritMobilityHandler.isOnSpiritPlane(caster)) {
            SpiritMobilityHandler.sendParticlesIfSpirit(level, particle, x, y, z, count, spreadX, spreadY, spreadZ,
                    speed);
        } else {
            level.sendParticles(particle, x, y, z, count, spreadX, spreadY, spreadZ, speed);
        }
    }

    /** Sends to players who pass "viewer_condition". On the spirit plane only spirits see it. */
    private static void sendToChosen(ServerLevel level, Player caster, Condition viewers, ParticleOptions particle,
            double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double speed) {
        boolean spirit = SpiritMobilityHandler.isOnSpiritPlane(caster);
        for (ServerPlayer viewer : level.players()) {
            if ((!spirit || SpiritMobilityHandler.isOnSpiritPlane(viewer))
                    && viewers.evaluate(caster, viewer, null, null)) {
                level.sendParticles(viewer, particle, false, x, y, z, count, spreadX, spreadY, spreadZ, speed);
            }
        }
    }

    /** Spreads the count evenly across the points. */
    private static int countAtPoint(int point, int totalCount, int points) {
        if (totalCount == ONE_PER_POINT) {
            return 1;
        }
        return totalCount / points + (point < totalCount % points ? 1 : 0);
    }

    /** From "points", or "spacing" in blocks. */
    private record Density(ScalingValue points, @Nullable ScalingValue spacing) {
        /** For an outline of this length. */
        int along(double length, Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            return spreadOver(length, 1, caster, target, slot, interactPos);
        }

        /** For a surface of this area. */
        int across(double area, Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            return spreadOver(area, 2, caster, target, slot, interactPos);
        }

        private int spreadOver(double size, int dimensions, Player caster, @Nullable LivingEntity target,
                @Nullable AbilitySlot slot, @Nullable BlockPos interactPos) {
            if (spacing == null) {
                return (int) points.evaluate(caster, target, slot, interactPos);
            }
            double gap = spacing.evaluate(caster, target, slot, interactPos);
            return gap <= 0 ? 0 : (int) Math.min(MAX_POINTS, Math.ceil(size / Math.pow(gap, dimensions)));
        }
    }

    /**
     * The two directions of a flat pattern, from "axis": "x", "y", "z", "look" for facing where the
     * caster looks, or "facing" for the same but upright.
     */
    private record Plane(Vec3 side, Vec3 up) {
        static Plane of(String axis, Player caster) {
            return switch (axis) {
                case "x" -> new Plane(new Vec3(0, 0, 1), new Vec3(0, 1, 0));
                case "z" -> new Plane(new Vec3(1, 0, 0), new Vec3(0, 1, 0));
                case "look", "facing" -> {
                    LivingEntity source = CastSource.self(caster);
                    Vec3 forward = Vec3.directionFromRotation(0, source.getYRot());
                    Vec3 right = new Vec3(-forward.z, 0, forward.x);
                    Vec3 up = axis.equals("look") ? right.cross(source.getLookAngle()) : new Vec3(0, 1, 0);
                    yield new Plane(right, up);
                }
                default -> new Plane(new Vec3(1, 0, 0), new Vec3(0, 0, 1));
            };
        }

        Vec3 at(double alongSide, double alongUp) {
            return side.scale(alongSide).add(up.scale(alongUp));
        }
    }

    /** Points on a ring. "spin" turns it over time. */
    private record CirclePattern(ScalingValue radius, Density points, String axis) implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double r = radius.evaluate(caster, target, slot, interactPos);
            int pointCount = points.along(2 * Math.PI * r, caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            Plane plane = Plane.of(axis, caster);
            double spinOffset = level.getGameTime() * spin;
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    double angle = (2 * Math.PI * i / pointCount) + spinOffset;
                    send(level, caster, viewers, particle,
                            center.add(plane.at(Math.cos(angle) * r, Math.sin(angle) * r)),
                            pointParticles, 0, 0, 0, speed);
                }
            }
        }
    }

    /** Random points in a disc. */
    private record DiscPattern(ScalingValue radius, Density points, String axis) implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double maxRadius = radius.evaluate(caster, target, slot, interactPos);
            int pointCount = points.across(Math.PI * maxRadius * maxRadius, caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            Plane plane = Plane.of(axis, caster);
            RandomSource random = level.getRandom();
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    // Square root for an even density
                    double r = maxRadius * Math.sqrt(random.nextDouble());
                    double angle = 2 * Math.PI * random.nextDouble();
                    send(level, caster, viewers, particle,
                            center.add(plane.at(Math.cos(angle) * r, Math.sin(angle) * r)),
                            pointParticles, 0, 0, 0, speed);
                }
            }
        }
    }

    /** Points on the outline of a square or rectangle, or random ones inside it with "fill". */
    private record SquarePattern(ScalingValue radius, @Nullable ScalingValue height, Density points,
            String axis, boolean fill) implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double halfSide = radius.evaluate(caster, target, slot, interactPos);
            double halfUp = height != null ? height.evaluate(caster, target, slot, interactPos) / 2 : halfSide;
            double perimeter = 4 * (halfSide + halfUp);
            int pointCount = fill ? points.across(4 * halfSide * halfUp, caster, target, slot, interactPos)
                    : points.along(perimeter, caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            Plane plane = Plane.of(axis, caster);
            RandomSource random = level.getRandom();
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    Vec3 offset = fill
                            ? plane.at((random.nextDouble() * 2 - 1) * halfSide, (random.nextDouble() * 2 - 1) * halfUp)
                            : around(plane, halfSide, halfUp, perimeter * i / pointCount);
                    send(level, caster, viewers, particle, center.add(offset), pointParticles, 0, 0, 0, speed);
                }
            }
        }

        /** Goes around from the lower left corner. */
        private static Vec3 around(Plane plane, double halfSide, double halfUp, double distance) {
            double bottomEnd = 2 * halfSide;
            double rightEnd = bottomEnd + 2 * halfUp;
            double topEnd = rightEnd + 2 * halfSide;
            if (distance < bottomEnd) {
                return plane.at(-halfSide + distance, -halfUp);
            }
            if (distance < rightEnd) {
                return plane.at(halfSide, -halfUp + distance - bottomEnd);
            }
            if (distance < topEnd) {
                return plane.at(halfSide - (distance - rightEnd), halfUp);
            }
            return plane.at(-halfSide, halfUp - (distance - topEnd));
        }
    }

    private record SpherePattern(ScalingValue radius, Density points) implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double r = radius.evaluate(caster, target, slot, interactPos);
            int pointCount = points.across(4 * Math.PI * r * r, caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            double spinOffset = level.getGameTime() * spin;
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    // Fibonacci sphere, for evenly spread points
                    double phi = Math.acos(1 - 2 * (i + 0.5) / pointCount);
                    double theta = (Math.PI * (1 + Math.sqrt(5)) * (i + 0.5)) + spinOffset;
                    Vec3 offset = new Vec3(r * Math.sin(phi) * Math.cos(theta), r * Math.sin(phi) * Math.sin(theta),
                            r * Math.cos(phi));
                    send(level, caster, viewers, particle, center.add(offset), pointParticles, 0, 0, 0, speed);
                }
            }
        }
    }

    /** A spiral up to "height" with "rotations" turns. */
    private record HelixPattern(ScalingValue radius, ScalingValue height, Density points,
            ScalingValue rotations) implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double r = radius.evaluate(caster, target, slot, interactPos);
            double h = height.evaluate(caster, target, slot, interactPos);
            double turns = rotations.evaluate(caster, target, slot, interactPos);
            int pointCount = points.along(Math.hypot(2 * Math.PI * r * turns, h), caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            double spinOffset = level.getGameTime() * spin;
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    double t = (double) i / pointCount;
                    double angle = (2 * Math.PI * turns * t) + spinOffset;
                    send(level, caster, viewers, particle, center.add(Math.cos(angle) * r, t * h, Math.sin(angle) * r),
                            pointParticles, 0, 0, 0, speed);
                }
            }
        }
    }

    /** Points along the caster's view, up to the first solid block unless they pierce. */
    private record LinePattern(ScalingValue length, Density points, AimOffset aim, boolean pierceBlocks)
            implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            LivingEntity source = CastSource.self(caster);
            Vec3 direction = aim.direction(source, caster, target, slot, interactPos);
            double l = length.evaluate(caster, target, slot, interactPos);
            if (!pierceBlocks) {
                BlockHitResult wall = Position.firstSolidBlock(source, center, center.add(direction.scale(l)));
                if (wall.getType() != HitResult.Type.MISS) {
                    l = center.distanceTo(wall.getLocation());
                }
            }
            int pointCount = points.along(l, caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    double t = pointCount == 1 ? 0 : (double) i / (pointCount - 1);
                    send(level, caster, viewers, particle, center.add(direction.scale(t * l)), pointParticles,
                            0, 0, 0, speed);
                }
            }
        }
    }

    /** Points on the edges of a box. */
    private record CubePattern(ScalingValue radius, @Nullable ScalingValue height, Density points)
            implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double half = radius.evaluate(caster, target, slot, interactPos);
            double halfUp = height != null ? height.evaluate(caster, target, slot, interactPos) / 2 : half;
            double edges = 16 * half + 8 * halfUp;
            int pointCount = points.along(edges, caster, target, slot, interactPos);
            if (half <= 0 || pointCount <= 0) {
                return;
            }
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    Vec3 offset = onEdges(half, halfUp, edges * i / pointCount);
                    send(level, caster, viewers, particle, center.add(offset), pointParticles, 0, 0, 0, speed);
                }
            }
        }

        /** Along x first, then z, then up. */
        private static Vec3 onEdges(double half, double halfUp, double distance) {
            double flatEdge = 2 * half;
            int edge = (int) (distance / flatEdge);
            if (edge < 8) {
                double along = distance - edge * flatEdge - half;
                double side = edge % 2 == 0 ? -half : half;
                double y = edge % 4 < 2 ? -halfUp : halfUp;
                return edge < 4 ? new Vec3(along, y, side) : new Vec3(side, y, along);
            }
            double rest = distance - 8 * flatEdge;
            int corner = Math.min(3, (int) (rest / (2 * halfUp)));
            return new Vec3(corner % 2 == 0 ? -half : half, rest - corner * 2 * halfUp - halfUp,
                    corner < 2 ? -half : half);
        }
    }

    /** Random points on the side of a cone around the caster's view. */
    private record ConePattern(ScalingValue length, ScalingValue angle, Density points, AimOffset aim)
            implements ParticlePattern {
        @Override
        public void spawn(ServerLevel level, Player caster, @Nullable Condition viewers, Vec3 center,
                ParticleSpec particle, int totalCount,
                double speed, double spin, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos) {
            double l = length.evaluate(caster, target, slot, interactPos);
            double degrees = Math.min(180, Math.max(0, angle.evaluate(caster, target, slot, interactPos)));
            double halfAngle = Math.toRadians(degrees / 2);
            int pointCount = points.across(Math.PI * l * Math.sin(halfAngle) * l, caster, target, slot, interactPos);
            if (pointCount <= 0) {
                return;
            }
            Vec3 forward = aim.direction(CastSource.self(caster), caster, target, slot, interactPos);
            // Two directions across the view, any when looking straight up or down
            Vec3 side = forward.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 up = side.cross(forward);
            RandomSource random = level.getRandom();
            for (int i = 0; i < pointCount; i++) {
                int pointParticles = countAtPoint(i, totalCount, pointCount);
                if (pointParticles > 0) {
                    // Square root for an even density
                    double out = l * Math.sqrt(random.nextDouble());
                    double around = 2 * Math.PI * random.nextDouble();
                    Vec3 ring = side.scale(Math.cos(around)).add(up.scale(Math.sin(around)));
                    Vec3 offset = forward.scale(out * Math.cos(halfAngle)).add(ring.scale(out * Math.sin(halfAngle)));
                    send(level, caster, viewers, particle, center.add(offset), pointParticles, 0, 0, 0, speed);
                }
            }
        }
    }

    /** The point count defaults to the particle count. */
    private static ParticlePattern parsePattern(String shape, JsonObject json, ScalingValue defaultPoints) {
        ScalingValue radius = ScalingValue.fromJson(json, "radius", 1.0);
        ScalingValue height = json.has("height") ? ScalingValue.fromJson(json, "height", 0.0) : null;
        Density points = new Density(json.has("points") ? ScalingValue.fromJson(json, "points", 1.0) : defaultPoints,
                json.has("spacing") ? ScalingValue.fromJson(json, "spacing", 0.25) : null);
        String axis = GsonHelper.getAsString(json, "axis", "y");
        return switch (shape) {
            case "circle" -> new CirclePattern(radius, points, axis);
            case "disc" -> new DiscPattern(radius, points, axis);
            case "square" -> new SquarePattern(radius, height, points, axis,
                    GsonHelper.getAsBoolean(json, "fill", false));
            case "cube" -> new CubePattern(radius, height, points);
            case "sphere" -> new SpherePattern(radius, points);
            case "helix" -> new HelixPattern(radius, ScalingValue.fromJson(json, "height", 2.0), points,
                    ScalingValue.fromJson(json, "rotations", 2.0));
            case "line" -> new LinePattern(ScalingValue.fromJson(json, "length", 5.0), points,
                    AimOffset.fromJson(json), GsonHelper.getAsBoolean(json, "pierce_blocks", true));
            case "cone" -> new ConePattern(ScalingValue.fromJson(json, "length", 5.0),
                    ScalingValue.fromJson(json, "angle", 60.0), points, AimOffset.fromJson(json));
            default -> throw new IllegalArgumentException(
                    "unknown shape '" + shape + "' (circle, disc, square, cube, sphere, helix, line, cone)");
        };
    }

    /** Adds the "block" or "item" that some particles need. */
    @SuppressWarnings("unchecked")
    private static ParticleOptions parseParticle(JsonObject json, ParticleType<?> type) {
        if (type instanceof ParticleOptions simple) {
            return simple;
        }
        if (type == ParticleTypes.BLOCK || type == ParticleTypes.FALLING_DUST) {
            return new BlockParticleOption((ParticleType<BlockParticleOption>) type,
                    PlaceBlockAction.parseBlock(GsonHelper.getAsString(json, "block")).defaultBlockState());
        }
        if (type == ParticleTypes.ITEM) {
            return new ItemParticleOption((ParticleType<ItemParticleOption>) type,
                    new ItemStack(GiveItemAction.parseItem(GsonHelper.getAsString(json, "item"))));
        }
        throw new IllegalArgumentException("particle type " + BuiltInRegistries.PARTICLE_TYPE.getKey(type)
                + " is not supported");
    }

    private static ParticleSpec particleSpec(JsonObject json) {
        if (json.get("particle") != null && json.get("particle").isJsonObject()) {
            return new ParticleSpec(particleFromJson(json), null);
        }
        ParticleType<?> type = particleType(json);
        return new ParticleSpec(parseParticle(json, type), parseTint(json, type));
    }

    /** An entity_effect's "color", white by default. Null for others. */
    @Nullable
    private static Vec3 parseTint(JsonObject json, ParticleType<?> type) {
        if (type != ParticleTypes.ENTITY_EFFECT) {
            return null;
        }
        int rgb = GsonHelper.getAsColor(json, "color", 0xFFFFFFFF);
        return new Vec3((rgb >> 16 & 0xFF) / 255.0, (rgb >> 8 & 0xFF) / 255.0, (rgb & 0xFF) / 255.0);
    }

    private static ParticleType<?> particleType(JsonObject json) {
        String particleId = GsonHelper.getAsString(json, "particle");
        ResourceLocation particleLoc = ResourceLocation.tryParse(particleId);
        if (particleLoc == null || !BuiltInRegistries.PARTICLE_TYPE.containsKey(particleLoc)) {
            throw new IllegalArgumentException("unknown particle '" + particleId + "'");
        }
        return BuiltInRegistries.PARTICLE_TYPE.get(particleLoc);
    }

    /**
     * A particle with its "block" or "item", or in vanilla's format, like { "type":
     * "minecraft:dust", "color": [1, 0, 0], "scale": 2 }.
     */
    public static ParticleOptions particleFromJson(JsonObject json) {
        JsonElement element = json.get("particle");
        if (element != null && element.isJsonObject()) {
            DataResult<ParticleOptions> result = ParticleTypes.CODEC.parse(JsonOps.INSTANCE, element);
            return result.result().orElseThrow(() -> new IllegalArgumentException("malformed particle " + element
                    + ": " + result.error().map(error -> error.message()).orElse("")));
        }
        ParticleType<?> type = particleType(json);
        return parseParticle(json, type);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("spawn_particles"), json -> {
            String shape = GsonHelper.getAsString(json, "shape", "");
            ScalingValue count = json.has("count") || shape.isEmpty()
                    ? ScalingValue.fromJson(json, "count", 10.0) : null;
            ScalingValue spread = ScalingValue.fromJson(json, "spread", 0.0);
            return new SpawnParticlesAction(particleSpec(json), count,
                    ScalingValue.fromJson(json, "speed", 0.0),
                    json.has("spread_x") ? ScalingValue.fromJson(json, "spread_x", 0.0) : spread,
                    json.has("spread_y") ? ScalingValue.fromJson(json, "spread_y", 0.0) : spread,
                    json.has("spread_z") ? ScalingValue.fromJson(json, "spread_z", 0.0) : spread,
                    ScalingValue.fromJson(json, "spin", 0.0),
                    Position.fromJson(json, "position", Position.of(Position.Source.AUTO, 1.0)),
                    shape.isEmpty() ? null : parsePattern(shape, json, count != null ? count : ScalingValue.fixed(10)),
                    ConditionRegistry.optional(json, "viewer_condition"));
        });
    }
}
