package mc.sayda.creraces.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.block.scaled.SlotFluidReadings;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Adds fluids in slots to the entity's fluid checks, see SlotFluidReadings. */
@Mixin(EntityFluidInteraction.class)
public abstract class SlotFluidTagsMixin {

    @ModifyReturnValue(method = "getFluidHeight(Lnet/minecraft/tags/TagKey;)D", at = @At("RETURN"))
    private double creraces$addSlotDepth(double height, TagKey<Fluid> fluid) {
        SlotFluidReadings slots = (SlotFluidReadings) this;
        if (fluid.equals(FluidTags.WATER)) {
            return Math.max(height, slots.creraces$slotWaterDepth());
        }
        if (fluid.equals(FluidTags.LAVA)) {
            return Math.max(height, slots.creraces$slotLavaDepth());
        }
        return height;
    }

    @ModifyReturnValue(method = "isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z", at = @At("RETURN"))
    private boolean creraces$addEyesInSlotWater(boolean inside, TagKey<Fluid> fluid) {
        return inside || fluid.equals(FluidTags.WATER) && ((SlotFluidReadings) this).creraces$eyesInSlotWater();
    }
}
