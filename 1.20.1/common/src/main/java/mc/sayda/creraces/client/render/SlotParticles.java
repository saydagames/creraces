package mc.sayda.creraces.client.render;

import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.mixin.SlotViewParticleAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Scales particles from slots, along with their speed. Most are already moved to the real spot by
 * SlotViewParticleMixin, the others are moved here.
 */
public final class SlotParticles {
    // The scale for a particle that was already moved, otherwise 0
    private static float slotScale;

    private SlotParticles() {
    }

    public static void makeForSlot(float scale, Runnable make) {
        slotScale = scale;
        try {
            make.run();
        } finally {
            slotScale = 0;
        }
    }

    /** Returns false if the particle leads nowhere and shouldn't be added. */
    public static boolean prepare(Particle particle, @Nullable ClientLevel level) {
        SlotViewParticleAccessor access = (SlotViewParticleAccessor) particle;
        boolean virtual = SlotView.isVirtual(access.creraces$getX());
        if (!virtual && slotScale == 0) {
            return true;
        }
        float scale = slotScale;
        if (virtual) {
            Vec3 real = level == null ? null
                    : SlotView.toReal(level, access.creraces$getX(), access.creraces$getY(), access.creraces$getZ());
            if (real == null) {
                return false;
            }
            scale = (float) SlotView.scaleAt(level, access.creraces$getX(), access.creraces$getZ());
            particle.setPos(real.x, real.y, real.z);
            access.creraces$setXo(real.x);
            access.creraces$setYo(real.y);
            access.creraces$setZo(real.z);
        }
        particle.scale(scale);
        particle.setParticleSpeed(access.creraces$getXd() * scale, access.creraces$getYd() * scale,
                access.creraces$getZd() * scale);
        access.creraces$setGravity(access.creraces$getGravity() * scale);
        return true;
    }
}
