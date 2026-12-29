package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Draws the fuel floating above the pillar. */
@SuppressWarnings("null")
public class RunicPillarRenderer implements BlockEntityRenderer<RunicPillarBlockEntity> {
    /** Above the lower half. */
    private static final double HEIGHT = 2.3;
    private static final float SCALE = 0.5f;

    public RunicPillarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(RunicPillarBlockEntity pillar, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        ItemStack fuel = pillar.fuel();
        Level level = pillar.getLevel();
        if (fuel.isEmpty() || level == null) {
            return;
        }
        float time = level.getGameTime() + partialTick;
        pose.pushPose();
        pose.translate(0.5, HEIGHT + Math.sin(time / 12.0) * 0.06, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.0f % 360));
        pose.scale(SCALE, SCALE, SCALE);
        // The light of the air around it
        int light = LevelRenderer.getLightColor(level, pillar.getBlockPos().above(2));
        Minecraft.getInstance().getItemRenderer().renderStatic(fuel, ItemDisplayContext.GROUND, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, level, (int) pillar.getBlockPos().asLong());
        pose.popPose();
    }
}
