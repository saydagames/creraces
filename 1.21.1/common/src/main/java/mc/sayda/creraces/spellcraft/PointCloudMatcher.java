package mc.sayda.creraces.spellcraft;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Compares ritual drawings. The number, order and direction of strokes don't matter, and neither do
 * size, rotation and mirroring. Both drawings are resampled to a cloud of points, scaled like
 * gestures, and compared by the distance to the nearest point of the other. Tries every 5 degrees,
 * also mirrored. Candles then have to be in the right spots too.
 */
public final class PointCloudMatcher {
    /** Same as for gestures. */
    public static final double MATCH_THRESHOLD = GestureRecognizer.MATCH_THRESHOLD;

    private static final int SAMPLES = 64;
    private static final int TURNS = 72;
    // Average distance for a similarity of 0. The same shape is below 0.03 and others start around
    // 0.04, this puts the threshold at 0.035
    private static final double WORST_DISTANCE = 0.175;
    // How far off a candle can be, relative to the drawing's size
    private static final double CANDLE_SLACK = 0.12;
    // With less difference than this the candles decide
    private static final double CHALK_TIE = 0.03;

    private PointCloudMatcher() {
    }

    /** Resampled points, relative to their average (x, y) and the drawing's size. */
    private record Cloud(List<Spell.Point> points, double x, double y, double size) {
    }

    /** A rotation, optionally mirrored, and the size it results in. */
    private record Placement(double cos, double sin, int mirror, double size) {
        Spell.Point apply(Spell.Point point) {
            double x = point.x() * mirror;
            return new Spell.Point((float) ((cos * x - sin * point.y()) / size),
                    (float) ((sin * x + cos * point.y()) / size));
        }
    }

    /**
     * Whether the chalk is similar enough and every candle is near one of the ritual's.
     * {@code minSlack} is the minimum tolerance for candles in the drawing's units, e.g. half a
     * block on the ground.
     */
    public static boolean matches(List<List<Spell.Point>> strokes, List<Spell.Point> candles, Spell.Ritual ritual,
            double minSlack) {
        if (strokes.isEmpty() || ritual.strokes().isEmpty() || candles.size() != ritual.candles().size()) {
            return false;
        }
        Cloud drawn = cloud(strokes);
        Cloud spell = cloud(ritual.strokes());
        double slack = Math.max(minSlack, CANDLE_SLACK * drawn.size());
        for (Placement placement : placements(spell)) {
            List<Spell.Point> laid = place(spell.points(), placement);
            if (cloudSimilarity(drawn.points(), laid) >= MATCH_THRESHOLD
                    && candlesFit(candles, ritual.candles(), spell, drawn, placement, slack)) {
                return true;
            }
        }
        return false;
    }

    /** 0 to 1 for the best placement, ignoring candles. */
    public static double similarity(List<List<Spell.Point>> first, List<List<Spell.Point>> second) {
        Fit fit = fit(first, second);
        return fit == null ? 0 : fit.similarity();
    }

    /** The best placement by chalk only, null if either has no strokes. */
    @Nullable
    public static Fit fit(List<List<Spell.Point>> drawnStrokes, List<List<Spell.Point>> spellStrokes) {
        return fit(drawnStrokes, List.of(), spellStrokes, List.of());
    }

    /**
     * The best placement of a spell's drawing on another one. If several are about as good, like
     * for a circle, the candles decide. Null if either has no strokes.
     */
    @Nullable
    public static Fit fit(List<List<Spell.Point>> drawnStrokes, List<Spell.Point> drawnCandles,
            List<List<Spell.Point>> spellStrokes, List<Spell.Point> spellCandles) {
        if (drawnStrokes.isEmpty() || spellStrokes.isEmpty()) {
            return null;
        }
        Cloud drawn = cloud(drawnStrokes);
        Cloud spell = cloud(spellStrokes);
        List<Placement> placements = placements(spell);
        double[] similarity = new double[placements.size()];
        double bestSimilarity = 0;
        for (int i = 0; i < placements.size(); i++) {
            similarity[i] = cloudSimilarity(drawn.points(), place(spell.points(), placements.get(i)));
            bestSimilarity = Math.max(bestSimilarity, similarity[i]);
        }
        boolean candles = !drawnCandles.isEmpty() && !spellCandles.isEmpty();
        double tie = candles ? CHALK_TIE : 0;
        int best = -1;
        double leastStray = Double.MAX_VALUE;
        for (int i = 0; i < placements.size(); i++) {
            if (similarity[i] < bestSimilarity - tie) {
                continue;
            }
            double stray = candles ? candleStray(drawnCandles, spellCandles, spell, drawn, placements.get(i)) : 0;
            if (best < 0 || stray < leastStray) {
                best = i;
                leastStray = stray;
            }
        }
        return new Fit(similarity[best], spell, drawn, placements.get(best));
    }

