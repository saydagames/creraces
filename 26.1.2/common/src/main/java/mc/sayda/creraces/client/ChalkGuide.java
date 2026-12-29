package mc.sayda.creraces.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.client.render.ChalkStrokeRenderer;
import mc.sayda.creraces.item.ChalkItem;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.Spellcasting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A ritual's shape on the floor to trace with chalk, only visible to the player who picked it.
 * Follows the crosshair until a right-click pins it, sneak-scrolling changes its size.
 */
@SuppressWarnings("null")
public final class ChalkGuide {
    private static final float DEFAULT_SIZE = 5;
    private static final float MIN_SIZE = 2;
    private static final float MAX_SIZE = 16;
    private static final float SIZE_STEP = 0.5f;
    private static final double LEAVE_DISTANCE = 48;
    // Fainter while not pinned
    private static final int PINNED_COLOR = 0x7380C8FF;
    private static final int LOOSE_COLOR = 0x4080C8FF;
    private static final int CANDLE_COLOR = 0x99FFB347;
    private static final float CANDLE_MARK = 0.15f;
    // Just above the chalk
    private static final float LIFT = 0.004f;

    private record Pin(double x, double y, double z, float yaw, ResourceKey<Level> level) {
    }

    @Nullable
    private static UUID spell;
    @Nullable
    private static Spell.Ritual ritual;
    private static float size = DEFAULT_SIZE;
    @Nullable
    private static Pin pin;

    private ChalkGuide() {
    }

    public static boolean isShowing(UUID id) {
        return id.equals(spell);
    }

    /** Picks this ritual, or puts the guide away if it already is the current one. */
    public static void toggle(UUID id, Spell.Ritual chosen) {
        if (id.equals(spell)) {
            clear();
            return;
        }
        spell = id;
        ritual = chosen;
        pin = null;
    }

    public static void clear() {
        spell = null;
        ritual = null;
        pin = null;
    }

    /** The drawing for this spell is finished. */
    public static void done(UUID id) {
        if (id.equals(spell)) {
            clear();
        }
    }

    /** Tried first by the server when the drawing is checked. */
    @Nullable
    public static UUID pinnedSpell() {
        return pin != null ? spell : null;
    }

    static boolean wantsPin() {
        return ritual != null && pin == null;
    }

    static void pin(LocalPlayer player, BlockHitResult floor) {
        Vec3 at = floor.getLocation();
        pin = new Pin(at.x, floor.getBlockPos().getY() + 1, at.z, player.getYRot(), player.level().dimension());
    }

    /** Returns true if the scroll was used. */
    public static boolean scroll(Minecraft minecraft, double amount) {
        LocalPlayer player = minecraft.player;
        if (ritual == null || pin != null || amount == 0 || player == null || minecraft.screen != null
                || !player.isShiftKeyDown() || !(player.getMainHandItem().getItem() instanceof ChalkItem)) {
            return false;
        }
        size = Mth.clamp(size + (float) Math.signum(amount) * SIZE_STEP, MIN_SIZE, MAX_SIZE);
        return true;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (spell == null) {
            return;
        }
        Pin current = pin;
        if (player == null || Spellcasting.book(player).find(spell) == null) {
            clear();
        } else if (current != null && (player.level().dimension() != current.level()
                || player.distanceToSqr(current.x(), current.y(), current.z()) > LEAVE_DISTANCE * LEAVE_DISTANCE)) {
            clear();
        }
    }

    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        Spell.Ritual shown = ritual;
        if (shown == null || player == null || minecraft.level == null) {
            return;
        }
        Pin at = pin;
        if (at == null) {
            BlockHitResult floor = player.getMainHandItem().getItem() instanceof ChalkItem
                    ? ChalkInput.floorUnderCrosshair(minecraft) : null;
            if (floor == null) {
                return;
            }
            Vec3 spot = floor.getLocation();
            at = new Pin(spot.x, floor.getBlockPos().getY() + 1, spot.z, player.getYRot(), player.level().dimension());
        }
        int color = pin != null ? PINNED_COLOR : LOOSE_COLOR;
        Layout layout = Layout.of(shown, size, at.yaw());
        Vec3 eye = camera.pos;
        int light = LevelRenderer.getLightCoords(minecraft.level, BlockPos.containing(at.x(), at.y(), at.z()));
        poseStack.pushPose();
        poseStack.translate(at.x() - eye.x, at.y() - eye.y, at.z() - eye.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(ChalkStrokeRenderer.TEXTURE),
                (pose, consumer) -> drawGuide(pose, consumer, shown, layout, light, color));
        poseStack.popPose();
    }

    private static void drawGuide(PoseStack.Pose pose, VertexConsumer consumer, Spell.Ritual shown, Layout layout,
            int light, int color) {
        for (List<Spell.Point> stroke : shown.strokes()) {
            ChalkStrokeRenderer.drawLine(pose, consumer, layout.lay(stroke), LIFT, light, color);
        }
        for (Spell.Point candle : shown.candles()) {
            Spell.Point c = layout.lay(candle);
            ChalkStrokeRenderer.drawLine(pose, consumer, List.of(new Spell.Point(c.x() - CANDLE_MARK, c.y()),
                    new Spell.Point(c.x() + CANDLE_MARK, c.y())), LIFT, light, CANDLE_COLOR);
            ChalkStrokeRenderer.drawLine(pose, consumer, List.of(new Spell.Point(c.x(), c.y() - CANDLE_MARK),
                    new Spell.Point(c.x(), c.y() + CANDLE_MARK)), LIFT, light, CANDLE_COLOR);
        }
    }

    /**
     * Where the ritual goes on the floor. {@code size} is its longer side in blocks, and the top of
     * the composer's pad faces away from the player.
     */
    private record Layout(double centreX, double centreY, double scale, double cos, double sin) {
        static Layout of(Spell.Ritual ritual, float size, float yaw) {
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
            for (List<Spell.Point> stroke : ritual.strokes()) {
                for (Spell.Point point : stroke) {
                    minX = Math.min(minX, point.x());
                    minY = Math.min(minY, point.y());
                    maxX = Math.max(maxX, point.x());
                    maxY = Math.max(maxY, point.y());
                }
            }
            double longer = Math.max(Math.max(maxX - minX, maxY - minY), 1e-6);
            double turn = Math.toRadians(yaw);
            return new Layout((minX + maxX) / 2, (minY + maxY) / 2, size / longer, Math.cos(turn), Math.sin(turn));
        }

        /** From the composer's pad to the floor. */
        Spell.Point lay(Spell.Point point) {
            double x = (point.x() - centreX) * scale;
            double y = (point.y() - centreY) * scale;
            return new Spell.Point((float) (-cos * x + sin * y), (float) (-sin * x - cos * y));
        }

        List<Spell.Point> lay(List<Spell.Point> points) {
            List<Spell.Point> laid = new ArrayList<>(points.size());
            points.forEach(point -> laid.add(lay(point)));
            return laid;
        }
    }
}
