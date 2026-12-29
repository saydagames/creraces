package mc.sayda.creraces.block.scaled;

/**
 * The slot fluids an entity is in, stored on its EntityFluidInteraction. Updated every tick by
 * EntityMiniFluidsMixin.
 */
public interface SlotFluidReadings {
    void creraces$setSlotFluids(double waterDepth, double lavaDepth, boolean eyesInWater);

    /** 0 if it isn't in any. */
    double creraces$slotWaterDepth();

    /** 0 if it isn't in any. */
    double creraces$slotLavaDepth();

    boolean creraces$eyesInSlotWater();
}
