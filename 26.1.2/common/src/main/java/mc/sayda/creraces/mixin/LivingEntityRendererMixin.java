package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.scaled.PehkuiSlots;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    /**
     * Vanilla moves sleepers towards the foot of the bed by their eye height, which already
     * includes their size. Pehkui then scales it again, so divide by that.
     */
    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getEyeHeight(Lnet/minecraft/world/entity/Pose;)F"))
    private float creraces$lieInLargeBed(LivingEntity entity, Pose pose, Operation<Float> original) {
        float eyeHeight = original.call(entity, pose);
        boolean inLargeBed = SlotView.PEHKUI && entity.getSleepingPos()
                .map(bed -> entity.level().getBlockState(bed).is(ModBlocks.LARGE_BLOCK.get())).orElse(false);
        float drawn = inLargeBed ? PehkuiSlots.drawnWidth(entity) : 1.0F;
        // Vanilla uses the eye height minus 0.1
        return drawn > 0.0F ? (eyeHeight - 0.1F) / drawn + 0.1F : eyeHeight;
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"),
            cancellable = true)
    private void creraces$hideNameTag(LivingEntity entity, double distanceToCameraSq,
            CallbackInfoReturnable<Boolean> cir) {
        if (ModMobEffects.isInvisible(entity)) {
            cir.setReturnValue(false);
        }
    }
}
