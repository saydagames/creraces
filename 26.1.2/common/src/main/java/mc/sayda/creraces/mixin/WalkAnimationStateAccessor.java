package mc.sayda.creraces.mixin;

import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For BodyRenderer. */
@Mixin(WalkAnimationState.class)
public interface WalkAnimationStateAccessor {
    @Accessor("speedOld")
    float creraces$getSpeedOld();

    @Accessor("speedOld")
    void creraces$setSpeedOld(float speedOld);

    @Accessor("speed")
    float creraces$getSpeed();

    @Accessor("speed")
    void creraces$setSpeed(float speed);

    @Accessor("position")
    float creraces$getPosition();

    @Accessor("position")
    void creraces$setPosition(float position);
}
