package mc.sayda.creraces.spellcraft;

import java.util.ArrayList;
import java.util.List;

/**
 * Compares strokes by shape, similar to the $1 recognizer: resamples both to evenly spaced points,
 * scales them to the same size and compares each pair. Size, position and speed don't matter, but
 * direction does.
 */
public final class GestureRecognizer {
    /** Minimum similarity to cast a spell. */
    public static final double MATCH_THRESHOLD = 0.8;

    private static final int SAMPLES = 48;
    // About the highest average distance two strokes can have
    private static final double WORST_DISTANCE = 0.5;

    private GestureRecognizer() {
    }

    /** 1 if they are the same, lower the more they differ. */
    public static double similarity(List<Spell.Point> first, List<Spell.Point> second) {
        if (first.size() < 2 || second.size() < 2) {
            return 0;
        }
        List<Spell.Point> a = normalise(first);
        List<Spell.Point> b = normalise(second);
        double total = 0;
        for (int i = 0; i < SAMPLES; i++) {
            total += Math.hypot(a.get(i).x() - b.get(i).x(), a.get(i).y() - b.get(i).y());
        }
        return Math.max(0, 1 - total / SAMPLES / WORST_DISTANCE);
    }

    public static boolean matches(List<Spell.Point> drawn, List<Spell.Point> gesture) {
        return similarity(drawn, gesture) >= MATCH_THRESHOLD;
    }

    /** Evenly spaced points, centred and scaled to a longest side of 1. */
    static List<Spell.Point> normalise(List<Spell.Point> stroke) {
        List<Spell.Point> points = resample(stroke);
        double cx = 0;
        double cy = 0;
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (Spell.Point point : points) {
            cx += point.x();
            cy += point.y();
            minX = Math.min(minX, point.x());
            minY = Math.min(minY, point.y());
            maxX = Math.max(maxX, point.x());
            maxY = Math.max(maxY, point.y());
        }
        cx /= points.size();
        cy /= points.size();
        // The same for both axes, to tell tall and wide strokes apart
        double scale = Math.max(Math.max(maxX - minX, maxY - minY), 1e-6);
        List<Spell.Point> normalised = new ArrayList<>(points.size());
        for (Spell.Point point : points) {
            normalised.add(new Spell.Point((float) ((point.x() - cx) / scale), (float) ((point.y() - cy) / scale)));
        }
        return normalised;
    }

    private static List<Spell.Point> resample(List<Spell.Point> stroke) {
        double length = 0;
        for (int i = 1; i < stroke.size(); i++) {
            length += distance(stroke.get(i - 1), stroke.get(i));
        }
        double interval = length / (SAMPLES - 1);
        List<Spell.Point> resampled = new ArrayList<>(SAMPLES);
        resampled.add(stroke.get(0));
        if (interval <= 0) {
            while (resampled.size() < SAMPLES) {
                resampled.add(stroke.get(0));
            }
            return resampled;
        }

        double carried = 0;
        Spell.Point previous = stroke.get(0);
        for (int i = 1; i < stroke.size() && resampled.size() < SAMPLES; i++) {
            Spell.Point current = stroke.get(i);
            double segment = distance(previous, current);
            while (carried + segment >= interval && resampled.size() < SAMPLES) {
                double t = (interval - carried) / segment;
                Spell.Point step = new Spell.Point((float) (previous.x() + t * (current.x() - previous.x())),
                        (float) (previous.y() + t * (current.y() - previous.y())));
                resampled.add(step);
                segment -= interval - carried;
                previous = step;
                carried = 0;
            }
            carried += segment;
            previous = current;
        }
        // Rounding can skip the last one
        while (resampled.size() < SAMPLES) {
            resampled.add(stroke.get(stroke.size() - 1));
        }
        return resampled;
    }

    private static double distance(Spell.Point a, Spell.Point b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }
}