    /** The similarity, and where the spell's points end up. */
    public static final class Fit {
        private final double similarity;
        private final Cloud spell;
        private final Cloud drawn;
        private final Placement placement;

        private Fit(double similarity, Cloud spell, Cloud drawn, Placement placement) {
            this.similarity = similarity;
            this.spell = spell;
            this.drawn = drawn;
            this.placement = placement;
        }

        public double similarity() {
            return similarity;
        }

        /** Converts a point of the spell to the drawing. */
        public Spell.Point place(Spell.Point spellPoint) {
            return carry(spellPoint, spell, drawn, placement);
        }
    }

    /** Where a ritual is cast from. */
    public static Spell.Point centre(List<List<Spell.Point>> strokes) {
        Cloud cloud = cloud(strokes);
        return new Spell.Point((float) cloud.x(), (float) cloud.y());
    }

    private static double cloudSimilarity(List<Spell.Point> a, List<Spell.Point> b) {
        double distance = (nearest(a, b) + nearest(b, a)) / 2;
        return Math.max(0, 1 - distance / WORST_DISTANCE);
    }

    /** Average distance to the closest point in {@code to}. */
    private static double nearest(List<Spell.Point> from, List<Spell.Point> to) {
        double total = 0;
        for (Spell.Point p : from) {
            double closest = Double.MAX_VALUE;
            for (Spell.Point q : to) {
                double dx = p.x() - q.x();
                double dy = p.y() - q.y();
                closest = Math.min(closest, dx * dx + dy * dy);
            }
            total += Math.sqrt(closest);
        }
        return total / from.size();
    }

    /** Whether each of the ritual's candles has its own drawn one within {@code slack}. */
    private static boolean candlesFit(List<Spell.Point> drawnCandles, List<Spell.Point> spellCandles, Cloud spell,
            Cloud drawn, Placement placement, double slack) {
        List<Spell.Point> unclaimed = new ArrayList<>(drawnCandles);
        for (Spell.Point candle : spellCandles) {
            Spell.Point wanted = carry(candle, spell, drawn, placement);
            Spell.Point closest = null;
            double closestDistance = slack;
            for (Spell.Point option : unclaimed) {
                double distance = Math.hypot(option.x() - wanted.x(), option.y() - wanted.y());
                if (distance <= closestDistance) {
                    closest = option;
                    closestDistance = distance;
                }
            }
            if (closest == null) {
                return false;
            }
            unclaimed.remove(closest);
        }
        return true;
    }

    /** Sum of the distances from drawn candles to the closest one of the spell. */
    private static double candleStray(List<Spell.Point> drawnCandles, List<Spell.Point> spellCandles, Cloud spell,
            Cloud drawn, Placement placement) {
        List<Spell.Point> spots = new ArrayList<>(spellCandles.size());
        spellCandles.forEach(candle -> spots.add(carry(candle, spell, drawn, placement)));
        double total = 0;
        for (Spell.Point candle : drawnCandles) {
            double closest = Double.MAX_VALUE;
            for (Spell.Point spot : spots) {
                closest = Math.min(closest, Math.hypot(candle.x() - spot.x(), candle.y() - spot.y()));
            }
            total += closest;
        }
        return total;
    }

