package mc.sayda.creraces.client.render;

import mc.sayda.creraces.client.model.TrollPillarModel;
import mc.sayda.creraces.entity.TrollPillarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class TrollPillarRenderer extends MobRenderer<TrollPillarEntity, LivingEntityRenderState, TrollPillarModel> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("creraces",
            "textures/entities/black_stone_bricks.png");

    public TrollPillarRenderer(EntityRendererProvider.Context context) {
        super(context,
                new TrollPillarModel(context.bakeLayer(TrollPillarModel.LAYER_LOCATION)),
                0.5f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
