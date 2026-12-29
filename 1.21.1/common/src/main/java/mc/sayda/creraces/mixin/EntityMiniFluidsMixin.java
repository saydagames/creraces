package mc.sayda.creraces.mixin;

import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import mc.sayda.creraces.block.scaled.MiniFluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Makes water and lava in mini blocks work on entities: swimming, fire, fall damage, currents and
 * slowdown. See MiniFluids.
 */
@Mixin(Entity.class)
public abstract class EntityMiniFluidsMixin {
    @Shadow
    protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;

    @Shadow
    @Final
    private Set<TagKey<Fluid>> fluidOnEyes;

    @Inject(method = "updateFluidHeightAndDoFluidPushing(Lnet/minecraft/tags/TagKey;D)Z",
            at = @At("RETURN"), cancellable = true)
    private void creraces$feelSlotWater(TagKey<Fluid> tag, double strength, CallbackInfoReturnable<Boolean> cir) {
        if (tag.equals(FluidTags.WATER) && creraces$feelSlotFluid(FluidTags.WATER, strength)) {
            cir.setReturnValue(true);
        }
    }

    // NeoForge doesn't ask for lava by its tag, but both loaders end their fluid update here
    @Inject(method = "updateInWaterStateAndDoFluidPushing()Z", at = @At("RETURN"), cancellable = true)
    private void creraces$feelSlotLava(CallbackInfoReturnable<Boolean> cir) {
        // Same as real lava, stronger in the Nether
        double strength = ((Entity) (Object) this).level().dimensionType().ultraWarm() ? 0.007 : 0.0023333333333333335;
        if (creraces$feelSlotFluid(FluidTags.LAVA, strength)) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private boolean creraces$feelSlotFluid(TagKey<Fluid> kind, double strength) {
        Entity self = (Entity) (Object) this;
        MiniFluids.Contact contact = MiniFluids.touching(self, kind);
        if (contact == null) {
            return false;
        }
        MiniFluids.push(self, contact.current(), strength);
        if (contact.depth() > fluidHeight.getDouble(kind)) {
            fluidHeight.put(kind, contact.depth());
        }
        MiniFluids.loaderFluids.standingIn(self, kind, contact.depth());
        return true;
    }

    @Inject(method = "updateFluidOnEyes()V", at = @At("RETURN"))
    private void creraces$eyesInSlotWater(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!fluidOnEyes.contains(FluidTags.WATER) && MiniFluids.eyesUnderWater(self)) {
            fluidOnEyes.add(FluidTags.WATER);
            MiniFluids.loaderFluids.eyesInWater(self);
        }
    }
}
