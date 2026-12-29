package mc.sayda.creraces.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For swimming bodies in BodyRenderer. */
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
