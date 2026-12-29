package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.spellcraft.RitualSketch;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.UnaryOperator;

/**
 * The paint tool for chalk rituals in the composer's Trigger tab. Shapes snap to the points of
 * other shapes, lines join two points, and candles go on any line. The result is the draft's
 * sketch, see RitualSketch. Positions are in pad pixels.
 */
@SuppressWarnings("null")
final class RitualPad {
    static final int WIDTH = 144;
    static final int HEIGHT = 92;
    static final int TOOLS_WIDTH = 74;
    private static final int SNAP = 4;
    private static final int MIN_RADIUS = 4;
    private static final int CANDLE_REACH = 5;
    // Candles this close to a shape move with it
    private static final float ON_SHAPE = 1;
    private static final int MAX_SHAPES = 16;
    private static final int MAX_PEN_STROKES = 16;
    private static final int MAX_PEN_POINTS = 256;
    private static final int MAX_CANDLES = 12;
    private static final int HISTORY = 40;
    private static final int CHALK = 0xFFF2F2F2;
    private static final int PREVIEW = 0xFFB98CFF;
    private static final int NODE = 0xFF8A8A8A;
    private static final int PICKED = 0xFFFFE066;
    private static final int CANDLE = 0xFFFFC85A;
    private static final int TEXT = 0xFF404040;

    enum Tool {
        SELECT, SHAPE, LINE, PEN, CANDLE
    }

    private enum Kind {
        SHAPE, LINK, PEN, CANDLE
    }

    /** What is selected, as an index into the draft's list. */
    private record Picked(Kind kind, int index) {
    }

    /** A shape's corner or centre. */
    private record Node(int shape, int corner, Spell.Point at) {
    }

    private record Snapshot(List<RitualSketch.Shape> shapes, List<RitualSketch.Link> links,
            List<List<Spell.Point>> pen, List<Spell.Point> candles) {
    }

    /**
     * A drag with its starting state, so it is one undo step. {@code corner} is -1 when moving.
     * {@code riders} are the candles on the shape.
     */
    private record Drag(Spell.Point from, @Nullable RitualSketch.Shape shape, @Nullable List<Spell.Point> pen,
            List<Integer> riders, List<Spell.Point> riderStarts, int corner) {
    }

    private final SpellDraft draft;
    private final Runnable changed;
    private final Deque<Snapshot> history = new ArrayDeque<>();
    private Tool tool = Tool.SHAPE;
    @Nullable
    private Picked picked;
    @Nullable
    private Node lineStart;
    @Nullable
    private Spell.Point dragCentre;
    @Nullable
    private Spell.Point dragTo;
    @Nullable
    private List<Spell.Point> penStroke;
    @Nullable
    private Drag drag;
    @Nullable
    private PartButton curveButton;

    RitualPad(SpellDraft draft, Runnable changed) {
        this.draft = draft;
        this.changed = changed;
    }

    /** Tools and settings go in a column at (toolsX, y), undo, delete and clear below the pad at (padX, y). */
    void addWidgets(Consumer<AbstractWidget> add, int padX, int toolsX, int y, Runnable rebuild) {
        Tool[] tools = Tool.values();
        for (int i = 0; i < tools.length; i++) {
            Tool each = tools[i];
            PartButton button = new PartButton(toolsX + (i % 2) * 38, y + (i / 2) * 18, 36, 16,
                    Component.translatable("gui.creraces.composer.tool." + each.name().toLowerCase(Locale.ROOT)), b -> {
                        tool = each;
                        lineStart = null;
                        rebuild.run();
                    });
            button.active = tool != each;
            add.accept(button);
        }
        stepper(add, toolsX, y + 56, this::corners, count -> changeShape(shape -> shape.withCorners(count),
                () -> draft.shapeCorners = Math.max(RitualSketch.MIN_CORNERS,
                        Math.min(RitualSketch.MAX_CORNERS, count))));
        curveButton = new PartButton(toolsX, y + 74, TOOLS_WIDTH, 16, curveLabel(), b -> {
            boolean round = !curved();
            changeShape(shape -> shape.withCurved(round), () -> draft.shapeCurved = round);
        });
        add.accept(curveButton);

        int actionsY = y + HEIGHT + 2;
        int third = (WIDTH - 4) / 3;
        add.accept(new PartButton(padX, actionsY, third, 16, Component.translatable("gui.creraces.composer.undo"),
                b -> undo()));
        add.accept(new PartButton(padX + third + 2, actionsY, third, 16,
                Component.translatable("gui.creraces.composer.delete"),
                b -> deletePicked()));
        Component clear = Component.translatable("gui.creraces.composer.clear");
        add.accept(new PartButton(padX + 2 * (third + 2), actionsY, third, 16, clear, b -> {
            remember();
            draft.shapes.clear();
            draft.links.clear();
            draft.penStrokes.clear();
            draft.candles.clear();
            picked = null;
            changed.run();
        }));
    }

