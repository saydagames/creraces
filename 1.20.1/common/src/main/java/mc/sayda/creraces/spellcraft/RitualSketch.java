package mc.sayda.creraces.spellcraft;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns the composer's shapes into strokes: polygons and circles, lines between their corners, and
 * freehand strokes.
 */
public final class RitualSketch {
    public static final int MIN_CORNERS = 3;
    public static final int MAX_CORNERS = 12;
    /** Links to the shape's centre, not a corner. */
    public static final int CENTRE = -1;
    private static final int CURVE_SEGMENTS = 32;

    private RitualSketch() {
    }

    /**
     * {@code corners} points on a circle, the first one at {@code angle} radians. Curved shapes are
     * drawn as the circle itself. Stars use links.
     */
    public record Shape(Spell.Point centre, float radius, float angle, int corners, boolean curved) {
        public Spell.Point corner(int index) {
            if (index == CENTRE) {
                return centre;
            }
            double turn = angle + 2 * Math.PI * index / corners;
            return new Spell.Point((float) (centre.x() + radius * Math.cos(turn)),
                    (float) (centre.y() + radius * Math.sin(turn)));
        }

        public Shape withCorners(int count) {
            return new Shape(centre, radius, angle, Math.max(MIN_CORNERS, Math.min(MAX_CORNERS, count)), curved);
        }

        public Shape withCurved(boolean round) {
            return new Shape(centre, radius, angle, corners, round);
        }
    }

    /** A line between two points, each a shape and one of its corners (or CENTRE). */
    public record Link(int fromShape, int fromCorner, int toShape, int toCorner) {
    }

    /** All strokes of a drawing. */
    public static List<List<Spell.Point>> strokes(List<Shape> shapes, List<Link> links,
            List<List<Spell.Point>> freehand) {
        List<List<Spell.Point>> strokes = new ArrayList<>();
        for (Shape shape : shapes) {
            strokes.addAll(strokesOf(shape));
        }
        for (Link link : links) {
            if (valid(shapes, link.fromShape(), link.fromCorner()) && valid(shapes, link.toShape(), link.toCorner())) {
                strokes.add(List.of(shapes.get(link.fromShape()).corner(link.fromCorner()),
                        shapes.get(link.toShape()).corner(link.toCorner())));
            }
        }
        for (List<Spell.Point> stroke : freehand) {
            if (stroke.size() >= 2) {
                strokes.add(List.copyOf(stroke));
            }
        }
        return strokes;
    }

    /** The outline as one closed stroke. */
    public static List<List<Spell.Point>> strokesOf(Shape shape) {
        List<Spell.Point> outline = new ArrayList<>();
        if (shape.curved()) {
            for (int i = 0; i <= CURVE_SEGMENTS; i++) {
                double turn = shape.angle() + 2 * Math.PI * i / CURVE_SEGMENTS;
                outline.add(new Spell.Point((float) (shape.centre().x() + shape.radius() * Math.cos(turn)),
                        (float) (shape.centre().y() + shape.radius() * Math.sin(turn))));
            }
        } else {
            for (int i = 0; i <= shape.corners(); i++) {
                outline.add(shape.corner(i % shape.corners()));
            }
        }
        return List.of(outline);
    }

    private static boolean valid(List<Shape> shapes, int shape, int corner) {
        return shape >= 0 && shape < shapes.size() && corner >= CENTRE && corner < shapes.get(shape).corners();
    }
}
