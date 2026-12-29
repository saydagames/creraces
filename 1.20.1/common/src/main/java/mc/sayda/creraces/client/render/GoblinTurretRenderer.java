package mc.sayda.creraces.client.render;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.model.GoblinTurretModel;
import mc.sayda.creraces.entity.GoblinTurretEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/** Draws Goblin turrets. Some have a second texture for aiming. */
public class GoblinTurretRenderer extends MobRenderer<GoblinTurretEntity, GoblinTurretModel<GoblinTurretEntity>> {
    private final ResourceLocation texture;
    @Nullable
    private final ResourceLocation aimingTexture;

    public GoblinTurretRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String texture) {
        this(context, layer, texture, null);
    }

    public GoblinTurretRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String texture,
            @Nullable String aimingTexture) {
        super(context, new GoblinTurretModel<>(context.bakeLayer(layer)), 0.4f);
        this.texture = CreRaces.id("textures/entities/" + texture + ".png");
        this.aimingTexture = aimingTexture == null ? null : CreRaces.id("textures/entities/" + aimingTexture + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(GoblinTurretEntity entity) {
        return aimingTexture != null && entity.isAiming() ? aimingTexture : texture;
    }
}
