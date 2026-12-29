package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops entities from moving into virtual space, where they would be stuck in chunks that never
 * load. New ones can be created there, SlotView moves them when they are added.
 */
@Mixin(Entity.class)
public abstract class SlotViewEntityGuardMixin {

    @Shadow
    private EntityInLevelCallback levelCallback;

    @Inject(method = "setPosRaw(DDD)V", at = @At("HEAD"), cancellable = true)
    private void creraces$stayOutOfVirtualSpace(double x, double y, double z, CallbackInfo ci) {
        if (SlotView.isVirtual(x) && levelCallback != EntityInLevelCallback.NULL) {
            ci.cancel();
        }
    }
}
