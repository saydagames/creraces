package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.EntitySight;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Hides entities from players whose race can't see them (see EntitySight)
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void creraces$hideEntity(E entity, Frustum frustum, double camX,
            double camY, double camZ,
            CallbackInfoReturnable<Boolean> cir) {
        if (EntitySight.hidden(entity)) {
            cir.setReturnValue(false);
        }
    }
}
