package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.block.entity.EssenceVortexBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class EssenceVortexRenderer
        implements BlockEntityRenderer<EssenceVortexBlockEntity, EssenceVortexRenderer.VortexRenderState> {

    private static final SpriteId SPRITE = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
            Identifier.fromNamespaceAndPath("creraces", "block/essence_vortex"));

    private final SpriteGetter sprites;

    public EssenceVortexRenderer(BlockEntityRendererProvider.Context ctx) {
        this.sprites = ctx.sprites();
    }

    @Override
    public VortexRenderState createRenderState() {
        return new VortexRenderState();
    }

    @Override
    public void extractRenderState(EssenceVortexBlockEntity entity, VortexRenderState state, float partialTicks,
            Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, cameraPosition, breakProgress);
        state.color = ARGB.opaque(entity.getEssenceType().getColor());
    }

    @Override
    public void submit(VortexRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        TextureAtlasSprite sprite = sprites.get(SPRITE);
        int color = state.color;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(camera.orientation);
        // Emissive and without culling
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(TextureAtlas.LOCATION_BLOCKS),
                (pose, consumer) -> {
                    addVertex(consumer, pose, -0.5f, -0.5f, color, sprite.getU0(), sprite.getV1());
                    addVertex(consumer, pose, 0.5f, -0.5f, color, sprite.getU1(), sprite.getV1());
                    addVertex(consumer, pose, 0.5f, 0.5f, color, sprite.getU1(), sprite.getV0());
                    addVertex(consumer, pose, -0.5f, 0.5f, color, sprite.getU0(), sprite.getV0());
                });
        poseStack.popPose();
    }

    private static void addVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, int color,
            float u, float v) {
        consumer.addVertex(pose, x, y, 0f)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                // Not transformed by the pose: with a normal of (0,1,0) the billboard is fully lit from every angle
                .setNormal(0f, 1f, 0f);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    public static class VortexRenderState extends BlockEntityRenderState {
        int color;
    }
}
