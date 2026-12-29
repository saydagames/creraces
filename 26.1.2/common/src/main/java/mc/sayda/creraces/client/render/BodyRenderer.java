package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.entity.PoseStandIn;
import mc.sayda.creraces.mixin.LivingEntitySwimAccessor;
import mc.sayda.creraces.mixin.WalkAnimationStateAccessor;
import mc.sayda.twilight_lib.api.addon.AddonTintOverride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * Draws a body with its owner's renderer, without armour and held items. The body's pose and
 * movement are copied to the owner while the state is extracted. Without the owner around it is a
 * plain player model with their skin.
 */
@SuppressWarnings("null")
public class BodyRenderer extends LivingEntityRenderer<BodyEntity, BodyRenderer.BodyRenderState, PlayerModel> {

    public BodyRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public BodyRenderState createRenderState() {
        return new BodyRenderState();
    }

    @Override
    public void extractRenderState(BodyEntity body, BodyRenderState state, float partialTick) {
        super.extractRenderState(body, state, partialTick);
        state.ownerId = body.getOwnerUUID();
        state.owner = null;
        Player owner = body.owner();
        if (owner == null) {
            return;
        }
        Motion own = Motion.of(owner);
        Gear gear = Gear.takeFrom(owner);
        Motion.of(body).applyTo(owner);
        PoseStandIn.set(owner, body.getPose());
        try {
            AddonTintOverride.render(body.addonTints(), () -> state.owner = OwnerDraw.extract(
                    this.entityRenderDispatcher.getRenderer(owner), owner, partialTick, state));
        } finally {
            PoseStandIn.clear();
            own.applyTo(owner);
            gear.giveBack(owner);
        }
    }

    @Override
    public void submit(BodyRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        if (state.owner != null) {
            state.owner.submit(poseStack, collector, camera);
        } else {
            super.submit(state, poseStack, collector, camera);
        }
    }

    /** From the owner's renderer, since crouching moves the model. */
    @Override
    public Vec3 getRenderOffset(BodyRenderState state) {
        return state.owner != null ? state.owner.renderOffset() : super.getRenderOffset(state);
    }

    @Override
    public Identifier getTextureLocation(BodyRenderState state) {
        UUID owner = state.ownerId;
        if (owner == null) {
            return DefaultPlayerSkin.getDefaultTexture();
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection != null ? connection.getPlayerInfo(owner) : null;
        return (info != null ? info.getSkin() : DefaultPlayerSkin.get(owner)).body().texturePath();
    }

    public static class BodyRenderState extends AvatarRenderState {
        @Nullable
        UUID ownerId;
        @Nullable
        OwnerDraw<?> owner;
    }

    /** The movement values a renderer reads from an entity. */
    private record Motion(CloneRenderer.Facing facing, float walkSpeedOld, float walkSpeed, float walkPosition,
            float swimAmountO, float swimAmount, float attackAnimO, float attackAnim) {
        static Motion of(LivingEntity entity) {
            WalkAnimationStateAccessor walk = (WalkAnimationStateAccessor) entity.walkAnimation;
            LivingEntitySwimAccessor swim = (LivingEntitySwimAccessor) entity;
            return new Motion(CloneRenderer.Facing.of(entity), walk.creraces$getSpeedOld(), walk.creraces$getSpeed(),
                    walk.creraces$getPosition(), swim.creraces$getSwimAmountO(), swim.creraces$getSwimAmount(),
                    entity.oAttackAnim, entity.attackAnim);
        }

        void applyTo(LivingEntity entity) {
            facing.applyTo(entity);
            WalkAnimationStateAccessor walk = (WalkAnimationStateAccessor) entity.walkAnimation;
            walk.creraces$setSpeedOld(walkSpeedOld);
            walk.creraces$setSpeed(walkSpeed);
            walk.creraces$setPosition(walkPosition);
            LivingEntitySwimAccessor swim = (LivingEntitySwimAccessor) entity;
            swim.creraces$setSwimAmountO(swimAmountO);
            swim.creraces$setSwimAmount(swimAmount);
            entity.oAttackAnim = attackAnimO;
            entity.attackAnim = attackAnim;
        }
    }

    /** The owner's equipment, put aside while the body is extracted. */
    private record Gear(Map<EquipmentSlot, ItemStack> worn) {
        static Gear takeFrom(Player owner) {
            Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = owner.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    worn.put(slot, stack);
                    owner.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            return new Gear(worn);
        }

        void giveBack(Player owner) {
            worn.forEach(owner::setItemSlot);
        }
    }
}
