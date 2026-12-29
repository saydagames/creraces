package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.ProjectileHooks;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** For "on_hit_block" of launch_projectile. */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void creraces$runBlockHitActions(BlockHitResult hit, CallbackInfo ci) {
        ProjectileHooks.onHitBlock((Projectile) (Object) this, hit);
    }
}
