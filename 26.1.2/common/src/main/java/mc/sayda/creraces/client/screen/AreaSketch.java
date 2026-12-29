package mc.sayda.creraces.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Outlines of spell areas for the composer. Forward is to the right in both the top and the side
 * view. Sizes are in blocks, {@code scale} is pixels per block.
 */
final class AreaSketch {
    private static final int OUTLINE = 0xFFB98CFF;
    private static final int FILL = 0x40B98CFF;
    private static final int CONE_HALF_ANGLE = 30;
    // Close to the shipped areas, not exact
    private static final double LINE_WIDTH = 1;
    private static final double FLAT_HEIGHT = 2;
    private static final double WALL_HEIGHT = 3;
    private static final double THICKNESS = 1; // of rings, domes, discs, walls and pillars
    private static final double PROJECTILE_FLIGHT = 5;
    private static final double PROJECTILE_BURST = 1.5;
    // The size of a lingering field is its duration, so the radius is fixed
    private static final double LINGER_RADIUS = 3;

    /** An area's extent around its origin, in blocks. {@code low} and {@code high} are across the forward direction. */
    record Extent(double back, double ahead, double low, double high) {
    }

    private AreaSketch() {
    }

    static Extent extent(String preview, double size, boolean fromAbove) {
        double coneSide = Math.sin(Math.toRadians(CONE_HALF_ANGLE)) * size;
        double halfThickness = THICKNESS / 2;
        return switch (preview) {
            case "sphere", "cube", "shell" -> new Extent(-size, size, -size, size);
            case "circle", "square", "ring" -> fromAbove ? new Extent(-size, size, -size, size)
                    : new Extent(-size, size, 0, FLAT_HEIGHT);
            case "dome" -> fromAbove ? new Extent(-size, size, -size, size) : new Extent(-size, size, 0, size);
            case "pillar" -> fromAbove ? new Extent(-halfThickness, halfThickness, -halfThickness, halfThickness)
                    : new Extent(-halfThickness, halfThickness, 0, size);
            case "dot" -> new Extent(-0.5, 0.5, -0.5, 0.5);
            case "linger" -> extent("circle", LINGER_RADIUS, fromAbove);
            case "cone" -> new Extent(0, size, -coneSide, coneSide);
            case "line", "beam" -> new Extent(0, size, -LINE_WIDTH / 2, LINE_WIDTH / 2);
            case "disc" -> new Extent(-halfThickness, halfThickness, -size, size);
            case "wall" -> fromAbove ? new Extent(-halfThickness, halfThickness, -size, size)
                    : new Extent(-halfThickness, halfThickness, -WALL_HEIGHT / 2, WALL_HEIGHT / 2);
            case "projectile" ->
                    new Extent(0, PROJECTILE_FLIGHT + PROJECTILE_BURST, -PROJECTILE_BURST, PROJECTILE_BURST);
            default -> new Extent(-1, 1, -1, 1);
        };
    }

    /** Discs and walls are drawn as if the caster looks straight ahead. */
    static void draw(GuiGraphicsExtractor graphics, String preview, int x, int y, double size, double scale,
            boolean fromAbove) {
        double radius = size * scale;
        double thickness = THICKNESS * scale;
        double flatTop = y - FLAT_HEIGHT * scale;
        switch (preview) {
            case "sphere" -> circle(graphics, x, y, radius);
            case "shell" -> ring(graphics, x, y, radius, radius - thickness);
            case "dome" -> {
                if (fromAbove) {
                    ring(graphics, x, y, radius, radius - thickness);
                } else {
                    dome(graphics, x, y, radius, radius - thickness);
                }
            }
            case "pillar" -> {
                double top = fromAbove ? y - thickness / 2 : y - radius;
                double bottom = fromAbove ? y + thickness / 2 : y;
                box(graphics, x - thickness / 2, top, x + thickness / 2, bottom);
            }
            case "dot" -> box(graphics, x - scale / 2, y - scale / 2, x + scale / 2, y + scale / 2);
            case "linger" -> draw(graphics, "circle", x, y, LINGER_RADIUS, scale, fromAbove);
            case "circle" -> {
                if (fromAbove) {
                    circle(graphics, x, y, radius);
                } else {
                    box(graphics, x - radius, flatTop, x + radius, y);
                }
            }
            case "square" -> {
                if (fromAbove) {
                    box(graphics, x - radius, y - radius, x + radius, y + radius);
                } else {
                    box(graphics, x - radius, flatTop, x + radius, y);
                }
            }
            case "ring" -> {
                if (fromAbove) {
                    ring(graphics, x, y, radius, radius - thickness);
                } else {
                    // Only its edges show from the side
                    box(graphics, x - radius, flatTop, x - radius + thickness, y);
                    box(graphics, x + radius - thickness, flatTop, x + radius, y);
                }
            }
            case "cube" -> box(graphics, x - radius, y - radius, x + radius, y + radius);
            case "cone" -> cone(graphics, x, y, radius);
            case "line", "beam" -> box(graphics, x, y - LINE_WIDTH * scale / 2, x + radius, y + LINE_WIDTH * scale / 2);
            case "disc" -> box(graphics, x - thickness / 2, y - radius, x + thickness / 2, y + radius);
            case "wall" -> {
                double reach = fromAbove ? radius : WALL_HEIGHT * scale / 2;
                box(graphics, x - thickness / 2, y - reach, x + thickness / 2, y + reach);
            }
            case "projectile" -> projectile(graphics, x, y, scale);
            default -> circle(graphics, x, y, scale);
        }
    }

