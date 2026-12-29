package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.client.render.AnimationHandler;
import mc.sayda.creraces.item.UmbrellaItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin<T extends LivingEntity> {
    @Unique
    private static final float CRERACES_UMBRELLA_ARM_PITCH = -2.6F;
    @Unique
    private static final float CRERACES_UMBRELLA_ARM_INWARD = 0.3F;

    /** Spreads the player's arms during a gliding dash. */
    @WrapOperation(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getFallFlyingTicks()I"))
    private int creraces$glidePoseArms(LivingEntity entity, Operation<Integer> original) {
        return entity instanceof Player player && AnimationHandler.isGliding(player.getUUID())
                ? AnimationHandler.glideTicks(player.getUUID())
                : original.call(entity);
    }

    /** Holds both arms forward while casting a beam. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void creraces$setupBeamPose(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Player player && AnimationHandler.isCastingBeam(player.getUUID())) {
            HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
            // 0 hangs down, -PI/2 points forward
            float pitch = headPitch * ((float) Math.PI / 180F);

            model.rightArm.xRot = -1.57F + pitch;
            model.rightArm.yRot = -0.1F;

            model.leftArm.xRot = -1.57F + pitch;
            model.leftArm.yRot = 0.1F;
        }
    }

    /** Raises an arm that holds an umbrella. The umbrella's third-person display only stands upright at this angle. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void creraces$raiseUmbrella(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (entity.isSleeping() || entity.isVisuallySwimming() || entity.isFallFlying()) {
            return;
        }
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        HumanoidArm mainArm = entity.getMainArm();
        if (entity.getMainHandItem().getItem() instanceof UmbrellaItem) {
            creraces$raiseUmbrellaArm(model, mainArm);
        }
        if (entity.getOffhandItem().getItem() instanceof UmbrellaItem) {
            creraces$raiseUmbrellaArm(model, mainArm.getOpposite());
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
