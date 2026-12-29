package mc.sayda.creraces.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.engine.AquaticMovementHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hides water or lava from entities unaffected by it, see AquaticMovementHandler.isUnaffected. */
@Mixin(EntityFluidInteraction.class)
public abstract class IgnoredFluidsMixin {

    @ModifyExpressionValue(method = "update(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockGetter;"
                    + "getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState creraces$skipIgnoredFluid(FluidState fluid, Entity entity) {
        return AquaticMovementHandler.isUnaffected(entity, fluid) ? Fluids.EMPTY.defaultFluidState() : fluid;
    }
}
