package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.race.SlipperinessRules;
import mc.sayda.creraces.util.EntityScale;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

// creraces:slipperiness, and jumping out of fluids scaled by size. Only one of the two friction
// calls exists on each loader, hence the group
@Mixin(LivingEntity.class)
public abstract class LivingEntityMovementMixin {

    @Group(name = "creraces$slipperiness", min = 1, max = 1)
    @ModifyExpressionValue(method = "travelInAir",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFriction()F"))
    private float creraces$slipperiness(float slipperiness) {
        return SlipperinessRules.apply((LivingEntity) (Object) this, slipperiness);
    }

    // NeoForge uses the block state's method with a position
    @Group(name = "creraces$slipperiness", min = 1, max = 1)
    @ModifyExpressionValue(method = "travelInAir",
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float creraces$slipperinessForge(float slipperiness) {
        return SlipperinessRules.apply((LivingEntity) (Object) this, slipperiness);
    }

    // Vanilla lifts entities out of fluids at 0.3 blocks per tick if there is room 0.6 blocks up,
    // which throws small ones into the air. The room scales with height, the speed with its square
    // root
    @ModifyExpressionValue(method = "jumpOutOfFluid(D)V",
            at = @At(value = "CONSTANT", args = "doubleValue=0.6000000238418579"))
    private double creraces$climbOutRoomToScale(double room) {
        return room * EntityScale.height((LivingEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "jumpOutOfFluid(D)V",
            at = @At(value = "CONSTANT", args = "doubleValue=0.30000001192092896"))
    private double creraces$climbOutHopToScale(double hop) {
        return hop * Math.sqrt(EntityScale.height((LivingEntity) (Object) this));
    }
}
