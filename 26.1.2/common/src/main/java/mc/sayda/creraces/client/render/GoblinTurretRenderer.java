package mc.sayda.creraces.client.render;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.model.GoblinTurretModel;
import mc.sayda.creraces.entity.GoblinTurretEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

/** Draws Goblin turrets. Some have a second texture for aiming. */
public class GoblinTurretRenderer
        extends MobRenderer<GoblinTurretEntity, GoblinTurretRenderer.TurretRenderState, GoblinTurretModel> {
    private final Identifier texture;
    @Nullable
    private final Identifier aimingTexture;

    public GoblinTurretRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String texture) {
        this(context, layer, texture, null);
    }

    public GoblinTurretRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String texture,
            @Nullable String aimingTexture) {
        super(context, new GoblinTurretModel(context.bakeLayer(layer)), 0.4f);
        this.texture = CreRaces.id("textures/entities/" + texture + ".png");
        this.aimingTexture = aimingTexture == null ? null : CreRaces.id("textures/entities/" + aimingTexture + ".png");
    }

    @Override
    public TurretRenderState createRenderState() {
        return new TurretRenderState();
    }

    @Override
    public void extractRenderState(GoblinTurretEntity turret, TurretRenderState state, float partialTicks) {
        super.extractRenderState(turret, state, partialTicks);
        state.aiming = turret.isAiming();
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return aimingTexture != null && state.aiming ? aimingTexture : texture;
    }

    public static class TurretRenderState extends LivingEntityRenderState {
        boolean aiming;
    }
}
