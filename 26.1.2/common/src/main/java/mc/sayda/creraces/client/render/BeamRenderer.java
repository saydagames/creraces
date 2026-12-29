package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.engine.AimOffset;
import mc.sayda.creraces.engine.actions.BeamAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Draws held beams and the short flash of single ones. Called by LevelRendererMixin right after
 * block entities, so beams get depth, fog and sorting like a beacon's.
 */
@SuppressWarnings("null")
public final class BeamRenderer {
    private static final Identifier BEAM_TEXTURE = Identifier.fromNamespaceAndPath("minecraft",
            "textures/entity/beacon/beacon_beam.png");
    /** The server resends held beams every 20 ticks. */
    private static final int HELD_TIMEOUT_TICKS = 50;
    private static final int FLASH_TICKS = 8;
    /** Keeps the beam out of the caster's face. */
    private static final double START_OFFSET = 0.8;
    private static final int SIDES = 8;

    private record HeldBeam(int color, float radius, float length, float yaw, float pitch, boolean pierceBlocks,
            long refreshedAt) {
    }

    private record Flash(Vec3 start, Vec3 end, int color, float radius, long firedAt) {
    }

    private record Segment(Vec3 eye, Vec3 end, float radius, int color, float fade) {
    }

    private static final Map<UUID, HeldBeam> HELD = new ConcurrentHashMap<>();
    private static final List<Flash> FLASHES = new CopyOnWriteArrayList<>();

    private BeamRenderer() {
    }

    public static void hold(UUID playerId, int color, float radius, float length, float yaw, float pitch,
            boolean pierceBlocks) {
        HELD.put(playerId, new HeldBeam(color, radius, length, yaw, pitch, pierceBlocks, now()));
    }

    public static void release(UUID playerId) {
        HELD.remove(playerId);
    }

    public static void flash(Vec3 start, Vec3 end, int color, float radius) {
        FLASHES.add(new Flash(start, end, color, radius, now()));
    }

    /** Called when leaving a world. */
    public static void clear() {
        HELD.clear();
        FLASHES.clear();
    }

    private static long now() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null ? level.getGameTime() : 0;
    }

    /** @param poseStack the entity pose, relative to the camera */
    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera,
            float partialTick, ClientLevel level) {
        if (HELD.isEmpty() && FLASHES.isEmpty()) {
            return;
        }
        long gameTime = level.getGameTime();
        List<Segment> segments = new ArrayList<>();

        Iterator<Map.Entry<UUID, HeldBeam>> held = HELD.entrySet().iterator();
        while (held.hasNext()) {
            Map.Entry<UUID, HeldBeam> entry = held.next();
            HeldBeam beam = entry.getValue();
            long age = gameTime - beam.refreshedAt();
            if (age < 0 || age > HELD_TIMEOUT_TICKS) {
                // The stop packet never came, the caster may have left view range
                held.remove();
                AnimationHandler.setBeamCasting(entry.getKey(), false);
                continue;
            }
            Player player = level.getPlayerByUUID(entry.getKey());
            if (player == null || player.isRemoved()) {
                continue;
            }
            Vec3 eye = player.getEyePosition(partialTick);
            Vec3 direction = AimOffset.turn(player.getViewXRot(partialTick), player.getViewYRot(partialTick),
                    beam.yaw(), beam.pitch());
            Vec3 end = BeamAction.endPoint(player, eye, direction, beam.length(), beam.pierceBlocks());
            segments.add(new Segment(eye, end, beam.radius(), beam.color(), 1.0F));
        }

        for (Flash flash : FLASHES) {
            float age = gameTime - flash.firedAt() + partialTick;
            if (age < 0 || age >= FLASH_TICKS) {
                FLASHES.remove(flash);
                continue;
            }
            segments.add(new Segment(flash.start(), flash.end(), flash.radius(), flash.color(),
                    1.0F - age / FLASH_TICKS));
        }

        if (segments.isEmpty()) {
            return;
        }
        // Same scroll as the beacon beam. Repeats after 40 ticks without a jump
        float scroll = Mth.frac(-(Math.floorMod(gameTime, 40L) + partialTick) * 0.2F);
        Vec3 cam = camera.pos;
        collector.submitCustomGeometry(poseStack, RenderTypes.beaconBeam(BEAM_TEXTURE, true), (pose, consumer) -> {
            for (Segment segment : segments) {
                drawBeam(consumer, pose, cam, segment, scroll);
            }
        });
    }

    private static void drawBeam(VertexConsumer consumer, PoseStack.Pose pose, Vec3 cam, Segment segment,
            float scroll) {
        Vec3 axis = segment.end().subtract(segment.eye());
        double fullLength = axis.length();
        if (fullLength <= START_OFFSET) {
            return; // Right against a wall
        }
        Vec3 direction = axis.scale(1.0 / fullLength);
        Vec3 start = segment.eye().add(direction.scale(START_OFFSET));
        float length = (float) (fullLength - START_OFFSET);
        float alpha = (segment.color() >>> 24) / 255.0F * segment.fade();

        tube(consumer, pose, cam, start, segment.end(), direction, segment.radius(), segment.color(), alpha * 0.35F,
                scroll, length);
        tube(consumer, pose, cam, start, segment.end(), direction, segment.radius() * 0.5F, segment.color(), alpha,
                scroll, length);
    }

    /** A tube of {@link #SIDES} faces, drawn from both sides so it is visible from inside. */
    private static void tube(VertexConsumer consumer, PoseStack.Pose pose, Vec3 cam, Vec3 start, Vec3 end,
            Vec3 direction, float radius, int color, float alpha, float scroll, float length) {
        // Two directions perpendicular to the beam
        Vec3 reference = Math.abs(direction.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right = direction.cross(reference).normalize();
        Vec3 up = right.cross(direction).normalize();
        int argb = (Mth.clamp((int) (alpha * 255), 0, 255) << 24) | (color & 0xFFFFFF);
        // Repeats once per beam width
        float vStart = scroll;
        float vEnd = scroll + length / (2.0F * Math.max(radius, 0.05F));

        for (int side = 0; side < SIDES; side++) {
            Vec3 a = edge(right, up, radius, side);
            Vec3 b = edge(right, up, radius, side + 1);
            Vec3 startA = start.add(a).subtract(cam);
            Vec3 startB = start.add(b).subtract(cam);
            Vec3 endA = end.add(a).subtract(cam);
            Vec3 endB = end.add(b).subtract(cam);

            vertex(consumer, pose, startA, argb, 0.0F, vStart);
            vertex(consumer, pose, startB, argb, 1.0F, vStart);
            vertex(consumer, pose, endB, argb, 1.0F, vEnd);
            vertex(consumer, pose, endA, argb, 0.0F, vEnd);

            vertex(consumer, pose, endA, argb, 0.0F, vEnd);
            vertex(consumer, pose, endB, argb, 1.0F, vEnd);
            vertex(consumer, pose, startB, argb, 1.0F, vStart);
            vertex(consumer, pose, startA, argb, 0.0F, vStart);
        }
    }

    private static Vec3 edge(Vec3 right, Vec3 up, float radius, int side) {
        double angle = side * (Math.PI * 2.0 / SIDES);
        return right.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 point, int argb, float u, float v) {
        consumer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
                .setColor(argb)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
