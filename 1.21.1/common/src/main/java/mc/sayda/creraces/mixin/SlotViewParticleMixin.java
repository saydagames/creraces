package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.client.render.SlotParticles;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * Moves client particles from slots, like flames and smoke, to the real position before the
 * distance check (see SlotParticles). Particles of a mini or large block itself use the slot below
 * the entity.
 */
@Mixin(LevelRenderer.class)
public abstract class SlotViewParticleMixin {

    @Shadow
    @Nullable
    private ClientLevel level;

    @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotParticle(ParticleOptions options, boolean force, boolean decreased, double x, double y,
            double z, double xSpeed, double ySpeed, double zSpeed, CallbackInfo ci) {
        if (SlotView.isVirtual(x) && level != null) {
            ci.cancel();
            Vec3 real = SlotView.toReal(level, x, y, z);
            if (real != null) {
                LevelRenderer renderer = (LevelRenderer) (Object) this;
                SlotParticles.makeForSlot((float) SlotView.scaleAt(level, x, z), () -> renderer.addParticle(options,
                        force, decreased, real.x, real.y, real.z, xSpeed, ySpeed, zSpeed));
            }
        } else if (level != null && options instanceof BlockParticleOption block
                && SlotView.isHolderBlock(block.getState())) {
            ci.cancel();
            BlockState underfoot = SlotView.blockUnderfoot(level, x, y, z);
            // No particles over empty slots
            if (underfoot != null) {
                LevelRenderer renderer = (LevelRenderer) (Object) this;
                BlockParticleOption remade = new BlockParticleOption(block.getType(), underfoot);
                SlotView.Kind kind = block.getState().is(ModBlocks.LARGE_BLOCK.get()) ? SlotView.Kind.LARGE
                        : SlotView.Kind.MINI;
                SlotParticles.makeForSlot((float) kind.scale(), () -> renderer.addParticle(remade, force, decreased,
                        x, y, z, xSpeed, ySpeed, zSpeed));
            }
        }
    }
}
