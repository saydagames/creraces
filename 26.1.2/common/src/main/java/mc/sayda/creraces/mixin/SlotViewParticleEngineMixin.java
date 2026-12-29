package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.render.SlotParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves and scales particles from slots. */
@Mixin(ParticleEngine.class)
public abstract class SlotViewParticleEngineMixin {

    @Shadow
    protected ClientLevel level;

    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$slotParticle(Particle particle, CallbackInfo ci) {
        if (!SlotParticles.prepare(particle, level)) {
            ci.cancel();
        }
    }
}
