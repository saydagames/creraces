package mc.sayda.creraces.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For steering possessed slimes. Their move control takes a direction and speed, and is private. */
@Mixin(targets = "net.minecraft.world.entity.monster.Slime$SlimeMoveControl")
public interface SlimeMoveControlInvoker {
    @Invoker("setDirection")
    void creraces$setDirection(float yRot, boolean aggressive);

    @Invoker("setWantedMovement")
    void creraces$setWantedMovement(double speedModifier);
}
