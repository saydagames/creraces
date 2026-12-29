package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.client.PossessionClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Turns the view with the spirit's mouse while possessing something. */
@Mixin(Camera.class)
public abstract class CameraPossessionMixin {
    @WrapOperation(method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float creraces$spiritYaw(Entity camera, float partialTick, Operation<Float> original) {
        Float yaw = PossessionClient.viewYRot(camera, partialTick);
        return yaw != null ? yaw : original.call(camera, partialTick);
    }

    @WrapOperation(method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float creraces$spiritPitch(Entity camera, float partialTick, Operation<Float> original) {
        Float pitch = PossessionClient.viewXRot(camera, partialTick);
        return pitch != null ? pitch : original.call(camera, partialTick);
    }
}
