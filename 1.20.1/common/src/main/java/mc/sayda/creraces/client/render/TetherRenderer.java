package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws tethers: an undulating guardian-style beam from a caster to each entity they are linked to.
 * LevelRendererMixin calls {@link #render} right after entities, into the world's own buffers, so
 * terrain hides a tether the way it hides anything else.
 */
@SuppressWarnings("null")
public final class TetherRenderer {
    /** A tether that isn't refreshed for this long is dropped; the server resends each one every 20 ticks. */
    private static final int TIMEOUT_TICKS = 50;

    private record Tether(ResourceLocation texture, float width, boolean effects, long refreshedAt) {
    }

    /** Caster -> (target -> tether). */
    private static final Map<UUID, Map<UUID, Tether>> ACTIVE_TETHERS = new ConcurrentHashMap<>();

    private TetherRenderer() {
    }

    /** Forgets every tether, for when the player leaves the world. */
    public static void clear() {
        ACTIVE_TETHERS.clear();
    }

    public static void handleSync(UUID casterId, UUID targetId, boolean active, String texture, float width, boolean effects) {
        if (active) {
            ClientLevel level = Minecraft.getInstance().level;
            long now = level != null ? level.getGameTime() : 0;
            ACTIVE_TETHERS.computeIfAbsent(casterId, k -> new ConcurrentHashMap<>())
                    .put(targetId, new Tether(new ResourceLocation(texture), width, effects, now));
        } else {
            Map<UUID, Tether> tethers = ACTIVE_TETHERS.get(casterId);
            if (tethers != null) {
                tethers.remove(targetId);
            }
        }
    }

    /**
     * @param poseStack its pose is what entities are drawn with at this point of the frame
     */
    public static void render(PoseStack poseStack, MultiBufferSource buffers, Camera camera, float partialTick,
            ClientLevel level) {
        if (ACTIVE_TETHERS.isEmpty()) {
            return;
        }
        long gameTime = level.getGameTime();
        // A tether whose end never arrived, as when its caster left view range first, times out.
        ACTIVE_TETHERS.values().forEach(tethers -> tethers.values().removeIf(tether -> {
            long age = gameTime - tether.refreshedAt();
            return age < 0 || age > TIMEOUT_TICKS;
        }));
        ACTIVE_TETHERS.values().removeIf(Map::isEmpty);

        Vec3 cam = camera.getPosition();
        for (Map.Entry<UUID, Map<UUID, Tether>> casterEntry : ACTIVE_TETHERS.entrySet()) {
            Entity caster = level.getPlayerByUUID(casterEntry.getKey());
            if (caster == null || !caster.isAlive()) {
                continue;
            }
            for (Map.Entry<UUID, Tether> targetEntry : casterEntry.getValue().entrySet()) {
                Entity target = entityByUuid(level, targetEntry.getKey());
                if (target != null && target.isAlive()) {
                    drawTether(poseStack, buffers, cam, caster, target, targetEntry.getValue(), partialTick, gameTime);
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

    private static void drawTether(PoseStack poseStack, MultiBufferSource buffers, Vec3 cam, Entity caster,
            Entity target, Tether tether, float partialTick, long gameTime) {
        Vec3 start = caster.getPosition(partialTick).add(0, caster.getBbHeight() * 0.5, 0);
        Vec3 end = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);
        Vec3 direction = end.subtract(start);
        float length = (float) direction.length() + 1.0F;
        direction = direction.normalize();

        // Angles that turn local +Y onto the tether, as vanilla's guardian beam does.
        float pitch = (float) Math.acos(Mth.clamp((float) direction.y, -1.0F, 1.0F));
        float yaw = (float) Math.atan2(direction.z, direction.x);

        // Guardian beam timing on an unwrapped clock: wrapping the tick count would make the spin jump,
        // as its period is not a whole number of ticks. Doubles keep large game times precise.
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
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(tether.texture()));

        // Two crossing quads along the tether, the left half of the texture on each.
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

        // "effects": a spinning diamond at the target's end, flickering between the two right-hand frames.
        if (tether.effects()) {
            float frame = gameTime % 2 == 0 ? 0.0F : 0.5F;
            float[] u = { 0.5F, 1.0F, 1.0F, 0.5F };
            float[] v = { frame + 0.5F, frame + 0.5F, frame, frame };
            float[] corner = { 0.75F, 0.25F, 1.75F, 1.25F };
            for (int i = 0; i < 4; i++) {
                float angle = spin + corner[i] * Mth.PI;
                vertex(consumer, pose, Mth.cos(angle) * outerRadius, length, Mth.sin(angle) * outerRadius, u[i], v[i]);
            }
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        consumer.vertex(pose.pose(), x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
