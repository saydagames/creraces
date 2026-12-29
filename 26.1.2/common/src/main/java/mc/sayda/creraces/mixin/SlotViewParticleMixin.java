package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.client.render.SlotParticles;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves client particles from slots, like flames and smoke, to the real position before the
 * distance check (see SlotParticles). Particles of a mini or large block itself use the slot below
 * the entity.
 */
@Mixin(ClientLevel.class)
public abstract class SlotViewParticleMixin {

    @Inject(method = "doAddParticle", at = @At("HEAD"), cancellable = true)
    private void creraces$slotParticle(ParticleOptions options, boolean overrideLimiter, boolean alwaysShow,
            double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, CallbackInfo ci) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (SlotView.isVirtual(x)) {
            ci.cancel();
            Vec3 real = SlotView.toReal(level, x, y, z);
            if (real != null) {
                SlotParticles.makeForSlot((float) SlotView.scaleAt(level, x, z), () -> level.addParticle(options,
                        overrideLimiter, alwaysShow, real.x, real.y, real.z, xSpeed, ySpeed, zSpeed));
            }
        } else if (options instanceof BlockParticleOption block && SlotView.isHolderBlock(block.getState())) {
            ci.cancel();
            BlockState underfoot = SlotView.blockUnderfoot(level, x, y, z);
            // No particles over empty slots
            if (underfoot != null) {
                BlockParticleOption remade = new BlockParticleOption(block.getType(), underfoot);
                SlotView.Kind kind = block.getState().is(ModBlocks.LARGE_BLOCK.get()) ? SlotView.Kind.LARGE
                        : SlotView.Kind.MINI;
                SlotParticles.makeForSlot((float) kind.scale(), () -> level.addParticle(remade, overrideLimiter,
                        alwaysShow, x, y, z, xSpeed, ySpeed, zSpeed));
            }
        }
    }
}
