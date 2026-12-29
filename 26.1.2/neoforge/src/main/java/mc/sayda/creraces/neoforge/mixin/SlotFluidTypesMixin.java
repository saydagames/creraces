package mc.sayda.creraces.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.block.scaled.SlotFluidReadings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.InFluidPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Adds fluids in slots to the entity's fluid types, see SlotFluidReadings. NeoForge also uses these for fluid tags. */
@Mixin(EntityFluidInteraction.class)
public abstract class SlotFluidTypesMixin {

    @Shadow
    public abstract double getFluidHeight(FluidType type);

    @ModifyReturnValue(method = "getFluidHeight(Lnet/neoforged/neoforge/fluids/FluidType;)D", at = @At("RETURN"))
    private double creraces$addSlotDepth(double height, FluidType type) {
        return Math.max(height, creraces$slotDepth(type));
    }

    @ModifyReturnValue(method = "getMaxFluidHeightMatching", at = @At("RETURN"))
    private <E extends Entity> double creraces$addMatchingSlotDepth(double height, E entity,
            InFluidPredicate<E> predicate) {
        double water = creraces$slotDepthMatching(entity, predicate, NeoForgeMod.WATER_TYPE.value());
        double lava = creraces$slotDepthMatching(entity, predicate, NeoForgeMod.LAVA_TYPE.value());
        return Math.max(height, Math.max(water, lava));
    }

    @ModifyReturnValue(method = "getMaxHeightFluidType", at = @At("RETURN"))
    private FluidType creraces$deepestWithSlots(FluidType deepest) {
        SlotFluidReadings slots = (SlotFluidReadings) this;
        // Already has the slots' fluid if this is water or lava
        double height = getFluidHeight(deepest);
        if (slots.creraces$slotWaterDepth() > height) {
            deepest = NeoForgeMod.WATER_TYPE.value();
            height = slots.creraces$slotWaterDepth();
        }
        return slots.creraces$slotLavaDepth() > height ? NeoForgeMod.LAVA_TYPE.value() : deepest;
    }

    @ModifyReturnValue(method = "isInAnyFluid", at = @At("RETURN"))
    private boolean creraces$inAnySlotFluid(boolean inside) {
        SlotFluidReadings slots = (SlotFluidReadings) this;
        return inside || slots.creraces$slotWaterDepth() > 0.0 || slots.creraces$slotLavaDepth() > 0.0;
    }

    @ModifyReturnValue(method = "isInFluidMatching", at = @At("RETURN"))
    private <E extends Entity> boolean creraces$inMatchingSlotFluid(boolean inside, E entity,
            InFluidPredicate<E> predicate) {
        return inside
                || creraces$slotDepthMatching(entity, predicate, NeoForgeMod.WATER_TYPE.value()) > 0.0
                || creraces$slotDepthMatching(entity, predicate, NeoForgeMod.LAVA_TYPE.value()) > 0.0;
    }

    @ModifyReturnValue(method = "isEyeInFluid(Lnet/neoforged/neoforge/fluids/FluidType;)Z", at = @At("RETURN"))
    private boolean creraces$addEyesInSlotWater(boolean inside, FluidType type) {
        return inside || type == NeoForgeMod.WATER_TYPE.value()
                && ((SlotFluidReadings) this).creraces$eyesInSlotWater();
    }

    @ModifyReturnValue(method = "isEyeInFluidMatching", at = @At("RETURN"))
    private <E extends Entity> boolean creraces$eyesInMatchingSlotWater(boolean inside, E entity,
            InFluidPredicate<E> predicate) {
        SlotFluidReadings slots = (SlotFluidReadings) this;
        return inside || slots.creraces$eyesInSlotWater()
                && predicate.test(entity, NeoForgeMod.WATER_TYPE.value(), slots.creraces$slotWaterDepth());
    }

    @ModifyReturnValue(method = "getFirstEyeInFluid", at = @At("RETURN"))
    private FluidType creraces$eyesInSlotWaterType(FluidType type) {
        return type.isAir() && ((SlotFluidReadings) this).creraces$eyesInSlotWater()
                ? NeoForgeMod.WATER_TYPE.value() : type;
    }

    @Unique
    private double creraces$slotDepth(FluidType type) {
        SlotFluidReadings slots = (SlotFluidReadings) this;
        if (type == NeoForgeMod.WATER_TYPE.value()) {
            return slots.creraces$slotWaterDepth();
        }
        return type == NeoForgeMod.LAVA_TYPE.value() ? slots.creraces$slotLavaDepth() : 0.0;
    }

    /** Depth in a slot's fluid whose type matches, or 0. */
    @Unique
    private <E extends Entity> double creraces$slotDepthMatching(E entity, InFluidPredicate<E> predicate,
            FluidType type) {
        double depth = creraces$slotDepth(type);
        return depth > 0.0 && predicate.test(entity, type, depth) ? depth : 0.0;
    }
}
