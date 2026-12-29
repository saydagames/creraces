package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.util.EntityScale;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets small entities jump in shallow water instead of swimming. Vanilla does this below 0.4
 * blocks, here that scales with the entity.
 */
@Mixin(Entity.class)
public abstract class EntityFluidJumpMixin {

    @ModifyExpressionValue(method = "getFluidJumpThreshold()D", at = @At(value = "CONSTANT", args = "doubleValue=0.4"))
    private double creraces$shallowWaterToScale(double depth) {
        return depth * EntityScale.height((Entity) (Object) this);
    }
}
