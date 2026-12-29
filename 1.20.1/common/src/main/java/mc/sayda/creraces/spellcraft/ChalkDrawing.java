package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonParseException;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.item.ChalkItem;
import mc.sayda.creraces.item.EraserItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * Chalk drawings on the server: which lines and candles belong together, and using chalk, erasers,
 * candles and fire on them. A drawing that matches one of the player's ritual spells is replaced
 * with the clean shape.
 */
@SuppressWarnings("null")
public final class ChalkDrawing {
    /** Reach from the clicked spot to a line. */
    public static final double TOUCH_REACH = 0.5;
    // Lines closer than this are one drawing
    private static final double JOIN_REACH = 1.5;
    private static final int MAX_LINES = 32;
    // More than a player's reach, for lag
    private static final double ACTION_REACH = 8;

    public enum Action {
        ERASE, CANDLE, LIGHT
    }

    private ChalkDrawing() {
    }

    /** All lines connected to {@code start}, also through others. */
    public static List<ChalkStrokeEntity> around(ChalkStrokeEntity start) {
        // Searches by where lines start, so look further
        double search = ChalkItem.MAX_SPAN * 2;
        List<ChalkStrokeEntity> nearby = start.level().getEntitiesOfClass(ChalkStrokeEntity.class,
                start.getBoundingBox().inflate(search, 0.5, search),
                line -> Math.abs(line.getY() - start.getY()) < 0.01);
        List<ChalkStrokeEntity> joined = new ArrayList<>(List.of(start));
        Deque<ChalkStrokeEntity> open = new ArrayDeque<>(joined);
        while (!open.isEmpty() && joined.size() < MAX_LINES) {
            ChalkStrokeEntity line = open.poll();
            for (ChalkStrokeEntity other : nearby) {
                if (!joined.contains(other) && touches(line, other)) {
                    joined.add(other);
                    open.add(other);
                }
            }
        }
        return joined;
    }

    /** Relative to (x, z), to keep the numbers small. */
    public static List<List<Spell.Point>> strokes(List<ChalkStrokeEntity> lines, double x, double z) {
        List<List<Spell.Point>> strokes = new ArrayList<>();
        lines.forEach(line -> strokes.add(line.pointsAround(x, z)));
        return strokes;
    }

    /** Relative to (x, z). */
    public static List<Spell.Point> candles(List<ChalkStrokeEntity> lines, double x, double z) {
        List<Spell.Point> candles = new ArrayList<>();
        lines.forEach(line -> candles.addAll(line.candlesAround(x, z)));
        return candles;
    }

    /** Not for spectators and possessed players. */
    public static boolean mayTouch(ServerPlayer player) {
        return !player.isSpectator() && !Possession.isPossessed(player);
    }

