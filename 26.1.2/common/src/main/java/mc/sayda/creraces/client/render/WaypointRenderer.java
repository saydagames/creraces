package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.AbilityIconRenderer;
import mc.sayda.creraces.client.waypoint.Waypoint;
import mc.sayda.creraces.client.waypoint.WaypointStore;
import mc.sayda.creraces.mixin.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draws markers for a kitsune's gates in the spirit realm. On the HUD, so gates off screen can get
 * an arrow at the edge.
 */
public final class WaypointRenderer {
    private static final Identifier ARROW = Identifier.fromNamespaceAndPath("creraces",
            "textures/gui/waypoint_arrow.png");
    private static final int ICON_SIZE = 16;
    private static final int ARROW_SIZE = 12;
    /** For gates that no longer exist. */
    private static final int STALE_COLOR = 0x888888;
    private static final float EDGE_MARGIN = 20f;
    private static final float MIN_EDGE_MARGIN = 12f;
    /** Scale of the icon and label up close. */
    private static final float BASE_SCALE = 0.75f;
    /** Full size up to here. */
    private static final double NEAR_DISTANCE = 16.0;
    /** Down to FAR_SCALE here. */
    private static final double FAR_DISTANCE = 96.0;
    private static final float FAR_SCALE = 0.6f;
    /** Labels are opaque this close to the centre, as a fraction of the shorter screen side. */
    private static final float FOCUS_INNER = 0.07f;
    /** And at LABEL_MIN_OPACITY from here. */
    private static final float FOCUS_OUTER = 0.30f;
    private static final float LABEL_MIN_OPACITY = 0.0f;
    /** Upper limit per frame. */
    private static final int MAX_MARKERS = 64;

    private WaypointRenderer() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        CameraRenderState camera = mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
        if (player == null || mc.level == null || mc.options.hideGui || !camera.initialized) {
            return;
        }
        boolean inSpiritRealm = DataUtils.getVariables(player)
                .map(IPlayerVariables::isInSpiritRealm)
                .orElse(false);
        if (!inSpiritRealm || !WaypointStore.get().shouldRenderHud(player)) {
            return;
        }

        String dimension = mc.level.dimension().identifier().toString();
        Vec3 cameraPos = camera.pos;

        List<Candidate> candidates = new ArrayList<>();
        for (Waypoint wp : WaypointStore.get().all()) {
            if (!wp.dimension().equals(dimension)) {
                continue;
            }
            BlockPos pos = wp.pos();
            Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            candidates.add(new Candidate(wp, center, cameraPos.distanceTo(center)));
        }
        candidates.sort((a, b) -> Double.compare(a.distance, b.distance));

        Matrix4f viewProj = viewProjection(mc, camera);
        int guiWidth = mc.getWindow().getGuiScaledWidth();
        int guiHeight = mc.getWindow().getGuiScaledHeight();
        float userScale = (float) WaypointStore.get().markerScale();
        float arrowScale = (float) WaypointStore.get().arrowScale();