    void renderSettings(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        if (curveButton != null) {
            curveButton.setMessage(curveLabel());
        }
        graphics.text(font, Component.translatable("gui.creraces.composer.sides"), x, y + 60, TEXT, false);
        drawCentred(graphics, font, String.valueOf(corners()), x + 54, y + 60);
    }

    void render(GuiGraphicsExtractor graphics, int x, int y) {
        GuiParts.draw(graphics, GuiParts.FIELD, x, y, WIDTH, HEIGHT);
        graphics.enableScissor(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1);
        for (int i = 0; i < draft.shapes.size(); i++) {
            int color = isPicked(Kind.SHAPE, i) ? PICKED : CHALK;
            RitualSketch.strokesOf(draft.shapes.get(i)).forEach(stroke -> line(graphics, x, y, stroke, color));
        }
        for (int i = 0; i < draft.links.size(); i++) {
            int color = isPicked(Kind.LINK, i) ? PICKED : CHALK;
            linkStrokes(i).forEach(stroke -> line(graphics, x, y, stroke, color));
        }
        for (int i = 0; i < draft.penStrokes.size(); i++) {
            line(graphics, x, y, draft.penStrokes.get(i), isPicked(Kind.PEN, i) ? PICKED : CHALK);
        }
        if (penStroke != null) {
            line(graphics, x, y, penStroke, CHALK);
        }
        RitualSketch.Shape preview = previewShape();
        if (preview != null) {
            RitualSketch.strokesOf(preview).forEach(stroke -> line(graphics, x, y, stroke, PREVIEW));
        }
        if (tool == Tool.SHAPE || tool == Tool.LINE) {
            for (Node node : nodes()) {
                boolean start = lineStart != null && lineStart.equals(node);
                dot(graphics, x, y, node.at(), 1, start ? PICKED : NODE);
            }
        }
        RitualSketch.Shape shape = pickedShape();
        if (tool == Tool.SELECT && shape != null) {
            // Handles for resizing and turning
            for (int corner = 0; corner < shape.corners(); corner++) {
                dot(graphics, x, y, shape.corner(corner), 2, PICKED);
            }
        }
        for (int i = 0; i < draft.candles.size(); i++) {
            Spell.Point candle = draft.candles.get(i);
            int cx = x + Math.round(candle.x());
            int cy = y + Math.round(candle.y());
            if (isPicked(Kind.CANDLE, i)) {
                graphics.fill(cx - 2, cy - 2, cx + 3, cy + 3, PICKED);
            }
            graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, CANDLE);
        }
        graphics.disableScissor();
    }

    /** Left click uses the tool, right click removes. */
    boolean mouseClicked(float x, float y, int button) {
        Spell.Point at = new Spell.Point(clamp(x, WIDTH), clamp(y, HEIGHT));
        switch (tool) {
            case SELECT -> {
                if (button == 0) {
                    pickAndDrag(at);
                } else {
                    picked = pickAt(at);
                    deletePicked();
                }
            }
            case SHAPE -> {
                Node node = nodeAt(at, -1);
                if (button == 1) {
                    if (node != null && node.corner() == RitualSketch.CENTRE) {
                        picked = new Picked(Kind.SHAPE, node.shape());
                        deletePicked();
                    }
                } else {
                    dragCentre = node != null ? node.at() : at;
                    dragTo = dragCentre;
                }
            }
            case LINE -> {
                Node node = nodeAt(at, -1);
                if (button == 1) {
                    picked = linkAt(at);
                    deletePicked();
                } else if (node == null) {
                    lineStart = null;
                } else if (lineStart == null) {
                    lineStart = node;
                } else if (!lineStart.equals(node)) {
                    remember();
                    draft.links.add(new RitualSketch.Link(lineStart.shape(), lineStart.corner(), node.shape(),
                            node.corner()));
                    lineStart = null;
                    changed.run();
                }
            }
            case PEN -> {
                if (button == 0 && draft.penStrokes.size() < MAX_PEN_STROKES) {
                    penStroke = new ArrayList<>(List.of(at));
                }
            }
            case CANDLE -> toggleCandle(at);
        }
        return true;
    }

    void mouseDragged(float x, float y) {
        Spell.Point at = new Spell.Point(clamp(x, WIDTH), clamp(y, HEIGHT));
        if (drag != null) {
            dragPicked(drag, at);
        } else if (dragCentre != null) {
            dragTo = at;
        } else if (penStroke != null && penStroke.size() < MAX_PEN_POINTS) {
            Spell.Point last = penStroke.get(penStroke.size() - 1);
            // Skip points that barely moved
            if (Math.hypot(at.x() - last.x(), at.y() - last.y()) >= 3) {
                penStroke.add(at);
            }
        }
    }

    void mouseReleased() {
        if (drag != null) {
            // Update the spell once the drag ends
            drag = null;
            changed.run();
        }
        if (dragCentre != null) {
            RitualSketch.Shape shape = previewShape();
            if (shape != null && draft.shapes.size() < MAX_SHAPES) {
                remember();
                draft.shapes.add(shape);
                picked = new Picked(Kind.SHAPE, draft.shapes.size() - 1);
                changed.run();
            } else {
                // A click without dragging selects
                Node node = nodeAt(dragCentre, -1);
                picked = node != null && node.corner() == RitualSketch.CENTRE
                        ? new Picked(Kind.SHAPE, node.shape()) : null;
            }
            dragCentre = null;
            dragTo = null;
        }
        if (penStroke != null) {
            if (penStroke.size() >= 2) {
                remember();
                draft.penStrokes.add(penStroke);
                changed.run();
            }
            penStroke = null;
        }
    }

    /** Deleting a shape also deletes its lines. */
    void deletePicked() {
        if (picked == null) {
            return;
        }
        remember();
        int index = picked.index();
        switch (picked.kind()) {
            case SHAPE -> {
                draft.shapes.remove(index);
                // Drop its lines and shift the indices of the others
                List<RitualSketch.Link> kept = new ArrayList<>();
                for (RitualSketch.Link link : draft.links) {
                    if (link.fromShape() != index && link.toShape() != index) {
                        kept.add(new RitualSketch.Link(shift(link.fromShape(), index), link.fromCorner(),
                                shift(link.toShape(), index), link.toCorner()));
                    }
                }
                draft.links.clear();
                draft.links.addAll(kept);
            }
            case LINK -> draft.links.remove(index);
            case PEN -> draft.penStrokes.remove(index);
            case CANDLE -> draft.candles.remove(index);
        }
        picked = null;
        lineStart = null;
        changed.run();
    }

    /** The selected shape's handles go first. */
    private void pickAndDrag(Spell.Point at) {
        RitualSketch.Shape shape = pickedShape();
        if (shape != null) {
            for (int corner = 0; corner < shape.corners(); corner++) {
                if (near(shape.corner(corner), at)) {
                    beginDrag(at, corner);
                    return;
                }
            }
        }
        picked = pickAt(at);
        // Lines can be selected but not moved
        if (picked != null && picked.kind() != Kind.LINK) {
            beginDrag(at, -1);
        }
    }

    /** Smallest first, so candles win over lines. */
    @Nullable
    private Picked pickAt(Spell.Point at) {
        Picked found = candleAt(at);
        if (found == null) {
            found = shapeAt(at);
        }
        if (found == null) {
            found = penAt(at);
        }
        return found != null ? found : linkAt(at);
    }

    /** {@code corner} is the handle, or -1 for moving. */
    private void beginDrag(Spell.Point at, int corner) {
        if (picked == null) {
            return;
        }
        remember();
        RitualSketch.Shape shape = pickedShape();
        List<Integer> riders = new ArrayList<>();
        List<Spell.Point> riderStarts = new ArrayList<>();
        if (shape != null) {
            List<List<Spell.Point>> outline = RitualSketch.strokesOf(shape);
            for (int i = 0; i < draft.candles.size(); i++) {
                Spell.Point candle = draft.candles.get(i);
                Spell.Point onLine = closestOn(outline, candle);
                if (onLine != null && distance(onLine, candle) <= ON_SHAPE) {
                    riders.add(i);
                    riderStarts.add(candle);
                }
            }
        }
        List<Spell.Point> pen = picked.kind() == Kind.PEN ? List.copyOf(draft.penStrokes.get(picked.index())) : null;
        drag = new Drag(at, shape, pen, riders, riderStarts, corner);
    }

    private void dragPicked(Drag current, Spell.Point at) {
        if (picked == null) {
            return;
        }
        float dx = at.x() - current.from().x();
        float dy = at.y() - current.from().y();
        switch (picked.kind()) {
            case SHAPE -> {
                RitualSketch.Shape start = current.shape();
                if (start == null) {
                    return;
                }
                RitualSketch.Shape moved = current.corner() >= 0 ? reshape(start, current.corner(), at)
                        : move(start, new Spell.Point(start.centre().x() + dx, start.centre().y() + dy));
                draft.shapes.set(picked.index(), moved);
                for (int i = 0; i < current.riders().size(); i++) {
                    draft.candles.set(current.riders().get(i), carry(current.riderStarts().get(i), start, moved));
                }
            }
            case PEN -> {
                List<Spell.Point> start = current.pen();
                if (start == null) {
                    return;
                }
                List<Spell.Point> moved = new ArrayList<>(start.size());
                start.forEach(point -> moved.add(new Spell.Point(point.x() + dx, point.y() + dy)));
                draft.penStrokes.set(picked.index(), moved);
            }
            case CANDLE -> {
                // Candles slide along the lines
                Spell.Point onLine = closestOnLines(at);
                if (onLine != null) {
                    draft.candles.set(picked.index(), onLine);
                }
            }
            case LINK -> {
            }
        }
    }

    /** Moves one corner by resizing and turning the shape. */
    private static RitualSketch.Shape reshape(RitualSketch.Shape shape, int corner, Spell.Point at) {
        float radius = Math.max(MIN_RADIUS, distance(shape.centre(), at));
        double angle = Math.atan2(at.y() - shape.centre().y(), at.x() - shape.centre().x())
                - 2 * Math.PI * corner / shape.corners();
        return new RitualSketch.Shape(shape.centre(), radius, (float) angle, shape.corners(), shape.curved());
    }

    /** Snaps to other shapes. */
    private RitualSketch.Shape move(RitualSketch.Shape shape, Spell.Point centre) {
        Node node = nodeAt(centre, picked != null ? picked.index() : -1);
        return new RitualSketch.Shape(node != null ? node.at() : centre, shape.radius(), shape.angle(), shape.corners(),
                shape.curved());
    }

    /** Moves a point along with its shape. */
    private static Spell.Point carry(Spell.Point point, RitualSketch.Shape from, RitualSketch.Shape to) {
        double scale = to.radius() / Math.max(1e-3, from.radius());
        double turn = to.angle() - from.angle();
        double px = (point.x() - from.centre().x()) * scale;
        double py = (point.y() - from.centre().y()) * scale;
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        return new Spell.Point((float) (to.centre().x() + cos * px - sin * py),
                (float) (to.centre().y() + sin * px + cos * py));
    }

    /** Null while it is too small. */
    @Nullable
    private RitualSketch.Shape previewShape() {
        if (dragCentre == null || dragTo == null) {
            return null;
        }
        float radius = distance(dragCentre, dragTo);
        if (radius < MIN_RADIUS) {
            return null;
        }
        float angle = (float) Math.atan2(dragTo.y() - dragCentre.y(), dragTo.x() - dragCentre.x());
        return new RitualSketch.Shape(dragCentre, radius, angle, draft.shapeCorners, draft.shapeCurved);
    }

    private List<Node> nodes() {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < draft.shapes.size(); i++) {
            RitualSketch.Shape shape = draft.shapes.get(i);
            nodes.add(new Node(i, RitualSketch.CENTRE, shape.centre()));
            for (int corner = 0; corner < shape.corners(); corner++) {
                nodes.add(new Node(i, corner, shape.corner(corner)));
            }
        }
        return nodes;
    }

    /** The closest node to snap to, ignoring shape {@code except} (-1 for none). */
    @Nullable
    private Node nodeAt(Spell.Point at, int except) {
        Node best = null;
        double closest = SNAP;
        for (Node node : nodes()) {
            double distance = distance(node.at(), at);
            if (node.shape() != except && distance <= closest) {
                best = node;
                closest = distance;
            }
        }
        return best;
    }

    @Nullable
    private Picked candleAt(Spell.Point at) {
        for (int i = draft.candles.size() - 1; i >= 0; i--) {
            if (near(draft.candles.get(i), at)) {
                return new Picked(Kind.CANDLE, i);
            }
        }
        return null;
    }

    /** The topmost shape under the mouse. */
    @Nullable
    private Picked shapeAt(Spell.Point at) {
        for (int i = draft.shapes.size() - 1; i >= 0; i--) {
            RitualSketch.Shape shape = draft.shapes.get(i);
            if (near(shape.centre(), at) || onStrokes(RitualSketch.strokesOf(shape), at)) {
                return new Picked(Kind.SHAPE, i);
            }
        }
        return null;
    }

    @Nullable
    private Picked penAt(Spell.Point at) {
        for (int i = draft.penStrokes.size() - 1; i >= 0; i--) {
            if (onStrokes(List.of(draft.penStrokes.get(i)), at)) {
                return new Picked(Kind.PEN, i);
            }
        }
        return null;
    }

    @Nullable
    private Picked linkAt(Spell.Point at) {
        for (int i = draft.links.size() - 1; i >= 0; i--) {
            if (onStrokes(linkStrokes(i), at)) {
                return new Picked(Kind.LINK, i);
            }
        }
        return null;
    }

    /** Empty if one of its shapes is gone. */
    private List<List<Spell.Point>> linkStrokes(int index) {
        return RitualSketch.strokes(draft.shapes, List.of(draft.links.get(index)), List.of());
    }

    /** Removes the candle here, or adds one to the nearest line. */
    private void toggleCandle(Spell.Point at) {
        Picked existing = candleAt(at);
        if (existing != null) {
            picked = existing;
            deletePicked();
            return;
        }
        Spell.Point onLine = closestOnLines(at);
        if (onLine != null && draft.candles.size() < MAX_CANDLES) {
            remember();
            draft.candles.add(onLine);
            changed.run();
        }
    }

    @Nullable
    private Spell.Point closestOnLines(Spell.Point at) {
        Spell.Point closest = closestOn(RitualSketch.strokes(draft.shapes, draft.links, draft.penStrokes), at);
        return closest != null && distance(closest, at) <= CANDLE_REACH ? closest : null;
    }

    private static boolean onStrokes(List<List<Spell.Point>> strokes, Spell.Point at) {
        Spell.Point closest = closestOn(strokes, at);
        return closest != null && near(closest, at);
    }

    /** Null without strokes. */
    @Nullable
    private static Spell.Point closestOn(List<List<Spell.Point>> strokes, Spell.Point at) {
        Spell.Point best = null;
        double closest = Double.MAX_VALUE;
        for (List<Spell.Point> stroke : strokes) {
            for (int i = 1; i < stroke.size(); i++) {
                Spell.Point point = closestOnSegment(stroke.get(i - 1), stroke.get(i), at);
                double distance = distance(point, at);
                if (distance < closest) {
                    best = point;
                    closest = distance;
                }
            }
        }
        return best;
    }

    private static Spell.Point closestOnSegment(Spell.Point a, Spell.Point b, Spell.Point at) {
        float dx = b.x() - a.x();
        float dy = b.y() - a.y();
        float lengthSquared = dx * dx + dy * dy;
        float along = (at.x() - a.x()) * dx + (at.y() - a.y()) * dy;
        float t = lengthSquared == 0 ? 0 : Math.max(0, Math.min(1, along / lengthSquared));
        return new Spell.Point(a.x() + t * dx, a.y() + t * dy);
    }

    private static float distance(Spell.Point a, Spell.Point b) {
        return (float) Math.hypot(a.x() - b.x(), a.y() - b.y());
    }

    private static boolean near(Spell.Point a, Spell.Point b) {
        return distance(a, b) <= SNAP;
    }

    private static int shift(int shape, int removed) {
        return shape > removed ? shape - 1 : shape;
    }

    /** Applies to the selected shape and to new ones. */
    private void changeShape(UnaryOperator<RitualSketch.Shape> change, Runnable setting) {
        setting.run();
        RitualSketch.Shape shape = pickedShape();
        if (shape != null) {
            remember();
            draft.shapes.set(picked.index(), change.apply(shape));
        }
        changed.run();
    }

    private boolean isPicked(Kind kind, int index) {
        return picked != null && picked.kind() == kind && picked.index() == index;
    }

    @Nullable
    private RitualSketch.Shape pickedShape() {
        return picked != null && picked.kind() == Kind.SHAPE && picked.index() < draft.shapes.size()
                ? draft.shapes.get(picked.index()) : null;
    }

    private int corners() {
        RitualSketch.Shape shape = pickedShape();
        return shape != null ? shape.corners() : draft.shapeCorners;
    }

    private boolean curved() {
        RitualSketch.Shape shape = pickedShape();
        return shape != null ? shape.curved() : draft.shapeCurved;
    }

    private Component curveLabel() {
        return Component.translatable(curved() ? "gui.creraces.composer.curved" : "gui.creraces.composer.straight");
    }

    private void remember() {
        history.push(new Snapshot(List.copyOf(draft.shapes), List.copyOf(draft.links),
                draft.penStrokes.stream().map(List::copyOf).toList(), List.copyOf(draft.candles)));
        while (history.size() > HISTORY) {
            history.removeLast();
        }
    }

    private void undo() {
        Snapshot last = history.poll();
        if (last == null) {
            return;
        }
        draft.shapes.clear();
        draft.shapes.addAll(last.shapes());
        draft.links.clear();
        draft.links.addAll(last.links());
        draft.penStrokes.clear();
        last.pen().forEach(stroke -> draft.penStrokes.add(new ArrayList<>(stroke)));
        draft.candles.clear();
        draft.candles.addAll(last.candles());
        picked = null;
        lineStart = null;
        changed.run();
    }

    /** "-" and "+" with room for the number between them. */
    private static void stepper(Consumer<AbstractWidget> add, int x, int y, IntSupplier get, IntConsumer set) {
        add.accept(new PartButton(x + 34, y, 10, 16, Component.literal("-"), b -> set.accept(get.getAsInt() - 1)));
        add.accept(new PartButton(x + TOOLS_WIDTH - 10, y, 10, 16, Component.literal("+"),
                b -> set.accept(get.getAsInt() + 1)));
    }

    private static void drawCentred(GuiGraphicsExtractor graphics, Font font, String text, int centreX, int y) {
        graphics.text(font, text, centreX - font.width(text) / 2, y, TEXT, false);
    }

    private static void dot(GuiGraphicsExtractor graphics, int x, int y, Spell.Point at, int size, int color) {
        int px = x + Math.round(at.x());
        int py = y + Math.round(at.y());
        graphics.fill(px - size, py - size, px + size, py + size, color);
    }

    private static void line(GuiGraphicsExtractor graphics, int x, int y, List<Spell.Point> points, int color) {
        for (int i = 1; i < points.size(); i++) {
            Spell.Point from = points.get(i - 1);
            Spell.Point to = points.get(i);
            AreaSketch.line(graphics, x + Math.round(from.x()), y + Math.round(from.y()), x + Math.round(to.x()),
                    y + Math.round(to.y()), color);
        }
    }

    private static float clamp(float value, int max) {
        return Math.max(0, Math.min(max, value));
    }
}
