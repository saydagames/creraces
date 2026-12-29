package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Draws chalk lines flat on the floor, with their candles. */
@SuppressWarnings("null")
public class ChalkStrokeRenderer extends EntityRenderer<ChalkStrokeEntity> {
    public static final ResourceLocation TEXTURE = CreRaces.id("textures/entity/chalk_stroke.png");
    private static final float HALF_WIDTH = 0.05f;
    // In blocks
    private static final float TEXTURE_LENGTH = 0.4f;
    // Avoids z-fighting with the floor
    private static final float LIFT = 0.01f;

    private final BlockRenderDispatcher blocks;

    public ChalkStrokeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(ChalkStrokeEntity entity, float yaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        drawLine(poseStack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), entity.points(), 0, light,
                entity.color());
        for (ChalkStrokeEntity.LineCandle candle : entity.candles()) {
            BlockState state = candle.candleBlock().defaultBlockState().setValue(CandleBlock.CANDLES, 1)
                    .setValue(CandleBlock.LIT, candle.lit());
            poseStack.pushPose();
            // The candle model is in the middle of its block
            poseStack.translate(candle.at().x() - 0.5, 0, candle.at().y() - 0.5);
            blocks.renderSingleBlock(state, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ChalkStrokeEntity entity) {
        return TEXTURE;
    }

    /** {@code points} are (x, z) and {@code color} is ARGB. */
    public static void drawLine(PoseStack.Pose pose, VertexConsumer consumer, List<Spell.Point> points,
            float y, int light,
            int color) {
        float floor = y + LIFT;
        float v = 0;
        for (int i = 1; i < points.size(); i++) {
            Spell.Point from = points.get(i - 1);
            Spell.Point to = points.get(i);
            float dx = to.x() - from.x();
            float dz = to.y() - from.y();
            float length = (float) Math.sqrt(dx * dx + dz * dz);
            if (length < 1e-4f) {
                continue;
            }
            float alongX = dx / length * HALF_WIDTH;
            float alongZ = dz / length * HALF_WIDTH;
            // Half a width longer on both ends, to fill the corners
            float startX = from.x() - alongX;
            float startZ = from.y() - alongZ;
            float endX = to.x() + alongX;
            float endZ = to.y() + alongZ;
            float vEnd = v + (length + 2 * HALF_WIDTH) / TEXTURE_LENGTH;
            vertex(consumer, pose, startX - alongZ, floor, startZ + alongX, 0, v, light, color);
            vertex(consumer, pose, startX + alongZ, floor, startZ - alongX, 1, v, light, color);
            vertex(consumer, pose, endX + alongZ, floor, endZ - alongX, 1, vEnd, light, color);
            vertex(consumer, pose, endX - alongZ, floor, endZ + alongX, 0, vEnd, light, color);
            v = vEnd;
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z,
            float u, float v,
            int light, int color) {
        consumer.vertex(pose.pose(), x, y, z)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(pose.normal(), 0.0f, 1.0f, 0.0f)
                .endVertex();
    }
}
