package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.Possession;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Riders can't steer a possessed mob. Lists every class that overrides Mob's controlling passenger. */
@Mixin({ Mob.class, AbstractHorse.class, AbstractNautilus.class, HappyGhast.class, Pig.class, Strider.class })
public abstract class PossessionControlMixin {
    @Inject(method = "getControllingPassenger()Lnet/minecraft/world/entity/LivingEntity;", at = @At("HEAD"),
            cancellable = true)
    private void creraces$ridersDontSteer(CallbackInfoReturnable<LivingEntity> cir) {
        if (Possession.isPossessed((LivingEntity) (Object) this)) {
            cir.setReturnValue(null);
        }
    }
}
