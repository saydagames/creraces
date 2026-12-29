package mc.sayda.creraces.entity;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModDataSerializers;
import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A chalk line on the floor. Its points are (x, z) offsets from the entity, since floats aren't
 * precise far from spawn. It can have candles, which drop when it's removed. With unstable chalk it
 * disappears without a floor.
 */
@SuppressWarnings("null")
public class ChalkStrokeEntity extends Entity {
    public static final int MAX_POINTS = 512;
    public static final int MAX_CANDLES = 16;
    private static final EntityDataAccessor<CompoundTag> STROKE =
            SynchedEntityData.defineId(ChalkStrokeEntity.class, ModDataSerializers.COMPOUND_TAG);
    private static final String POINTS = "Points";
    private static final String CANDLES = "Candles";
    private static final String SNUFF_AT = "SnuffAt";
    private static final String COLOR = "Color";
    public static final int WHITE = 0xFFFFFFFF;
    private static final int FLOOR_CHECK_INTERVAL = 20;
    private static final double RENDER_DISTANCE = 64;
    // Half a block up, like on a candle block
    private static final double FLAME_HEIGHT = 0.5;

    /** A candle on the line, by its offset. */
    public record LineCandle(Spell.Point at, Identifier block, boolean lit) {
        public CandleBlock candleBlock() {
            return BuiltInRegistries.BLOCK.getValue(block) instanceof CandleBlock candle ? candle
                    : (CandleBlock) Blocks.CANDLE;
        }
    }

    /** The closest point on the line, as an offset, and the distance to it. */
    public record Nearest(Spell.Point at, double distance) {
    }

    /** A candle that was taken off a line, by its position in the world. */
    public record WorldCandle(double x, double z, Identifier block, boolean lit) {
    }

    private List<Spell.Point> points = List.of();
    private List<LineCandle> candles = List.of();
    private int color = WHITE;
    // When the candles go out after a ritual, 0 for never. Server only
    private long snuffAt;

