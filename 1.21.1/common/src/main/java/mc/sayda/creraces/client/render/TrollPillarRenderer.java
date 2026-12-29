package mc.sayda.creraces.client.render;

import mc.sayda.creraces.client.model.TrollPillarModel;
import mc.sayda.creraces.entity.TrollPillarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class TrollPillarRenderer extends MobRenderer<TrollPillarEntity, TrollPillarModel<TrollPillarEntity>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/entities/black_stone_bricks.png");

    public TrollPillarRenderer(EntityRendererProvider.Context context) {
        super(context,
                new TrollPillarModel<>(context.bakeLayer(TrollPillarModel.LAYER_LOCATION)),
                0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(TrollPillarEntity entity) {
        return TEXTURE;
    }
}