    private static void circle(GuiGraphicsExtractor graphics, int x, int y, double radius) {
        ring(graphics, x, y, radius, 0);
    }

    /** A ring from {@code inner} to {@code outer}, or a full circle with an inner of 0. */
    private static void ring(GuiGraphicsExtractor graphics, int x, int y, double outer, double inner) {
        band(graphics, x, y, outer, inner, false);
    }

    /** The top half of a ring. */
    private static void dome(GuiGraphicsExtractor graphics, int x, int y, double outer, double inner) {
        band(graphics, x, y, outer, inner, true);
    }

    private static void band(GuiGraphicsExtractor graphics, int x, int y, double outer, double inner, boolean topHalf) {
        int r = (int) Math.round(outer);
        for (int dy = -r; dy <= (topHalf ? 0 : r); dy++) {
            int outerX = (int) Math.round(Math.sqrt(Math.max(0, outer * outer - dy * dy)));
            if (Math.abs(dy) < inner) {
                int innerX = (int) Math.round(Math.sqrt(inner * inner - dy * dy));
                graphics.fill(x - outerX, y + dy, x - innerX, y + dy + 1, FILL);
                graphics.fill(x + innerX + 1, y + dy, x + outerX + 1, y + dy + 1, FILL);
            } else {
                graphics.fill(x - outerX, y + dy, x + outerX + 1, y + dy + 1, FILL);
            }
        }
        outline(graphics, x, y, outer, topHalf);
        if (inner >= 1) {
            outline(graphics, x, y, inner, topHalf);
        }
    }

    private static void outline(GuiGraphicsExtractor graphics, int x, int y, double radius, boolean topHalf) {
        int points = Math.max(16, (int) (radius * 6));
        for (int i = 0; i < points; i++) {
            double angle = i * 2 * Math.PI / points;
            // Screen y grows downwards
            if (topHalf && Math.sin(angle) > 0) {
                continue;
            }
            int px = x + (int) Math.round(Math.cos(angle) * radius);
            int py = y + (int) Math.round(Math.sin(angle) * radius);
            graphics.fill(px, py, px + 1, py + 1, OUTLINE);
        }
    }

    private static void box(GuiGraphicsExtractor graphics, double x0, double y0, double x1, double y1) {
        int left = (int) Math.round(x0);
        int top = (int) Math.round(y0);
        int right = (int) Math.round(x1);
        int bottom = (int) Math.round(y1);
        graphics.fill(left, top, right + 1, bottom + 1, FILL);
        graphics.fill(left, top, right + 1, top + 1, OUTLINE);
        graphics.fill(left, bottom, right + 1, bottom + 1, OUTLINE);
        graphics.fill(left, top, left + 1, bottom + 1, OUTLINE);
        graphics.fill(right, top, right + 1, bottom + 1, OUTLINE);
    }

    private static void cone(GuiGraphicsExtractor graphics, int x, int y, double length) {
        double half = Math.toRadians(CONE_HALF_ANGLE);
        int steps = Math.max(8, (int) length);
        int previousX = 0;
        int previousY = 0;
        for (int i = 0; i <= steps; i++) {
            double angle = -half + 2 * half * i / steps;
            int px = x + (int) Math.round(Math.cos(angle) * length);
            int py = y + (int) Math.round(Math.sin(angle) * length);
            if (i == 0 || i == steps) {
                line(graphics, x, y, px, py, OUTLINE);
            }
            if (i > 0) {
                line(graphics, previousX, previousY, px, py, OUTLINE);
            }
            previousX = px;
            previousY = py;
        }
    }

    private static void projectile(GuiGraphicsExtractor graphics, int x, int y, double scale) {
        int endX = x + (int) Math.round(PROJECTILE_FLIGHT * scale);
        line(graphics, x, y, endX, y, OUTLINE);
        circle(graphics, endX, y, PROJECTILE_BURST * scale);
    }

    /** A one-pixel line. */
    static void line(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int px = steps == 0 ? x0 : x0 + Math.round((float) (x1 - x0) * i / steps);
            int py = steps == 0 ? y0 : y0 + Math.round((float) (y1 - y0) * i / steps);
            graphics.fill(px, py, px + 1, py + 1, color);
        }
    }
}
