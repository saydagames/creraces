package mc.sayda.creraces.forge;

import mc.sayda.creraces.block.scaled.MiniFluids;
import mc.sayda.creraces.forge.mixin.EntityFluidTypeAccessor;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidType;

/** Adds fluids in slots to the entity's fluid types, which Forge uses for swimming, drowning and burning. */
public class ForgeMiniFluids implements MiniFluids.LoaderFluids {
    @Override
    public void standingIn(Entity entity, TagKey<Fluid> fluid, double depth) {
        FluidType type = fluid.equals(FluidTags.LAVA) ? ForgeMod.LAVA_TYPE.get() : ForgeMod.WATER_TYPE.get();
        if (depth > entity.getFluidTypeHeight(type)) {
            ((EntityFluidTypeAccessor) entity).creraces$setFluidTypeHeight(type, depth);
        }
    }

    @Override
    public void eyesInWater(Entity entity) {
        ((EntityFluidTypeAccessor) entity).creraces$setFluidTypeOnEyes(ForgeMod.WATER_TYPE.get());
    }
}
