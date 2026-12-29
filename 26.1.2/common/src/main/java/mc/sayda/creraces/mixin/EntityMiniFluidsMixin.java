package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.MiniFluids;
import mc.sayda.creraces.block.scaled.SlotFluidReadings;
import mc.sayda.creraces.engine.AquaticMovementHandler;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes water and lava in mini blocks work on entities: swimming, drowning, fire and currents.
 * Races that are unaffected by a fluid ignore it here too. See MiniFluids.
 */
@Mixin(Entity.class)
public abstract class EntityMiniFluidsMixin {
    @Shadow
    @Final
    private EntityFluidInteraction fluidInteraction;

    // Before the real fluids, to be part of the splash and fall reset
    @Inject(method = "updateFluidInteraction()Z", at = @At("HEAD"))
    private void creraces$feelSlotFluids(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        boolean feelsWater = !AquaticMovementHandler.isUnaffected(self, FluidTags.WATER);
        boolean feelsLava = !AquaticMovementHandler.isUnaffected(self, FluidTags.LAVA);
        MiniFluids.Contact water = feelsWater ? MiniFluids.touching(self, FluidTags.WATER) : null;
        MiniFluids.Contact lava = feelsLava ? MiniFluids.touching(self, FluidTags.LAVA) : null;
        ((SlotFluidReadings) fluidInteraction).creraces$setSlotFluids(water != null ? water.depth() : 0.0,
                lava != null ? lava.depth() : 0.0, feelsWater && MiniFluids.eyesUnderWater(self));

        // Same as real fluids, with lava stronger in the Nether
        if (water != null) {
            MiniFluids.push(self, water, 0.014);
        }
        if (lava != null) {
            boolean fastLava = self.level().environmentAttributes()
                    .getDimensionValue(EnvironmentAttributes.FAST_LAVA);
            MiniFluids.push(self, lava, fastLava ? 0.007 : 0.0023333333333333335);
        }
    }
}
