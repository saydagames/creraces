package mc.sayda.creraces.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets BodyRenderer lend a body's swimming lean to its owner for one draw. */
@Mixin(LivingEntity.class)
public interface LivingEntitySwimAccessor {
    @Accessor("swimAmount")
    float creraces$getSwimAmount();

    @Accessor("swimAmount")
    void creraces$setSwimAmount(float swimAmount);

    @Accessor("swimAmountO")
    float creraces$getSwimAmountO();

    @Accessor("swimAmountO")
    void creraces$setSwimAmountO(float swimAmountO);
}
