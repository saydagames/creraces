package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.Possession;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Riders can't steer a possessed mob. Lists every class that overrides Mob's controlling passenger. */
@Mixin({ Mob.class, AbstractHorse.class, Camel.class, Llama.class, Pig.class, Ravager.class, Strider.class })
public abstract class PossessionControlMixin {
    @Inject(method = "getControllingPassenger()Lnet/minecraft/world/entity/LivingEntity;", at = @At("HEAD"),
            cancellable = true)
    private void creraces$ridersDontSteer(CallbackInfoReturnable<LivingEntity> cir) {
        if (Possession.isPossessed((LivingEntity) (Object) this)) {
            cir.setReturnValue(null);
        }
    }
}
