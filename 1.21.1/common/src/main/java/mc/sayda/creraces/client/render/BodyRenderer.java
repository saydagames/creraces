package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.entity.PoseStandIn;
import mc.sayda.creraces.mixin.LivingEntitySwimAccessor;
import mc.sayda.creraces.mixin.WalkAnimationStateAccessor;
import mc.sayda.twilight_lib.api.addon.AddonTintOverride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Draws a body as its owner, without armour or held items, since a body has none. The owner's own
 * renderer does the drawing, so skin and Twilight Lib addons match, with everything about how the
 * body moves lent to the owner for that one draw: facing, leg swing, pose, swimming lean and hurt
 * flash. The addons take the body's own tints, which the server works out from its own states. The
 * body's own Pehkui scale sizes it. A body whose owner this client can't see is drawn
 * as a plain player model in the owner's skin.
 */
@SuppressWarnings("null")
public class BodyRenderer extends LivingEntityRenderer<BodyEntity, PlayerModel<BodyEntity>> {

    public BodyRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public void render(BodyEntity body, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int light) {
        Player owner = body.owner();
        if (owner == null) {
            super.render(body, yaw, partialTick, poseStack, buffers, light);
            return;
        }
        EntityRenderer<? super Player> renderer = this.entityRenderDispatcher.getRenderer(owner);
        Motion own = Motion.of(owner);
        Gear gear = Gear.takeFrom(owner);
        Motion.of(body).applyTo(owner);
        PoseStandIn.set(owner, body.getPose());
        try {
            AddonTintOverride.render(body.addonTints(),
                    () -> renderer.render(owner, yaw, partialTick, poseStack, buffers, light));
        } finally {
            PoseStandIn.clear();
            own.applyTo(owner);
            gear.giveBack(owner);
        }
    }

    /** Crouching lowers a player's model, so the owner's renderer is asked, in the body's pose. */
    @Override
    public Vec3 getRenderOffset(BodyEntity body, float partialTick) {
        Player owner = body.owner();
        if (owner == null) {
            return super.getRenderOffset(body, partialTick);
        }
        PoseStandIn.set(owner, body.getPose());
        try {
            return this.entityRenderDispatcher.getRenderer(owner).getRenderOffset(owner, partialTick);
        } finally {
            PoseStandIn.clear();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BodyEntity body) {
        UUID owner = body.getOwnerUUID();
        if (owner == null) {
            return DefaultPlayerSkin.getDefaultTexture();
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection != null ? connection.getPlayerInfo(owner) : null;
        return info != null ? info.getSkin().texture() : DefaultPlayerSkin.get(owner).texture();
    }

    /** How an entity is moving, as far as its renderer reads it, so a body's can be lent to its owner. */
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

    /** What the owner wears and holds, set aside for the moment a body is drawn. */
    private record Gear(ItemStack[] armor, ItemStack mainHand, ItemStack offhand) {
        static Gear takeFrom(Player owner) {
            Inventory inventory = owner.getInventory();
            ItemStack[] armor = new ItemStack[inventory.armor.size()];
            for (int i = 0; i < armor.length; i++) {
                armor[i] = inventory.armor.get(i);
                inventory.armor.set(i, ItemStack.EMPTY);
            }
            ItemStack mainHand = inventory.items.get(inventory.selected);
            inventory.items.set(inventory.selected, ItemStack.EMPTY);
            ItemStack offhand = inventory.offhand.get(0);
            inventory.offhand.set(0, ItemStack.EMPTY);
            return new Gear(armor, mainHand, offhand);
        }

        void giveBack(Player owner) {
            Inventory inventory = owner.getInventory();
            for (int i = 0; i < armor.length; i++) {
                inventory.armor.set(i, armor[i]);
            }
            inventory.items.set(inventory.selected, mainHand);
            inventory.offhand.set(0, offhand);
        }
    }
}
