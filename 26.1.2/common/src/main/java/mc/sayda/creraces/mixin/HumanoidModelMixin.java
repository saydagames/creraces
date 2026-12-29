package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.render.AnimationHandler;
import mc.sayda.creraces.client.render.PlayerRenderStates;
import mc.sayda.creraces.item.UmbrellaItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Unique
    private static final float CRERACES_UMBRELLA_ARM_PITCH = -2.6F;
    @Unique
    private static final float CRERACES_UMBRELLA_ARM_INWARD = 0.3F;

    /** Holds both arms forward while casting a beam. */
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void creraces$setupBeamPose(HumanoidRenderState state, CallbackInfo ci) {
        Player player = PlayerRenderStates.playerOf(state);
        if (player != null && AnimationHandler.isCastingBeam(player.getUUID())) {
            HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
            // 0 hangs down, -PI/2 points forward
            float pitch = state.xRot * ((float) Math.PI / 180F);

            model.rightArm.xRot = -1.57F + pitch;
            model.rightArm.yRot = -0.1F;

            model.leftArm.xRot = -1.57F + pitch;
            model.leftArm.yRot = 0.1F;
        }
    }

    /** Raises an arm that holds an umbrella. The umbrella's third-person display only stands upright at this angle. */
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void creraces$raiseUmbrella(HumanoidRenderState state, CallbackInfo ci) {
        if (state.hasPose(Pose.SLEEPING) || state.isVisuallySwimming || state.isFallFlying) {
            return;
        }
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (state.rightHandItemStack.getItem() instanceof UmbrellaItem) {
            creraces$raiseUmbrellaArm(model, HumanoidArm.RIGHT);
        }
        if (state.leftHandItemStack.getItem() instanceof UmbrellaItem) {
            creraces$raiseUmbrellaArm(model, HumanoidArm.LEFT);
        }
    }

    @Unique
    private static void creraces$raiseUmbrellaArm(HumanoidModel<?> model, HumanoidArm side) {
        ModelPart arm = side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        // xRot -PI points straight up, a positive yRot turns the left arm inward
        arm.xRot = CRERACES_UMBRELLA_ARM_PITCH;
        arm.yRot = side == HumanoidArm.RIGHT ? -CRERACES_UMBRELLA_ARM_INWARD : CRERACES_UMBRELLA_ARM_INWARD;
        arm.zRot = 0;
    }
}
