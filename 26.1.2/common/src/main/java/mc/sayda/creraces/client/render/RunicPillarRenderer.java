package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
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

/** Draws the fuel floating above the pillar. */
@SuppressWarnings("null")
public class RunicPillarRenderer
        implements BlockEntityRenderer<RunicPillarBlockEntity, RunicPillarRenderer.PillarRenderState> {
    /** Above the lower half. */
    private static final double HEIGHT = 2.3;
    private static final float SCALE = 0.5f;

    private final ItemModelResolver itemModelResolver;

    public RunicPillarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public PillarRenderState createRenderState() {
        return new PillarRenderState();
    }

    @Override
    public void extractRenderState(RunicPillarBlockEntity pillar, PillarRenderState state, float partialTicks,
            Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pillar, state, partialTicks, cameraPosition, breakProgress);
        Level level = pillar.getLevel();
        state.fuel.clear();
        if (level == null) {
            return;
        }
        itemModelResolver.updateForTopItem(state.fuel, pillar.fuel(), ItemDisplayContext.GROUND, level, null,
                (int) pillar.getBlockPos().asLong());
        state.time = level.getGameTime() + partialTicks;
        // The light of the air around it
        state.fuelLight = LevelRenderer.getLightCoords(level, pillar.getBlockPos().above(2));
    }

    @Override
    public void submit(PillarRenderState state, PoseStack pose, SubmitNodeCollector collector,
            CameraRenderState camera) {
        if (state.fuel.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, HEIGHT + Math.sin(state.time / 12.0) * 0.06, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(state.time * 2.0f % 360));
        pose.scale(SCALE, SCALE, SCALE);
        state.fuel.submit(pose, collector, state.fuelLight, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    public static class PillarRenderState extends BlockEntityRenderState {
        final ItemStackRenderState fuel = new ItemStackRenderState();
        float time;
        int fuelLight;
    }
}
