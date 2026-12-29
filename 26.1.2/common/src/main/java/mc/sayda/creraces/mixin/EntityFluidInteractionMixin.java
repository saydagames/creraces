package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotFluidReadings;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Holds an entity's readings of slot fluids, see SlotFluidReadings. */
@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidInteractionMixin implements SlotFluidReadings {
    @Unique
    private double creraces$waterDepth;

    @Unique
    private double creraces$lavaDepth;

    @Unique
    private boolean creraces$eyesInWater;

    @Override
    public void creraces$setSlotFluids(double waterDepth, double lavaDepth, boolean eyesInWater) {
        this.creraces$waterDepth = waterDepth;
        this.creraces$lavaDepth = lavaDepth;
        this.creraces$eyesInWater = eyesInWater;
    }

    @Override
    public double creraces$slotWaterDepth() {
        return creraces$waterDepth;
    }

    @Override
    public double creraces$slotLavaDepth() {
        return creraces$lavaDepth;
    }

    @Override
    public boolean creraces$eyesInSlotWater() {
        return creraces$eyesInWater;
    }
}
