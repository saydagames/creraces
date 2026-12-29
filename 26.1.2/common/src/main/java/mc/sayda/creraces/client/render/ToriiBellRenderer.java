package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.bell.BellModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BellRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Vanilla's bell with our textures. */
public class ToriiBellRenderer
        implements BlockEntityRenderer<BellBlockEntity, ToriiBellRenderer.ToriiBellRenderState> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("creraces", "textures/entity/bell/torii_bell.png");
    private static final Identifier WEATHERED_TEXTURE =
            Identifier.fromNamespaceAndPath("creraces", "textures/entity/bell/weathered_torii_bell.png");
    private final BellModel model;

    public ToriiBellRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new BellModel(context.bakeLayer(ModelLayers.BELL));
    }

    @Override
    public ToriiBellRenderState createRenderState() {
        return new ToriiBellRenderState();
    }

    @Override
    public void extractRenderState(BellBlockEntity bell, ToriiBellRenderState state, float partialTicks,
            Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(bell, state, partialTicks, cameraPosition, breakProgress);
        state.ticks = bell.ticks + partialTicks;
        state.shakeDirection = bell.shaking ? bell.clickDirection : null;
        state.weathered = bell.getBlockState().is(ModBlocks.WEATHERED_TORII_BELL.get());
    }

    @Override
    public void submit(ToriiBellRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        collector.submitModel(model, new BellModel.State(state.ticks, state.shakeDirection), poseStack,
                RenderTypes.entitySolid(state.weathered ? WEATHERED_TEXTURE : TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, 0, state.breakProgress);
    }

    public static class ToriiBellRenderState extends BellRenderState {
        boolean weathered;
    }
}
