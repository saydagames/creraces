package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.entity.CloneEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Draws a clone with its owner's renderer, so skin, equipment and addons match. The clone's
 * rotation and hurt flash are copied to the owner while the state is extracted. Without the owner
 * around it is a plain player model.
 */
@SuppressWarnings("null")
public class CloneRenderer extends LivingEntityRenderer<CloneEntity, CloneRenderer.CloneRenderState, PlayerModel> {

    public CloneRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public CloneRenderState createRenderState() {
        return new CloneRenderState();
    }

    @Override
    public void extractRenderState(CloneEntity clone, CloneRenderState state, float partialTick) {
        super.extractRenderState(clone, state, partialTick);
        Player owner = clone.owner();
        state.owner = null;
        if (owner == null) {
            return;
        }
        Facing ownFacing = Facing.of(owner);
        Facing.of(clone).applyTo(owner);
        try {
            state.owner = OwnerDraw.extract(this.entityRenderDispatcher.getRenderer(owner), owner, partialTick, state);
        } finally {
            ownFacing.applyTo(owner);
        }
    }

    @Override
    public void submit(CloneRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        if (state.owner != null) {
            state.owner.submit(poseStack, collector, camera);
        } else {
            super.submit(state, poseStack, collector, camera);
        }
    }

    /** From the owner's renderer, since crouching moves the model. */
    @Override
    public Vec3 getRenderOffset(CloneRenderState state) {
        return state.owner != null ? state.owner.renderOffset() : super.getRenderOffset(state);
    }

    @Override
    public Identifier getTextureLocation(CloneRenderState state) {
        return DefaultPlayerSkin.getDefaultTexture();
    }

    public static class CloneRenderState extends AvatarRenderState {
        @Nullable
        OwnerDraw<?> owner;
    }

    /** Also used by BodyRenderer. */
    record Facing(float yRot, float yRotO, float xRot, float xRotO, float bodyRot, float bodyRotO,
            float headRot, float headRotO, int hurtTime) {
        static Facing of(LivingEntity entity) {
            return new Facing(entity.getYRot(), entity.yRotO, entity.getXRot(), entity.xRotO, entity.yBodyRot,
                    entity.yBodyRotO, entity.yHeadRot, entity.yHeadRotO, entity.hurtTime);
        }

        void applyTo(LivingEntity entity) {
            entity.setYRot(yRot);
            entity.yRotO = yRotO;
            entity.setXRot(xRot);
            entity.xRotO = xRotO;
            entity.yBodyRot = bodyRot;
            entity.yBodyRotO = bodyRotO;
            entity.yHeadRot = headRot;
            entity.yHeadRotO = headRotO;
            entity.hurtTime = hurtTime;
        }
    }
}
