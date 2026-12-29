package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.neoforge.CreRacesNeoForge;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.extensions.IEntityExtension;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes CreRacesNeoForge.WATER_EQUIVALENT_FLUID_TYPES count as water. This sets wasTouchingWater,
 * and NeoForge only checks for its own WATER_TYPE.
 */
@Mixin(Entity.class)
public abstract class WaterEquivalentFluidMixin {

    @Inject(method = "updateFluidHeightAndDoFluidPushing", at = @At("RETURN"), cancellable = true)
    private void creraces$includeWaterEquivalentFluids(TagKey<Fluid> tag, double motionScale,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue().booleanValue() || !tag.equals(FluidTags.WATER)) {
            return;
        }

        IEntityExtension self = (IEntityExtension) this;
        for (DeferredHolder<FluidType, FluidType> fluidType : CreRacesNeoForge.WATER_EQUIVALENT_FLUID_TYPES) {
            if (fluidType.isBound() && self.isInFluidType(fluidType.get())) {
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
