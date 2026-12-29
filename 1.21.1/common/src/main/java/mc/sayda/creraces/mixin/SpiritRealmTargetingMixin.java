package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.SpiritRealmBarrier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// See SpiritRealmBarrier
@Mixin(LivingEntity.class)
public abstract class SpiritRealmTargetingMixin {

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$notAcrossTheRealm(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (SpiritRealmBarrier.apart((LivingEntity) (Object) this, target)) {
            cir.setReturnValue(false);
        }
    }
}
