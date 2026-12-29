package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Dismounts next to a mini chair (see SlotView.dismountBeside). */
@Mixin(LivingEntity.class)
public abstract class SlotViewSeatMixin {

    @WrapOperation(method = "dismountVehicle(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getDismountLocationForPassenger(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 creraces$getOffBesideMiniSeat(Entity vehicle, LivingEntity rider, Operation<Vec3> original) {
        Vec3 beside = SlotView.dismountBeside(rider.level(), vehicle, rider);
        return beside != null ? beside : original.call(vehicle, rider);
    }
}
