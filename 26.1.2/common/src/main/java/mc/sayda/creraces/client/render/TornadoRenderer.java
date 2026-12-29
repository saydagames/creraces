package mc.sayda.creraces.client.render;

import mc.sayda.creraces.client.model.TornadoModel;
import mc.sayda.creraces.entity.TornadoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

@SuppressWarnings("null")
public class TornadoRenderer extends MobRenderer<TornadoEntity, LivingEntityRenderState, TornadoModel> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("creraces",
            "textures/entities/wind_wall.png");

    public TornadoRenderer(EntityRendererProvider.Context context) {
        super(context, new TornadoModel(context.bakeLayer(TornadoModel.LAYER_LOCATION)), 0.5f);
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