    /** Checks and does an action at (x, floor, z): erasing, placing a candle or lighting one. */
    public static void act(ServerPlayer player, Action action, double x, double floor, double z) {
        Level level = player.level();
        BlockPos below = BlockPos.containing(x, floor - 0.5, z);
        boolean reachable = player.distanceToSqr(x, floor, z) <= ACTION_REACH * ACTION_REACH;
        if (!mayTouch(player) || floor != Math.floor(floor) || !reachable || !level.isLoaded(below)
                || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        switch (action) {
            case ERASE -> {
                // Candles first, with any item. Chalk erases whole lines, an eraser only the part nearby
                for (ChalkStrokeEntity line : linesAt(level, x, floor, z)) {
                    if (line.takeCandleNear(x, z, TOUCH_REACH)) {
                        level.playSound(null, below.above(), SoundEvents.CANDLE_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
                        return;
                    }
                }
                if (held.getItem() instanceof ChalkItem) {
                    List<ChalkStrokeEntity> touched = linesAt(level, x, floor, z);
                    touched.forEach(ChalkStrokeEntity::rubOut);
                    if (!touched.isEmpty()) {
                        level.playSound(null, below.above(), SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 0.6f, 1.4f);
                    }
                } else if (held.getItem() instanceof EraserItem) {
                    boolean erased = false;
                    for (ChalkStrokeEntity line : linesAt(level, x, floor, z)) {
                        erased |= line.eraseNear(x, z, EraserItem.REACH);
                    }
                    if (erased) {
                        if (!player.getAbilities().instabuild) {
                            held.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                        }
                        level.playSound(null, below.above(), SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.6f, 1.2f);
                    }
                }
            }
            case CANDLE -> {
                ResourceLocation candle = ChalkStrokeEntity.candleBlockOf(held);
                ChalkStrokeEntity line = closestLine(level, x, floor, z);
                if (candle != null && line != null && line.attachCandle(x, z, candle)) {
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    level.playSound(null, below.above(), SoundEvents.CANDLE_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
            case LIGHT -> {
                boolean flint = held.is(Items.FLINT_AND_STEEL);
                if (!flint && !held.is(Items.FIRE_CHARGE)) {
                    return;
                }
                for (ChalkStrokeEntity line : linesAt(level, x, floor, z)) {
                    if (line.lightCandleNear(x, z, TOUCH_REACH)) {
                        if (!player.getAbilities().instabuild) {
                            if (flint) {
                                held.hurtAndBreak(1, player, broken ->
                                        broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                            } else {
                                held.shrink(1);
                            }
                        }
                        level.playSound(null, below.above(), flint ? SoundEvents.FLINTANDSTEEL_USE
                                : SoundEvents.FIRECHARGE_USE,
                                SoundSource.BLOCKS, 1.0f, 1.0f);
                        player.swing(InteractionHand.MAIN_HAND, true);
                        SpellTriggers.onCandleLit(player, line);
                        return;
                    }
                }
            }
        }
    }

    /**
     * Called after a player draws a line. If the drawing matches one of their ritual spells, it's
     * replaced with the clean shape and its candles move to the right spots. Ones that don't fit
     * are dropped. With {@code guide} only that spell is checked. Returns the spell's id, or null.
     */
    @Nullable
    public static UUID tidy(ServerPlayer player, ChalkStrokeEntity line, @Nullable UUID guide) {
        List<ChalkStrokeEntity> lines = around(line);
        double x = line.getX();
        double z = line.getZ();
        List<List<Spell.Point>> drawn = strokes(lines, x, z);
        List<Spell.Point> drawnCandles = candles(lines, x, z);
        SpellcraftingData data = SpellcraftingData.current();
        for (SpellBook.Entry entry : Spellcasting.book(player).spells()) {
            if (guide != null && !guide.equals(entry.id())) {
                continue;
            }
            Spell.Ritual ritual = ritualOf(entry, data);
            PointCloudMatcher.Fit fit = ritual == null ? null
                    : PointCloudMatcher.fit(drawn, drawnCandles, ritual.strokes(), ritual.candles());
            if (fit == null || fit.similarity() < PointCloudMatcher.MATCH_THRESHOLD) {
                continue;
            }
            List<ChalkStrokeEntity.WorldCandle> candles = new ArrayList<>();
            for (ChalkStrokeEntity rough : lines) {
                candles.addAll(rough.removeCandles());
                rough.discard();
            }
            List<ChalkStrokeEntity> clean = new ArrayList<>();
            for (List<Spell.Point> stroke : ritual.strokes()) {
                clean.add(cleanLine(line.level(), stroke, fit, x, line.getY(), z, line.color()));
            }
            List<Spell.Point> spots = new ArrayList<>();
            ritual.candles().forEach(spot -> spots.add(fit.place(spot)));
            for (ChalkStrokeEntity.WorldCandle candle : ontoSpots(candles, spots, x, z)) {
                clean.stream().min(Comparator.comparingDouble(c -> distance(c, candle.x(), candle.z())))
                        .filter(nearest -> !nearest.attachCandle(candle.x(), candle.z(), candle.block(), candle.lit()))
                        .ifPresent(full -> full.dropCandle(candle));
            }
            line.level().playSound(null, line.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS, 1.0f, 1.2f);
            return entry.id();
        }
        return null;
    }

    /**
     * Moves candles to the spell's spots (relative to (x, z)), closest pairs first. Leftover
     * candles stay where they are.
     */
    private static List<ChalkStrokeEntity.WorldCandle> ontoSpots(List<ChalkStrokeEntity.WorldCandle> candles,
            List<Spell.Point> spots, double x, double z) {
        List<ChalkStrokeEntity.WorldCandle> moved = new ArrayList<>(candles);
        boolean[] placed = new boolean[candles.size()];
        boolean[] taken = new boolean[spots.size()];
        for (int pair = 0; pair < Math.min(candles.size(), spots.size()); pair++) {
            int bestCandle = -1;
            int bestSpot = -1;
            double closest = Double.MAX_VALUE;
            for (int c = 0; c < candles.size(); c++) {
                for (int s = 0; s < spots.size(); s++) {
                    double distance = Math.hypot(x + spots.get(s).x() - candles.get(c).x(),
                            z + spots.get(s).y() - candles.get(c).z());
                    if (!placed[c] && !taken[s] && distance < closest) {
                        bestCandle = c;
                        bestSpot = s;
                        closest = distance;
                    }
                }
            }
            placed[bestCandle] = true;
            taken[bestSpot] = true;
            Spell.Point spot = spots.get(bestSpot);
            ChalkStrokeEntity.WorldCandle candle = candles.get(bestCandle);
            moved.set(bestCandle,
                    new ChalkStrokeEntity.WorldCandle(x + spot.x(), z + spot.y(), candle.block(), candle.lit()));
        }
        return moved;
    }

    @Nullable
    static Spell.Ritual ritualOf(SpellBook.Entry entry, SpellcraftingData data) {
        try {
            return entry.spell(data).trigger() instanceof Spell.Ritual ritual ? ritual : null;
        } catch (JsonParseException | IllegalStateException e) {
            return null;
        }
    }

    /** Creates the line for a stroke of the spell, moved to the drawing by the fit. */
    private static ChalkStrokeEntity cleanLine(Level level, List<Spell.Point> stroke,
            PointCloudMatcher.Fit fit, double x,
            double floor, double z, int color) {
        Spell.Point start = fit.place(stroke.get(0));
        List<Spell.Point> offsets = new ArrayList<>(stroke.size());
        for (Spell.Point point : stroke) {
            Spell.Point placed = fit.place(point);
            offsets.add(new Spell.Point(placed.x() - start.x(), placed.y() - start.y()));
        }
        ChalkStrokeEntity clean = ChalkStrokeEntity.create(level, x + start.x(), floor, z + start.y(), offsets, color);
        level.addFreshEntity(clean);
        return clean;
    }

    private static double distance(ChalkStrokeEntity line, double x, double z) {
        ChalkStrokeEntity.Nearest nearest = line.nearestTo(x, z);
        return nearest == null ? Double.MAX_VALUE : nearest.distance();
    }

    /** Lines within reach of (x, floor, z). */
    private static List<ChalkStrokeEntity> linesAt(Level level, double x, double floor, double z) {
        // Lines can start up to MAX_SPAN away
        AABB search = new AABB(x, floor, z, x, floor, z).inflate(ChalkItem.MAX_SPAN, 0.2, ChalkItem.MAX_SPAN);
        return level.getEntitiesOfClass(ChalkStrokeEntity.class, search,
                line -> Math.abs(line.getY() - floor) < 0.01 && line.passesNear(x, z, TOUCH_REACH));
    }

    @Nullable
    private static ChalkStrokeEntity closestLine(Level level, double x, double floor, double z) {
        return linesAt(level, x, floor, z).stream().min(Comparator.comparingDouble(line -> distance(line, x, z)))
                .orElse(null);
    }

    private static boolean touches(ChalkStrokeEntity line, ChalkStrokeEntity other) {
        // Relative to the line, to keep the numbers small
        for (Spell.Point point : other.pointsAround(line.getX(), line.getZ())) {
            if (line.passesNear(line.getX() + point.x(), line.getZ() + point.y(), JOIN_REACH)) {
                return true;
            }
        }
        return false;
    }
}
