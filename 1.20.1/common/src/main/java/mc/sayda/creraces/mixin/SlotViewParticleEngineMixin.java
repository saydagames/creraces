package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.client.render.SlotParticles;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    @Shadow
    public abstract void crack(BlockPos pos, Direction side);

    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$slotParticle(Particle particle, CallbackInfo ci) {
        if (!SlotParticles.prepare(particle, level)) {
            ci.cancel();
        }
    }

    // Shows the large block's own particles
    @Inject(method = "crack(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V", at = @At("HEAD"),
            cancellable = true)
    private void creraces$crackLargeBlock(BlockPos pos, Direction side, CallbackInfo ci) {
        if (level == null || !level.getBlockState(pos).is(ModBlocks.LARGE_BLOCK.get())) {
            return;
        }
        ci.cancel();
        BlockPos corner = LargeBuild.cornerOf(pos);
        // Not synced yet
        if (level.getBlockEntity(corner) instanceof LargeBlockEntity) {
            crack(SlotView.virtualPos(level, SlotView.Kind.LARGE, corner, 0, 0, 0), side);
        }
    }
}
