package mc.sayda.creraces.forge.mixin;

import mc.sayda.creraces.forge.CreRacesForge;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.RegistryObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes CreRacesForge.WATER_EQUIVALENT_FLUID_TYPES count as water. This sets wasTouchingWater, and
 * Forge only checks for its own WATER_TYPE.
 */
@Mixin(Entity.class)
public abstract class WaterEquivalentFluidMixin {

    @Inject(method = "updateFluidHeightAndDoFluidPushing", at = @At("RETURN"), cancellable = true)
    private void creraces$includeWaterEquivalentFluids(TagKey<Fluid> tag, double motionScale,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue().booleanValue() || !tag.equals(FluidTags.WATER)) {
            return;
        }

        IForgeEntity self = (IForgeEntity) this;
        for (RegistryObject<FluidType> fluidType : CreRacesForge.WATER_EQUIVALENT_FLUID_TYPES) {
            if (fluidType.isPresent() && self.isInFluidType(fluidType.get())) {
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
