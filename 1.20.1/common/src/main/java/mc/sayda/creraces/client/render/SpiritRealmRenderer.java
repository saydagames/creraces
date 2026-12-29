package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.SpiritMobilityHandler;
import mc.sayda.creraces.registry.ModGameRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;

public class SpiritRealmRenderer {

    public static volatile boolean CLIENT_SPIRIT_FLAME_VISIBLE = true;

    public static final ResourceLocation SPIRIT_MOON_ATLAS = new ResourceLocation("creraces",
            "textures/environment/moon_phases.png");
    private static final ResourceLocation MOON_LOCATION = new ResourceLocation("textures/environment/moon_phases.png");
    private static final float MOON_ALPHA = 0.5f;
    private static final float MOON_SIZE = 20.0f;

    public static void renderScreenTint(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;

        DataUtils.getVariables(mc.player).ifPresent(vars -> {
            if (vars.isInSpiritRealm()) {
                int width = mc.getWindow().getGuiScaledWidth();
                int height = mc.getWindow().getGuiScaledHeight();

                // Uses RenderType.gui(), so don't touch the blend state here
                graphics.fill(0, 0, width, height, 0x2240BFFF);
            }
        });
    }

    public static void spawnSpiritFlameParticles(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) return;
        MinecraftServer localServer = minecraft.getSingleplayerServer();
        boolean flameVisible = localServer != null
                ? localServer.overworld().getGameRules().getRule(ModGameRules.SPIRIT_FLAME_VISIBLE).get()
                : CLIENT_SPIRIT_FLAME_VISIBLE;
        if (!flameVisible) return;
        if (SpiritMobilityHandler.isOnSpiritPlane(minecraft.player)) return;

        for (Player p : minecraft.level.players()) {
            if (p == minecraft.player) continue;
            if (!SpiritMobilityHandler.isOnSpiritPlane(p)) continue;
            minecraft.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    p.getX(), p.getY() + p.getBbHeight() * 0.5, p.getZ(),
                    0.0, 0.005, 0.0);
        }
    }

    /** Called by LevelRendererMixin instead of vanilla's sun and moon. */
    public static void renderSecondMoon(PoseStack poseStack, float partialTicks, boolean isMirror) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null)
            return;

        DataUtils.getVariables(mc.player).ifPresent(vars -> {
            if (vars.isInSpiritRealm()) {
                // Leave depth writes off, or the dark plane below the horizon covers the world underground
                RenderSystem.enableBlend();
                RenderSystem.disableDepthTest();

                // The normal moon
                renderMoonUnit(poseStack, partialTicks, false, isMirror);

                // The spirit moon, lined up on the ninth night
                renderMoonUnit(poseStack, partialTicks, true, isMirror);

                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
                RenderSystem.enableDepthTest();
            }
        });
    }

    private static void renderMoonUnit(PoseStack poseStack, float partialTicks, boolean isSecond, boolean isMirror) {
        Minecraft mc = Minecraft.getInstance();
        double time = (double) mc.level.getDayTime() + partialTicks;
        // 9 days
        double progress = (time % 216000.0) / 216000.0;

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, isSecond ? SPIRIT_MOON_ATLAS : MOON_LOCATION);

        poseStack.pushPose();

        // The same rotation as in LevelRenderer.renderSky, which LevelRendererMixin's pose doesn't have yet
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(partialTicks) * 360.0f));

        // Turned 180 degrees from vanilla's
        poseStack.mulPose(Axis.YP.rotationDegrees(180));

        if (isSecond) {
            // Midnight of the ninth night
            double alignmentPoint = 210000.0 / 216000.0;
            double orbitAngle = (progress - alignmentPoint) * 360.0;
            double rad = Math.toRadians(orbitAngle);

            float radius = 25.0f;
            // Moves the orbit through (0,0) at angle 0
            float xOffset = (float) (Math.cos(rad) * radius - radius);
            float zOffset = (float) (Math.sin(rad) * radius);
            poseStack.translate(xOffset, 0, zOffset);

            RenderSystem.setShaderColor(0.4f, 1.0f, 0.9f, MOON_ALPHA);
        } else {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, MOON_ALPHA);
        }

        Matrix4f matrix = poseStack.last().pose();
        BufferBuilder bufferBuilder = Tesselator.getInstance().getBuilder();

        // Same UVs as vanilla's 4x2 moon texture
        int phase = mc.level.getMoonPhase();
        int column = phase % 4;
        int row = phase / 4 % 2;
        float u1 = (float) column / 4.0f;
        float v1 = (float) row / 2.0f;
        float u2 = (float) (column + 1) / 4.0f;
        float v2 = (float) (row + 1) / 2.0f;

        // The sun is at 100 and the moon at -100
        float yPos = isMirror ? 100.0f : -100.0f;

        bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        if (isMirror) {
            // Reversed, to be visible from below
            bufferBuilder.vertex(matrix, -MOON_SIZE, yPos, -MOON_SIZE).uv(u1, v1).endVertex();
            bufferBuilder.vertex(matrix, MOON_SIZE, yPos, -MOON_SIZE).uv(u2, v1).endVertex();
            bufferBuilder.vertex(matrix, MOON_SIZE, yPos, MOON_SIZE).uv(u2, v2).endVertex();
            bufferBuilder.vertex(matrix, -MOON_SIZE, yPos, MOON_SIZE).uv(u1, v2).endVertex();
        } else {
            // Vanilla's order
            bufferBuilder.vertex(matrix, -MOON_SIZE, yPos, MOON_SIZE).uv(u1, v2).endVertex();
            bufferBuilder.vertex(matrix, MOON_SIZE, yPos, MOON_SIZE).uv(u2, v2).endVertex();
            bufferBuilder.vertex(matrix, MOON_SIZE, yPos, -MOON_SIZE).uv(u2, v1).endVertex();
            bufferBuilder.vertex(matrix, -MOON_SIZE, yPos, -MOON_SIZE).uv(u1, v1).endVertex();
        }

        BufferUploader.drawWithShader(bufferBuilder.end());
        poseStack.popPose();
    }
}
