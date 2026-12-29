package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Measures distances to a slot from its real position, for example for menus.
 * BlockPos.distToCenterSqr can't, as it has no level.
 */
@Mixin(Entity.class)
public abstract class SlotViewDistanceMixin {

    @Inject(method = "distanceToSqr(DDD)D", at = @At("HEAD"), cancellable = true)
    private void creraces$slotDistance(double x, double y, double z, CallbackInfoReturnable<Double> cir) {
        if (SlotView.isVirtual(x)) {
            Entity entity = (Entity) (Object) this;
            Vec3 real = SlotView.toReal(entity.level(), x, y, z);
            cir.setReturnValue(real == null ? Double.MAX_VALUE : entity.distanceToSqr(real.x, real.y, real.z));
        }
    }

    /** Vanilla doesn't use the overload above here. */
    @Inject(method = "distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D", at = @At("HEAD"), cancellable = true)
    private void creraces$slotDistanceToPoint(Vec3 point, CallbackInfoReturnable<Double> cir) {
        if (SlotView.isVirtual(point.x)) {
            cir.setReturnValue(((Entity) (Object) this).distanceToSqr(point.x, point.y, point.z));
        }
    }
}
