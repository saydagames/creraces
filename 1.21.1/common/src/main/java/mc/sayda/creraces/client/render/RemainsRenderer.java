package mc.sayda.creraces.client.render;

import mc.sayda.creraces.client.model.RemainsModel;
import mc.sayda.creraces.entity.RemainsEntity;
import mc.sayda.creraces.entity.UndeadRemainsEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RemainsRenderer extends MobRenderer<RemainsEntity, RemainsModel<RemainsEntity>> {
    private static final ResourceLocation NORMAL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("creraces", "textures/entities/remains.png");
    private static final ResourceLocation UNDEAD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("creraces", "textures/entities/remains_undead.png");

    public RemainsRenderer(EntityRendererProvider.Context context) {
        super(context, new RemainsModel<>(context.bakeLayer(RemainsModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(RemainsEntity entity) {
        return entity instanceof UndeadRemainsEntity ? UNDEAD_TEXTURE : NORMAL_TEXTURE;
    }
}
