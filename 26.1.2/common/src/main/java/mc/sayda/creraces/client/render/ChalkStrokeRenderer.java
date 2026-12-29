package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Draws chalk lines flat on the floor, with their candles. */
@SuppressWarnings("null")
public class ChalkStrokeRenderer extends EntityRenderer<ChalkStrokeEntity, ChalkStrokeRenderer.ChalkStrokeRenderState> {
    public static final Identifier TEXTURE = CreRaces.id("textures/entity/chalk_stroke.png");
    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private static final float HALF_WIDTH = 0.05f;
    // In blocks
    private static final float TEXTURE_LENGTH = 0.4f;
    // Avoids z-fighting with the floor
    private static final float LIFT = 0.01f;

    private final BlockModelResolver blockModels;

    public ChalkStrokeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
        blockModels = context.getBlockModelResolver();
    }

    @Override
    public ChalkStrokeRenderState createRenderState() {
        return new ChalkStrokeRenderState();
    }

    @Override
    public void extractRenderState(ChalkStrokeEntity entity, ChalkStrokeRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.points = entity.points();
        state.color = entity.color();
        state.candles.clear();
        for (ChalkStrokeEntity.LineCandle candle : entity.candles()) {
            BlockState block = candle.candleBlock().defaultBlockState().setValue(CandleBlock.CANDLES, 1)
                    .setValue(CandleBlock.LIT, candle.lit());
            BlockModelRenderState model = new BlockModelRenderState();
            blockModels.update(model, block, BLOCK_DISPLAY_CONTEXT);
            state.candles.add(new Candle(candle.at(), model));
        }
    }

    @Override
    public void submit(ChalkStrokeRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE),
                (pose, consumer) -> drawLine(pose, consumer, state.points, 0, state.lightCoords, state.color));
        for (Candle candle : state.candles) {
            poseStack.pushPose();
            // The candle model is in the middle of its block
            poseStack.translate(candle.at().x() - 0.5, 0, candle.at().y() - 0.5);
            candle.model().submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY,
                    state.outlineColor);
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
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
        consumer.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }

    public static class ChalkStrokeRenderState extends EntityRenderState {
        List<Spell.Point> points = List.of();
        int color;
        final List<Candle> candles = new ArrayList<>();
    }

    private record Candle(Spell.Point at, BlockModelRenderState model) {
    }
}
