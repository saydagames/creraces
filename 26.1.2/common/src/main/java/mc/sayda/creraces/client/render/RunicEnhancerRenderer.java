package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mc.sayda.creraces.block.entity.RunicEnhancerBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Draws the item circling the foot of the pillar. */
@SuppressWarnings("null")
public class RunicEnhancerRenderer
        implements BlockEntityRenderer<RunicEnhancerBlockEntity, RunicEnhancerRenderer.EnhancerRenderState> {
    /** Above the enhancer's base. */
    private static final double HEIGHT = 1.35;
    /** Distance from the pillar's middle. */
    private static final double RADIUS = 0.6;
    private static final float SCALE = 0.4f;

    private final ItemModelResolver itemModelResolver;

    public RunicEnhancerRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public EnhancerRenderState createRenderState() {
        return new EnhancerRenderState();
    }

    @Override
    public void extractRenderState(RunicEnhancerBlockEntity enhancer, EnhancerRenderState state, float partialTicks,
            Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(enhancer, state, partialTicks, cameraPosition, breakProgress);
        Level level = enhancer.getLevel();
        state.held.clear();
        if (level == null) {
            return;
        }
        itemModelResolver.updateForTopItem(state.held, enhancer.held(), ItemDisplayContext.GROUND, level, null,
                (int) enhancer.getBlockPos().asLong());
        state.time = level.getGameTime() + partialTicks;
        // The light of the air around it
        state.heldLight = LevelRenderer.getLightCoords(level, enhancer.getBlockPos().above());
    }

    @Override
    public void submit(EnhancerRenderState state, PoseStack pose, SubmitNodeCollector collector,
            CameraRenderState camera) {
        if (state.held.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, HEIGHT + Math.sin(state.time / 10.0) * 0.05, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(state.time * 1.5f % 360));
        pose.translate(RADIUS, 0, 0);
        pose.scale(SCALE, SCALE, SCALE);
        state.held.submit(pose, collector, state.heldLight, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    public static class EnhancerRenderState extends BlockEntityRenderState {
        final ItemStackRenderState held = new ItemStackRenderState();
        float time;
        int heldLight;
    }
}
