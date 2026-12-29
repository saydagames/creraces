package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mc.sayda.creraces.block.entity.RunicEnhancerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Draws the item circling the foot of the pillar. */
@SuppressWarnings("null")
public class RunicEnhancerRenderer implements BlockEntityRenderer<RunicEnhancerBlockEntity> {
    /** Above the enhancer's base. */
    private static final double HEIGHT = 1.35;
    /** Distance from the pillar's middle. */
    private static final double RADIUS = 0.6;
    private static final float SCALE = 0.4f;

    public RunicEnhancerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(RunicEnhancerBlockEntity enhancer, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        ItemStack held = enhancer.held();
        Level level = enhancer.getLevel();
        if (held.isEmpty() || level == null) {
            return;
        }
        float time = level.getGameTime() + partialTick;
        pose.pushPose();
        pose.translate(0.5, HEIGHT + Math.sin(time / 10.0) * 0.05, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.5f % 360));
        pose.translate(RADIUS, 0, 0);
        pose.scale(SCALE, SCALE, SCALE);
        // The light of the air around it
        int light = LevelRenderer.getLightColor(level, enhancer.getBlockPos().above());
        Minecraft.getInstance().getItemRenderer().renderStatic(held, ItemDisplayContext.GROUND, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, level, (int) enhancer.getBlockPos().asLong());
        pose.popPose();
    }
}
