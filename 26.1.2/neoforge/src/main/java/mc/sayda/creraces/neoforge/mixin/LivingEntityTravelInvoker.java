package mc.sayda.creraces.neoforge.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For fluid types that move entities like water. */
@Mixin(LivingEntity.class)
public interface LivingEntityTravelInvoker {
    @Invoker("travelInWater")
    void creraces$travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY);
}
