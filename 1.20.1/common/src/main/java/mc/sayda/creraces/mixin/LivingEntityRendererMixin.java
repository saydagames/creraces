package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.block.scaled.PehkuiSlots;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.PossessionClient;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void creraces$rendering(LivingEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (ModMobEffects.isInvisible(entity) || PossessionClient.hidden(entity)) {
            ci.cancel();
            return;
        }

        // Only visible from inside the spirit realm
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null || ((IPlayerVariables) viewer).isInSpiritRealm())
            return;

        boolean targetInSpirit = entity instanceof IPlayerVariables vars
                ? vars.isInSpiritRealm()
                : entity.getTags().contains("creraces:spirit");
        if (targetInSpirit) {
            ci.cancel();
        }
    }

    /**
     * Vanilla moves sleepers towards the foot of the bed by their eye height, which already
     * includes their size. Pehkui then scales it again, so divide by that.
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getEyeHeight(Lnet/minecraft/world/entity/Pose;)F"))
    private float creraces$lieInLargeBed(LivingEntity entity, Pose pose, Operation<Float> original) {
        float eyeHeight = original.call(entity, pose);
        boolean inLargeBed = SlotView.PEHKUI && entity.getSleepingPos()
                .map(bed -> entity.level().getBlockState(bed).is(ModBlocks.LARGE_BLOCK.get())).orElse(false);
        float drawn = inLargeBed ? PehkuiSlots.drawnWidth(entity) : 1.0F;
        // Vanilla uses the eye height minus 0.1
        return drawn > 0.0F ? (eyeHeight - 0.1F) / drawn + 0.1F : eyeHeight;
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$hideNameTag(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ModMobEffects.isInvisible(entity)) {
            cir.setReturnValue(false);
        }
    }
}
