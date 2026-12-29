package mc.sayda.creraces.neoforge.mixin;

import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For NeoForgeMiniFluids. */
@Mixin(Entity.class)
public interface EntityFluidTypeAccessor {
    @Invoker("setFluidTypeHeight")
    void creraces$setFluidTypeHeight(FluidType type, double height);

    @Accessor("forgeFluidTypeOnEyes")
    void creraces$setFluidTypeOnEyes(FluidType type);
}
