package mc.sayda.creraces.compat.jei;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.joml.Matrix3x2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Draws a runic structure for JEI, tilted towards the viewer and turned around its middle. */
public class StructurePictureRenderer extends PictureInPictureRenderer<StructurePictureRenderer.State> {
    // Vanilla's seed for single blocks, for a fixed variant
    private static final long MODEL_SEED = 42L;

    private final QuadInstance quad = new QuadInstance();
    private final List<BlockStateModelPart> parts = new ArrayList<>();
    private final RandomSource random = RandomSource.create();

    public StructurePictureRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }

    /**
     * The blocks by position, the tilt and turn in degrees, the corners in the GUI and the scale in
     * pixels per block.
     */
    public record State(Map<BlockPos, BlockState> blocks, float tilt, float turn, int x0, int y0, int x1, int y1,
            float scale, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds)
            implements PictureInPictureRenderState {
        public State(Map<BlockPos, BlockState> blocks, float tilt, float turn, int x0, int y0, int x1, int y1,
                float scale, Matrix3x2f pose) {
            this(blocks, tilt, turn, x0, y0, x1, y1, scale, pose, null,
                    new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformMaxBounds(pose));
        }
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack poseStack) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        BoundingBox box = BoundingBox.encapsulatingPositions(state.blocks().keySet()).orElseThrow();
        // Half a turn to get it upright, then the tilt
        poseStack.mulPose(Axis.XP.rotationDegrees(180 + state.tilt()));
        poseStack.mulPose(Axis.YP.rotationDegrees(state.turn()));
        poseStack.translate(-(box.minX() + box.getXSpan() / 2f), -(box.minY() + box.getYSpan() / 2f),
                -(box.minZ() + box.getZSpan() / 2f));

        BlockStateModelSet models = minecraft.getModelManager().getBlockStateModelSet();
        quad.setLightCoords(LightCoordsUtil.FULL_BRIGHT);
        quad.setOverlayCoords(OverlayTexture.NO_OVERLAY);
        state.blocks().forEach((pos, block) -> {
            poseStack.pushPose();
            poseStack.translate(pos.getX(), pos.getY(), pos.getZ());
            List<BlockTintSource> tints = minecraft.getBlockColors().getTintSources(block);
            random.setSeed(MODEL_SEED);
            models.get(block).collectParts(random, parts);
            for (BlockStateModelPart part : parts) {
                for (Direction side : Direction.values()) {
                    drawQuads(poseStack, part.getQuads(side), block, tints);
                }
                drawQuads(poseStack, part.getQuads(null), block, tints);
            }
            parts.clear();
            poseStack.popPose();
        });
    }

    private void drawQuads(PoseStack poseStack, List<BakedQuad> quads, BlockState block, List<BlockTintSource> tints) {
        for (BakedQuad baked : quads) {
            int tintIndex = baked.materialInfo().tintIndex();
            quad.setColor(tintIndex >= 0 && tintIndex < tints.size() ? tints.get(tintIndex).color(block) : -1);
            bufferSource.getBuffer(baked.materialInfo().itemRenderType()).putBakedQuad(poseStack.last(), baked, quad);
        }
    }

    // Turn around the middle of the picture.
    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "runic structure";
    }
}
