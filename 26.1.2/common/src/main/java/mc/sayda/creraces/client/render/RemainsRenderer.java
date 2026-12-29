package mc.sayda.creraces.client.render;

import mc.sayda.creraces.client.model.RemainsModel;
import mc.sayda.creraces.entity.RemainsEntity;
import mc.sayda.creraces.entity.UndeadRemainsEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class RemainsRenderer extends MobRenderer<RemainsEntity, RemainsRenderer.RemainsRenderState, RemainsModel> {
    private static final Identifier NORMAL_TEXTURE =
            Identifier.fromNamespaceAndPath("creraces", "textures/entities/remains.png");
    private static final Identifier UNDEAD_TEXTURE =
            Identifier.fromNamespaceAndPath("creraces", "textures/entities/remains_undead.png");

    public RemainsRenderer(EntityRendererProvider.Context context) {
        super(context, new RemainsModel(context.bakeLayer(RemainsModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    public RemainsRenderState createRenderState() {
        return new RemainsRenderState();
    }

    @Override
    public void extractRenderState(RemainsEntity remains, RemainsRenderState state, float partialTicks) {
        super.extractRenderState(remains, state, partialTicks);
        state.undead = remains instanceof UndeadRemainsEntity;
    }

    @Override
    public Identifier getTextureLocation(RemainsRenderState state) {
        return state.undead ? UNDEAD_TEXTURE : NORMAL_TEXTURE;
    }

    public static class RemainsRenderState extends LivingEntityRenderState {
        boolean undead;
    }
}