    public ChalkStrokeEntity(EntityType<? extends ChalkStrokeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Creates a line on a floor at height y. {@code offsets} are from (x, z), {@code color} is ARGB. */
    public static ChalkStrokeEntity create(Level level, double x, double y, double z, List<Spell.Point> offsets,
            int color) {
        ChalkStrokeEntity stroke = new ChalkStrokeEntity(ModEntities.CHALK_STROKE.get(), level);
        stroke.setPos(x, y, z);
        stroke.color = color;
        stroke.store(offsets.subList(0, Math.min(offsets.size(), MAX_POINTS)), List.of());
        return stroke;
    }

    /** As offsets (x, z). */
    public List<Spell.Point> points() {
        return points;
    }

    public List<LineCandle> candles() {
        return candles;
    }

    public int color() {
        return color;
    }

    /** Relative to (x, z) instead of the entity. */
    public List<Spell.Point> pointsAround(double x, double z) {
        List<Spell.Point> around = new ArrayList<>(points.size());
        for (Spell.Point point : points) {
            around.add(shift(point, x, z));
        }
        return around;
    }

    /** Relative to (x, z). */
    public List<Spell.Point> candlesAround(double x, double z) {
        List<Spell.Point> around = new ArrayList<>(candles.size());
        for (LineCandle candle : candles) {
            around.add(shift(candle.at(), x, z));
        }
        return around;
    }

    /** Whether the line is within {@code reach} of (x, z). */
    public boolean passesNear(double x, double z, double reach) {
        Nearest nearest = nearestTo(x, z);
        return nearest != null && nearest.distance() <= reach;
    }

    /** Null if the line has no points. */
    @Nullable
    public Nearest nearestTo(double x, double z) {
        double px = x - getX();
        double pz = z - getZ();
        Nearest best = null;
        for (int i = 0; i < points.size(); i++) {
            Spell.Point a = points.get(i);
            Spell.Point b = points.get(Math.min(i + 1, points.size() - 1));
            double dx = b.x() - a.x();
            double dz = b.y() - a.y();
            double lengthSquared = dx * dx + dz * dz;
            double t = lengthSquared == 0 ? 0
                    : Math.max(0, Math.min(1, ((px - a.x()) * dx + (pz - a.y()) * dz) / lengthSquared));
            double nx = a.x() + t * dx;
            double nz = a.y() + t * dz;
            double distance = Math.hypot(px - nx, pz - nz);
            if (best == null || distance < best.distance()) {
                best = new Nearest(new Spell.Point((float) nx, (float) nz), distance);
            }
        }
        return best;
    }

    /** Puts a candle on the line, as close to (x, z) as possible. Returns false if it's full. */
    public boolean attachCandle(double x, double z, Identifier block) {
        return attachCandle(x, z, block, false);
    }

    /** Like {@link #attachCandle(double, double, Identifier)}, but can also be lit. */
    public boolean attachCandle(double x, double z, Identifier block, boolean lit) {
        Nearest nearest = nearestTo(x, z);
        if (nearest == null || candles.size() >= MAX_CANDLES) {
            return false;
        }
        List<LineCandle> changed = new ArrayList<>(candles);
        changed.add(new LineCandle(nearest.at(), block, lit));
        store(points, changed);
        return true;
    }

    /** Returns false if there is no unlit candle within {@code reach}. */
    public boolean lightCandleNear(double x, double z, double reach) {
        int index = candleNear(x, z, reach, true);
        if (index < 0) {
            return false;
        }
        List<LineCandle> changed = new ArrayList<>(candles);
        LineCandle candle = changed.get(index);
        changed.set(index, new LineCandle(candle.at(), candle.block(), true));
        store(points, changed);
        return true;
    }

    /** Drops the closest candle as an item. Returns false if there is none within {@code reach}. */
    public boolean takeCandleNear(double x, double z, double reach) {
        int index = candleNear(x, z, reach, false);
        if (index < 0) {
            return false;
        }
        List<LineCandle> changed = new ArrayList<>(candles);
        drop(changed.remove(index));
        store(points, changed);
        return true;
    }

    /** -1 if there is none. */
    private int candleNear(double x, double z, double reach, boolean unlitOnly) {
        int index = -1;
        double closest = reach;
        for (int i = 0; i < candles.size(); i++) {
            LineCandle candle = candles.get(i);
            double distance = Math.hypot(getX() + candle.at().x() - x, getZ() + candle.at().y() - z);
            if ((!unlitOnly || !candle.lit()) && distance <= closest) {
                index = i;
                closest = distance;
            }
        }
        return index;
    }

    public boolean allCandlesLit() {
        return candles.stream().allMatch(LineCandle::lit);
    }

    /** Delayed to keep them lit during the spell. */
    public void snuffCandlesIn(int ticks) {
        snuffAt = level().getGameTime() + ticks;
    }

    public void snuffCandles() {
        List<LineCandle> changed = new ArrayList<>();
        for (LineCandle candle : candles) {
            changed.add(new LineCandle(candle.at(), candle.block(), false));
        }
        store(points, changed);
    }

    /** Removes the candles and returns them, for another line. */
    public List<WorldCandle> removeCandles() {
        List<WorldCandle> removed = new ArrayList<>();
        for (LineCandle candle : candles) {
            removed.add(new WorldCandle(getX() + candle.at().x(), getZ() + candle.at().y(), candle.block(),
                    candle.lit()));
        }
        store(points, List.of());
        return removed;
    }

    /**
     * Erases the part of the line within {@code reach} of (x, z). What is left on each side becomes
     * its own line with the candles closest to it, the others drop. Returns false if nothing was
     * erased.
     */
    public boolean eraseNear(double x, double z, double reach) {
        if (!passesNear(x, z, reach)) {
            return false;
        }
        double px = x - getX();
        double pz = z - getZ();
        List<List<Spell.Point>> pieces = new ArrayList<>();
        List<Spell.Point> piece = new ArrayList<>();
        for (Spell.Point point : points) {
            boolean rubbed = Math.hypot(point.x() - px, point.y() - pz) <= reach;
            // The line between two points can be in reach even if neither point is
            boolean crossed = !piece.isEmpty() && distanceToSegment(piece.get(piece.size() - 1), point,
                    px, pz) <= reach;
            if (rubbed || crossed) {
                if (piece.size() >= 2) {
                    pieces.add(piece);
                }
                piece = new ArrayList<>();
            }
            if (!rubbed) {
                piece.add(point);
            }
        }
        if (piece.size() >= 2) {
            pieces.add(piece);
        }
        List<List<LineCandle>> kept = new ArrayList<>();
        pieces.forEach(p -> kept.add(new ArrayList<>()));
        for (LineCandle candle : candles) {
            int closest = -1;
            double best = Double.MAX_VALUE;
            for (int i = 0; i < pieces.size(); i++) {
                double distance = distanceTo(pieces.get(i), candle.at().x(), candle.at().y());
                if (distance < best) {
                    best = distance;
                    closest = i;
                }
            }
            if (closest < 0 || Math.hypot(candle.at().x() - px, candle.at().y() - pz) <= reach) {
                drop(candle);
            } else {
                kept.get(closest).add(candle);
            }
        }
        if (pieces.isEmpty()) {
            discard();
            return true;
        }
        // Keeps the first piece, the others become new lines
        store(pieces.get(0), kept.get(0));
        for (int i = 1; i < pieces.size(); i++) {
            ChalkStrokeEntity rest = create(level(), getX(), getY(), getZ(), pieces.get(i), color);
            rest.store(rest.points, kept.get(i));
            level().addFreshEntity(rest);
        }
        return true;
    }

    private static double distanceTo(List<Spell.Point> line, double px, double pz) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 1 < line.size(); i++) {
            best = Math.min(best, distanceToSegment(line.get(i), line.get(i + 1), px, pz));
        }
        return best;
    }

    private static double distanceToSegment(Spell.Point a, Spell.Point b, double px, double pz) {
        double dx = b.x() - a.x();
        double dz = b.y() - a.y();
        double lengthSquared = dx * dx + dz * dz;
        double t = lengthSquared == 0 ? 0
                : Math.max(0, Math.min(1, ((px - a.x()) * dx + (pz - a.y()) * dz) / lengthSquared));
        return Math.hypot(px - (a.x() + t * dx), pz - (a.y() + t * dz));
    }

    /** Removes the line and drops its candles. */
    public void rubOut() {
        candles.forEach(this::drop);
        discard();
    }

    /** Drops a removed candle as an item. */
    public void dropCandle(WorldCandle candle) {
        drop(new LineCandle(new Spell.Point((float) (candle.x() - getX()), (float) (candle.z() - getZ())),
                candle.block(), candle.lit()));
    }

    private void drop(LineCandle candle) {
        if (!level().isClientSide()) {
            ItemStack item = new ItemStack(candle.candleBlock().asItem());
            level().addFreshEntity(new ItemEntity(level(), getX() + candle.at().x(), getY() + 0.1,
                    getZ() + candle.at().y(), item));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STROKE, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STROKE.equals(key)) {
            CompoundTag tag = entityData.get(STROKE);
            points = readPoints(tag);
            candles = readCandles(tag);
            color = tag.getIntOr(COLOR, WHITE);
            // Covers the whole line, for culling
            setBoundingBox(makeBoundingBox());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            for (LineCandle candle : candles) {
                if (candle.lit() && random.nextFloat() < 0.4F) {
                    level().addParticle(ParticleTypes.SMALL_FLAME, getX() + candle.at().x(), getY() + FLAME_HEIGHT,
                            getZ() + candle.at().y(), 0, 0, 0);
                }
            }
        } else {
            if (snuffAt > 0 && level().getGameTime() >= snuffAt) {
                snuffAt = 0;
                if (!candles.isEmpty()) {
                    snuffCandles();
                    level().playSound(null, blockPosition(), SoundEvents.CANDLE_EXTINGUISH,
                            SoundSource.BLOCKS, 1.0F, 0.8F);
                }
            }
            // Otherwise lines can stay without a floor
            if (CreRacesConfig.UNSTABLE_CHALK.get() && tickCount % FLOOR_CHECK_INTERVAL == 0 && lostFloor()) {
                rubOut();
            }
        }
    }

    /** Whether any point is missing the block below it. Unloaded chunks don't count. */
    private boolean lostFloor() {
        Set<BlockPos> checked = new HashSet<>();
        for (Spell.Point point : points) {
            BlockPos floor = BlockPos.containing(getX() + point.x(), getY() - 0.5, getZ() + point.y());
            if (checked.add(floor) && level().isLoaded(floor)
                    && !level().getBlockState(floor).isFaceSturdy(level(), floor, Direction.UP)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        CompoundTag stroke = new CompoundTag();
        input.read(POINTS, ExtraCodecs.NBT).ifPresent(points -> stroke.put(POINTS, points));
        input.read(CANDLES, ExtraCodecs.NBT).ifPresent(candles -> stroke.put(CANDLES, candles));
        stroke.putInt(COLOR, input.getIntOr(COLOR, WHITE));
        entityData.set(STROKE, stroke);
        snuffAt = input.getLongOr(SNUFF_AT, 0L);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        CompoundTag stroke = entityData.get(STROKE);
        output.store(POINTS, ExtraCodecs.NBT, stroke.getListOrEmpty(POINTS).copy());
        output.store(CANDLES, ExtraCodecs.NBT, stroke.getListOrEmpty(CANDLES).copy());
        output.putInt(COLOR, color);
        if (snuffAt > 0) {
            output.putLong(SNUFF_AT, snuffAt);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        double minX = 0, minZ = 0, maxX = 0, maxZ = 0;
        // Entity's constructor calls this before points is set
        for (Spell.Point point : points == null ? List.<Spell.Point>of() : points) {
            minX = Math.min(minX, point.x());
            minZ = Math.min(minZ, point.y());
            maxX = Math.max(maxX, point.x());
            maxZ = Math.max(maxZ, point.y());
        }
        return new AABB(position.x + minX - 0.1, position.y, position.z + minZ - 0.1, position.x + maxX + 0.1,
                position.y + 0.1, position.z + maxZ + 0.1);
    }

    private Spell.Point shift(Spell.Point offset, double x, double z) {
        return new Spell.Point((float) (getX() - x + offset.x()), (float) (getZ() - z + offset.y()));
    }

    /** Saves the points and candles to the synced data. */
    private void store(List<Spell.Point> newPoints, List<LineCandle> newCandles) {
        ListTag pointList = new ListTag();
        for (Spell.Point point : newPoints) {
            pointList.add(FloatTag.valueOf(point.x()));
            pointList.add(FloatTag.valueOf(point.y()));
        }
        ListTag candleList = new ListTag();
        for (LineCandle candle : newCandles) {
            CompoundTag entry = new CompoundTag();
            entry.putFloat("X", candle.at().x());
            entry.putFloat("Z", candle.at().y());
            entry.putString("Block", candle.block().toString());
            entry.putBoolean("Lit", candle.lit());
            candleList.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.put(POINTS, pointList);
        tag.put(CANDLES, candleList);
        tag.putInt(COLOR, color);
        entityData.set(STROKE, tag);
    }

    private static List<Spell.Point> readPoints(CompoundTag tag) {
        ListTag list = tag.getListOrEmpty(POINTS);
        List<Spell.Point> read = new ArrayList<>(list.size() / 2);
        for (int i = 0; i + 1 < list.size(); i += 2) {
            read.add(new Spell.Point(list.getFloatOr(i, 0.0F), list.getFloatOr(i + 1, 0.0F)));
        }
        return List.copyOf(read);
    }

    private static List<LineCandle> readCandles(CompoundTag tag) {
        ListTag list = tag.getListOrEmpty(CANDLES);
        List<LineCandle> read = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompoundOrEmpty(i);
            Identifier block = Identifier.tryParse(entry.getStringOr("Block", ""));
            read.add(new LineCandle(new Spell.Point(entry.getFloatOr("X", 0.0F), entry.getFloatOr("Z", 0.0F)),
                    block != null ? block : BuiltInRegistries.BLOCK.getKey(Blocks.CANDLE),
                    entry.getBooleanOr("Lit", false)));
        }
        return List.copyOf(read);
    }

    /** Null if the item isn't a candle. */
    @Nullable
    public static Identifier candleBlockOf(ItemStack stack) {
        Block block = Block.byItem(stack.getItem());
        return block instanceof CandleBlock ? BuiltInRegistries.BLOCK.getKey(block) : null;
    }
}