        int drawn = 0;
        for (Candidate c : candidates) {
            if (drawn >= MAX_MARKERS) {
                break;
            }
            drawn++;
            drawMarker(graphics, c, viewProj, cameraPos, guiWidth, guiHeight, userScale, arrowScale);
        }
    }

    /** Includes the hurt tilt and view bobbing. */
    private static Matrix4f viewProjection(Minecraft mc, CameraRenderState camera) {
        GameRendererAccessor renderer = (GameRendererAccessor) mc.gameRenderer;
        PoseStack bob = new PoseStack();
        renderer.creraces$bobHurt(camera, bob);
        if (mc.options.bobView().get()) {
            renderer.creraces$bobView(camera, bob);
        }
        return new Matrix4f(camera.projectionMatrix).mul(bob.last().pose()).mul(camera.viewRotationMatrix);
    }

    private static void drawMarker(GuiGraphicsExtractor graphics, Candidate c, Matrix4f viewProj, Vec3 cameraPos,
            int guiWidth, int guiHeight, float userScale, float arrowScale) {
        float markerMargin = Math.max(MIN_EDGE_MARGIN, EDGE_MARGIN * userScale * BASE_SCALE);
        float arrowMargin = Math.max(MIN_EDGE_MARGIN, EDGE_MARGIN * arrowScale);
        ScreenPoint sp = project(c.worldPos, cameraPos, viewProj, guiWidth, guiHeight, markerMargin, arrowMargin);
        boolean stale = c.waypoint.isStale();

        if (sp.offscreen) {
            drawArrow(graphics, sp.x, sp.y, sp.angle, stale ? STALE_COLOR : c.waypoint.color(), arrowScale);
            return;
        }

        float t = (float) Mth.clamp((c.distance - NEAR_DISTANCE) / (FAR_DISTANCE - NEAR_DISTANCE), 0.0, 1.0);
        float scale = userScale * BASE_SCALE * (1.0f - t * (1.0f - FAR_SCALE));
        int alpha = (int) (lookOpacity(sp, guiWidth, guiHeight) * 255);

        var pose = graphics.pose();
        Identifier icon = stale ? Waypoint.DEFAULT_ICON : c.waypoint.icon();
        int iconColor = stale ? STALE_COLOR : c.waypoint.color();
        pose.pushMatrix();
        pose.translate(sp.x, sp.y);
        pose.scale(scale, scale);
        AbilityIconRenderer.render(graphics, icon, -ICON_SIZE / 2, -ICON_SIZE / 2, ICON_SIZE, iconColor);
        pose.popMatrix();

        if (alpha == 0) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String label = c.waypoint.displayName();
        int textColor = (alpha << 24) | (stale ? STALE_COLOR : 0xFFFFFF);
        pose.pushMatrix();
        pose.translate(sp.x, sp.y + (ICON_SIZE / 2f + 2f) * scale);
        pose.scale(scale, scale);
        graphics.centeredText(font, label, 0, 0, textColor);
        graphics.centeredText(font, formatDistance(c.distance), 0, font.lineHeight, (alpha << 24) | 0xAAAAAA);
        pose.popMatrix();
    }

    /** 1 on the crosshair, down to LABEL_MIN_OPACITY further out. */
    private static float lookOpacity(ScreenPoint sp, int guiWidth, int guiHeight) {
        float reference = Math.min(guiWidth, guiHeight);
        float offCenter = (float) Math.hypot(sp.x - guiWidth / 2f, sp.y - guiHeight / 2f) / reference;
        float t = Mth.clamp((offCenter - FOCUS_INNER) / (FOCUS_OUTER - FOCUS_INNER), 0.0f, 1.0f);
        float eased = t * t * (3.0f - 2.0f * t);
        return 1.0f - eased * (1.0f - LABEL_MIN_OPACITY);
    }

    private static String formatDistance(double distance) {
        return distance >= 1000.0
                ? String.format(Locale.ROOT, "%.1fkm", distance / 1000.0)
                : (int) distance + "m";
    }

    private static void drawArrow(GuiGraphicsExtractor graphics, float x, float y, float angle, int color,
            float userScale) {
        int size = Math.max(6, Math.round(ARROW_SIZE * userScale));
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.rotate(angle);
        graphics.blit(RenderPipelines.GUI_TEXTURED, ARROW, -size / 2, -size / 2, 0, 0, size, size, size, size,
                ARGB.opaque(color));
        pose.popMatrix();
    }

    /** From world to GUI coordinates. Points off screen are clamped to the edge and get the angle for their arrow. */
    private static ScreenPoint project(Vec3 worldPos, Vec3 cameraPos, Matrix4f viewProj, int guiWidth,
            int guiHeight, float markerMargin, float arrowMargin) {
        Vector4f clip = new Vector4f(
                (float) (worldPos.x - cameraPos.x),
                (float) (worldPos.y - cameraPos.y),
                (float) (worldPos.z - cameraPos.z),
                1.0f);
        viewProj.transform(clip);

        // A negative w flips both axes for points behind the camera
        boolean behind = clip.w <= 0.0001f;
        float ndcX = behind ? -(clip.x / clip.w) : clip.x / clip.w;
        float ndcY = behind ? -(clip.y / clip.w) : clip.y / clip.w;

        float sx = (ndcX * 0.5f + 0.5f) * guiWidth;
        float sy = (1.0f - (ndcY * 0.5f + 0.5f)) * guiHeight;

        boolean offscreen = behind || sx < markerMargin || sx > guiWidth - markerMargin
                || sy < markerMargin || sy > guiHeight - markerMargin;
        if (!offscreen) {
            return new ScreenPoint(sx, sy, false, 0f);
        }

        float cx = guiWidth / 2f;
        float cy = guiHeight / 2f;
        float dx = sx - cx;
        float dy = sy - cy;
        if (dx == 0 && dy == 0) {
            dx = 1;
        }
        float angle = (float) Math.atan2(dy, dx);
        float halfW = guiWidth / 2f - arrowMargin;
        float halfH = guiHeight / 2f - arrowMargin;
        float scale = Math.min(
                dx != 0 ? Math.abs(halfW / dx) : Float.MAX_VALUE,
                dy != 0 ? Math.abs(halfH / dy) : Float.MAX_VALUE);
        return new ScreenPoint(cx + dx * scale, cy + dy * scale, true, angle);
    }

    private record Candidate(Waypoint waypoint, Vec3 worldPos, double distance) {
    }

    private record ScreenPoint(float x, float y, boolean offscreen, float angle) {
    }
}
