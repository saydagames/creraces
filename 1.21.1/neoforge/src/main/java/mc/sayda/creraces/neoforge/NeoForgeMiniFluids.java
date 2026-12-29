package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.block.scaled.MiniFluids;
import mc.sayda.creraces.neoforge.mixin.EntityFluidTypeAccessor;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;

/** Adds fluids in slots to the entity's fluid types, which NeoForge uses for swimming, drowning and burning. */
public class NeoForgeMiniFluids implements MiniFluids.LoaderFluids {
    @Override
    public void standingIn(Entity entity, TagKey<Fluid> fluid, double depth) {
        FluidType type = fluid.equals(FluidTags.LAVA) ? NeoForgeMod.LAVA_TYPE.value() : NeoForgeMod.WATER_TYPE.value();
        if (depth > entity.getFluidTypeHeight(type)) {
            ((EntityFluidTypeAccessor) entity).creraces$setFluidTypeHeight(type, depth);
        }
    }

    @Override
    public void eyesInWater(Entity entity) {
        ((EntityFluidTypeAccessor) entity).creraces$setFluidTypeOnEyes(NeoForgeMod.WATER_TYPE.value());
    }
}
