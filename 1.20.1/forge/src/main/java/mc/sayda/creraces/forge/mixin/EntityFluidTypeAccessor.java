package mc.sayda.creraces.forge.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For ForgeMiniFluids. */
@Mixin(Entity.class)
public interface EntityFluidTypeAccessor {
    @Invoker("setFluidTypeHeight")
    void creraces$setFluidTypeHeight(FluidType type, double height);

    @Accessor("forgeFluidTypeOnEyes")
    void creraces$setFluidTypeOnEyes(FluidType type);
}
