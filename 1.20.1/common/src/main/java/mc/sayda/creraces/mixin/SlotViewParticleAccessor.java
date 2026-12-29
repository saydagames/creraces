package mc.sayda.creraces.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For SlotParticles. */
@Mixin(Particle.class)
public interface SlotViewParticleAccessor {

    @Accessor("x")
    double creraces$getX();

    @Accessor("y")
    double creraces$getY();

    @Accessor("z")
    double creraces$getZ();

    @Accessor("xo")
    void creraces$setXo(double xo);

    @Accessor("yo")
    void creraces$setYo(double yo);

    @Accessor("zo")
    void creraces$setZo(double zo);

    @Accessor("xd")
    double creraces$getXd();

    @Accessor("yd")
    double creraces$getYd();

    @Accessor("zd")
    double creraces$getZd();

    @Accessor("gravity")
    float creraces$getGravity();

    @Accessor("gravity")
    void creraces$setGravity(float gravity);
}
