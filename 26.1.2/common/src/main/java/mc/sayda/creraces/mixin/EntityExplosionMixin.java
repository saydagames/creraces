package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.ExplosionSafety;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Protects an entity from an explosion (see ExplosionSafety)
@Mixin(Entity.class)
public abstract class EntityExplosionMixin {

    @Inject(method = "ignoreExplosion(Lnet/minecraft/world/level/Explosion;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$spared(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
        if (ExplosionSafety.isSpared((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
