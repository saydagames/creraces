package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.MoonPhase;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.joml.Vector4fc;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Function;

/**
 * Draws the spirit realm's moons and the overworld's spirit moon. Built with each SkyRenderer (see
 * SkyRendererMixin), because the moon textures are on the celestials atlas.
 */
public final class SpiritMoons implements AutoCloseable {
    private static final float SIZE = 20.0F;
    private static final float HEIGHT = 100.0F;
    private static final float ALPHA = 0.5F;
    private static final Vector4fc MOON_COLOR = new Vector4f(1.0F, 1.0F, 1.0F, ALPHA);
    private static final Vector4fc SPIRIT_MOON_COLOR = new Vector4f(0.4F, 1.0F, 0.9F, ALPHA);
    // 9 days, lined up at midnight of the ninth night
    private static final double ORBIT_TICKS = 216000.0;
    private static final double ALIGNED_AT = 210000.0;
    private static final float ORBIT_RADIUS = 25.0F;

    private final TextureAtlas atlas;
    private final GpuBuffer moonPhases;
    private final GpuBuffer spiritMoonPhases;
    private final RenderSystem.AutoStorageIndexBuffer quadIndices =
            RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);

    public SpiritMoons(TextureAtlas atlas) {
        this.atlas = atlas;
        this.moonPhases = buildPhases(atlas, "Spirit realm moon phases",
                phase -> Identifier.withDefaultNamespace("moon/" + phase.getSerializedName()));
        this.spiritMoonPhases = buildPhases(atlas, "Spirit moon phases",
                phase -> CreRaces.id("spirit_moon/" + phase.getSerializedName()));
    }

    public static boolean viewerInSpiritRealm() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
                && DataUtils.getVariables(minecraft.player).map(vars -> vars.isInSpiritRealm()).orElse(false);
    }

    /** The spirit realm's moon and the spirit moon around it. */
    public void drawPair(PoseStack poseStack, MoonPhase phase) {
        Minecraft minecraft = Minecraft.getInstance();
        double time = minecraft.level.getOverworldClockTime()
                + (double) minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double angle = Math.toRadians((time % ORBIT_TICKS - ALIGNED_AT) / ORBIT_TICKS * 360.0);

        draw(moonPhases, poseStack, phase, MOON_COLOR);
        poseStack.pushPose();
        // Moves the pivot aside so the spirit moon covers the moon at angle 0
        poseStack.translate(Math.cos(angle) * ORBIT_RADIUS - ORBIT_RADIUS, 0.0, Math.sin(angle) * ORBIT_RADIUS);
        draw(spiritMoonPhases, poseStack, phase, SPIRIT_MOON_COLOR);
        poseStack.popPose();
    }

    /** Drawn where vanilla's moon would be, fading with rain. */
    public void drawSpiritMoon(PoseStack poseStack, MoonPhase phase, float rainBrightness) {
        draw(spiritMoonPhases, poseStack, phase, new Vector4f(1.0F, 1.0F, 1.0F, rainBrightness));
    }

    @Override
    public void close() {
        moonPhases.close();
        spiritMoonPhases.close();
    }

    /** One quad per phase, like vanilla. */
    private static GpuBuffer buildPhases(TextureAtlas atlas, String name, Function<MoonPhase, Identifier> spriteFor) {
        MoonPhase[] phases = MoonPhase.values();
        VertexFormat format = DefaultVertexFormat.POSITION_TEX;
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(phases.length * 4 * format.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, format);
            for (MoonPhase phase : phases) {
                TextureAtlasSprite sprite = atlas.getSprite(spriteFor.apply(phase));
                builder.addVertex(-1.0F, 0.0F, -1.0F).setUv(sprite.getU1(), sprite.getV1());
                builder.addVertex(1.0F, 0.0F, -1.0F).setUv(sprite.getU0(), sprite.getV1());
                builder.addVertex(1.0F, 0.0F, 1.0F).setUv(sprite.getU0(), sprite.getV0());
                builder.addVertex(-1.0F, 0.0F, 1.0F).setUv(sprite.getU1(), sprite.getV0());
            }
            try (MeshData mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> name, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
            }
        }
    }

    private void draw(GpuBuffer phases, PoseStack poseStack, MoonPhase phase, Vector4fc color) {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.mul(poseStack.last().pose());
        modelView.translate(0.0F, HEIGHT, 0.0F);
        modelView.scale(SIZE, 1.0F, SIZE);
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(modelView, color, new Vector3f(), new Matrix4f());
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        GpuBuffer indices = quadIndices.getBuffer(6);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Spirit moon",
                target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(),
                OptionalDouble.empty())) {
            pass.setPipeline(RenderPipelines.CELESTIAL);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.bindTexture("Sampler0", atlas.getTextureView(), atlas.getSampler());
            pass.setVertexBuffer(0, phases);
            pass.setIndexBuffer(indices, quadIndices.type());
            pass.drawIndexed(phase.index() * 4, 0, 6, 1);
        }
        modelView.popMatrix();
    }
}