    /** Converts a point of the spell to the drawing. */
    private static Spell.Point carry(Spell.Point point, Cloud spell, Cloud drawn, Placement placement) {
        Spell.Point centred = new Spell.Point((float) ((point.x() - spell.x()) / spell.size()),
                (float) ((point.y() - spell.y()) / spell.size()));
        Spell.Point laid = placement.apply(centred);
        return new Spell.Point((float) (laid.x() * drawn.size() + drawn.x()),
                (float) (laid.y() * drawn.size() + drawn.y()));
    }

    /** All rotations, also mirrored, with their sizes. */
    private static List<Placement> placements(Cloud spell) {
        List<Placement> placements = new ArrayList<>(TURNS * 2);
        for (int mirror : new int[] {1, -1}) {
            for (int turn = 0; turn < TURNS; turn++) {
                double angle = 2 * Math.PI * turn / TURNS;
                Placement unscaled = new Placement(Math.cos(angle), Math.sin(angle), mirror, 1);
                // The bounding box changes with rotation
                placements.add(new Placement(unscaled.cos(), unscaled.sin(), mirror,
                        size(place(spell.points(), unscaled))));
            }
        }
        return placements;
    }

    private static List<Spell.Point> place(List<Spell.Point> points, Placement placement) {
        List<Spell.Point> placed = new ArrayList<>(points.size());
        for (Spell.Point point : points) {
            placed.add(placement.apply(point));
        }
        return placed;
    }

    private static Cloud cloud(List<List<Spell.Point>> strokes) {
        List<Spell.Point> points = resample(strokes);
        double x = 0;
        double y = 0;
        for (Spell.Point point : points) {
            x += point.x();
            y += point.y();
        }
        x /= points.size();
        y /= points.size();
        List<Spell.Point> centred = new ArrayList<>(points.size());
        for (Spell.Point point : points) {
            centred.add(new Spell.Point((float) (point.x() - x), (float) (point.y() - y)));
        }
        double size = size(centred);
        List<Spell.Point> scaled = new ArrayList<>(centred.size());
        for (Spell.Point point : centred) {
            scaled.add(new Spell.Point((float) (point.x() / size), (float) (point.y() / size)));
        }
        return new Cloud(scaled, x, y, size);
    }

    /** The bounding box's longer side, never 0. */
    private static double size(List<Spell.Point> points) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (Spell.Point point : points) {
            minX = Math.min(minX, point.x());
            minY = Math.min(minY, point.y());
            maxX = Math.max(maxX, point.x());
            maxY = Math.max(maxY, point.y());
        }
        return Math.max(Math.max(maxX - minX, maxY - minY), 1e-6);
    }

    /** About SAMPLES points, evenly spaced over all strokes. */
    private static List<Spell.Point> resample(List<List<Spell.Point>> strokes) {
        double length = 0;
        for (List<Spell.Point> stroke : strokes) {
            for (int i = 1; i < stroke.size(); i++) {
                length += distance(stroke.get(i - 1), stroke.get(i));
            }
        }
        List<Spell.Point> points = new ArrayList<>(SAMPLES + strokes.size());
        // Each stroke also keeps its first point
        double interval = length / Math.max(1, SAMPLES - strokes.size());
        for (List<Spell.Point> stroke : strokes) {
            if (stroke.isEmpty()) {
                continue;
            }
            points.add(stroke.get(0));
            if (interval <= 0) {
                continue;
            }
            double carried = 0;
            Spell.Point previous = stroke.get(0);
            for (int i = 1; i < stroke.size(); i++) {
                Spell.Point current = stroke.get(i);
                double segment = distance(previous, current);
                while (carried + segment >= interval) {
                    double t = (interval - carried) / segment;
                    Spell.Point step = new Spell.Point((float) (previous.x() + t * (current.x() - previous.x())),
                            (float) (previous.y() + t * (current.y() - previous.y())));
                    points.add(step);
                    segment -= interval - carried;
                    previous = step;
                    carried = 0;
                }
                carried += segment;
                previous = current;
            }
        }
        return points;
    }

    private static double distance(Spell.Point a, Spell.Point b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }
}
