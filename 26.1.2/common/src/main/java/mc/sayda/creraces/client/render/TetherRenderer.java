package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws tethers, a guardian-like beam from a caster to each linked entity. Called by
 * LevelRendererMixin right after block entities.
 */
@SuppressWarnings("null")
public final class TetherRenderer {
    /** The server resends tethers every 20 ticks. */
    private static final int TIMEOUT_TICKS = 50;

    private record Tether(Identifier texture, float width, boolean effects, long refreshedAt) {
    }

    /** By caster, then target. */
    private static final Map<UUID, Map<UUID, Tether>> ACTIVE_TETHERS = new ConcurrentHashMap<>();

    private TetherRenderer() {
    }

    /** Called when leaving a world. */
    public static void clear() {
        ACTIVE_TETHERS.clear();
    }

    public static void handleSync(UUID casterId, UUID targetId, boolean active, String texture, float width,
            boolean effects) {
        if (active) {
            ClientLevel level = Minecraft.getInstance().level;
            long now = level != null ? level.getGameTime() : 0;
            ACTIVE_TETHERS.computeIfAbsent(casterId, k -> new ConcurrentHashMap<>())
                    .put(targetId, new Tether(Identifier.parse(texture), width, effects, now));
        } else {
            Map<UUID, Tether> tethers = ACTIVE_TETHERS.get(casterId);
            if (tethers != null) {
                tethers.remove(targetId);
            }
        }
    }

    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera,
            float partialTick, ClientLevel level) {
        if (ACTIVE_TETHERS.isEmpty()) {
            return;
        }
        long gameTime = level.getGameTime();
        // The stop packet never came, the caster may have left view range
        ACTIVE_TETHERS.values().forEach(tethers -> tethers.values().removeIf(tether -> {
            long age = gameTime - tether.refreshedAt();
            return age < 0 || age > TIMEOUT_TICKS;
        }));
        ACTIVE_TETHERS.values().removeIf(Map::isEmpty);

        Vec3 cam = camera.pos;
        for (Map.Entry<UUID, Map<UUID, Tether>> casterEntry : ACTIVE_TETHERS.entrySet()) {
            Entity caster = level.getPlayerByUUID(casterEntry.getKey());
            if (caster == null || !caster.isAlive()) {
                continue;
            }
            for (Map.Entry<UUID, Tether> targetEntry : casterEntry.getValue().entrySet()) {
                Entity target = entityByUuid(level, targetEntry.getKey());
                if (target != null && target.isAlive()) {
                    drawTether(poseStack, collector, cam, caster, target, targetEntry.getValue(), partialTick,
                            gameTime);
                }
            }
        }
    }

    private static Entity entityByUuid(ClientLevel level, UUID uuid) {
        for (Entity entity : level.entitiesForRendering()) {
            if (entity.getUUID().equals(uuid)) {
                return entity;
            }
        }
        return null;
    }

    private static void drawTether(PoseStack poseStack, SubmitNodeCollector collector, Vec3 cam, Entity caster,
            Entity target, Tether tether, float partialTick, long gameTime) {
        Vec3 start = caster.getPosition(partialTick).add(0, caster.getBbHeight() * 0.5, 0);
        Vec3 end = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);
        Vec3 direction = end.subtract(start);
        float length = (float) direction.length() + 1.0F;
        direction = direction.normalize();

        // Same angles as in GuardianRenderer
        float pitch = (float) Math.acos(Mth.clamp((float) direction.y, -1.0F, 1.0F));
        float yaw = (float) Math.atan2(direction.z, direction.x);

        // Not wrapped, or the spin would jump. A double stays precise at large game times
        double time = gameTime + (double) partialTick;
        float scroll = (float) (time * 0.5 % 1.0);
        float spin = (float) (time * 0.05 * -1.5 % (Math.PI * 2));
        float innerRadius = tether.width() * 0.2F;
        float outerRadius = tether.width() * 0.282F;
        float vStart = -1.0F + scroll;
        float vEnd = length * 2.5F + vStart;

        poseStack.pushPose();
        poseStack.translate(start.x - cam.x, start.y - cam.y, start.z - cam.z);
        poseStack.mulPose(Axis.YP.rotationDegrees((Mth.HALF_PI - yaw) * Mth.RAD_TO_DEG));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch * Mth.RAD_TO_DEG));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(tether.texture()), (pose, consumer) -> {
            // Two crossing quads with the left half of the texture
            for (int quad = 0; quad < 2; quad++) {
                float angle = spin + quad * Mth.HALF_PI;
                float nearX = Mth.cos(angle + Mth.PI) * innerRadius;
                float nearZ = Mth.sin(angle + Mth.PI) * innerRadius;
                float farX = Mth.cos(angle) * innerRadius;
                float farZ = Mth.sin(angle) * innerRadius;
                vertex(consumer, pose, nearX, length, nearZ, 0.4999F, vEnd);
                vertex(consumer, pose, nearX, 0.0F, nearZ, 0.4999F, vStart);
                vertex(consumer, pose, farX, 0.0F, farZ, 0.0F, vStart);
                vertex(consumer, pose, farX, length, farZ, 0.0F, vEnd);
            }

            // A flickering diamond at the target, from the right half
            if (tether.effects()) {
                float frame = gameTime % 2 == 0 ? 0.0F : 0.5F;
                float[] u = { 0.5F, 1.0F, 1.0F, 0.5F };
                float[] v = { frame + 0.5F, frame + 0.5F, frame, frame };
                float[] corner = { 0.75F, 0.25F, 1.75F, 1.25F };
                for (int i = 0; i < 4; i++) {
                    float angle = spin + corner[i] * Mth.PI;
                    vertex(consumer, pose, Mth.cos(angle) * outerRadius, length, Mth.sin(angle) * outerRadius,
                            u[i], v[i]);
                }
            }
        });
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u,
            float v) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
