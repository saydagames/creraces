package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.ShoulderRiding;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Places mini riders on a player's head or shoulders. */
@Mixin(Entity.class)
public abstract class ShoulderSeatMixin {
    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$seatRider(Entity passenger, Entity.MoveFunction move, CallbackInfo ci) {
        if (ShoulderRiding.positionRider((Entity) (Object) this, passenger, move)) {
            ci.cancel();
        }
    }
}
