package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotExplosions;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Breaks mini blocks slot by slot (see SlotExplosions). */
@Mixin(Explosion.class)
public abstract class SlotViewExplosionMixin {
    @Shadow
    @Final
    private Level level;

    @Inject(method = "finalizeExplosion(Z)V", at = @At("HEAD"))
    private void creraces$breakSlotsOneByOne(boolean spawnParticles, CallbackInfo ci) {
        Explosion explosion = (Explosion) (Object) this;
        // The client doesn't know which slots break
        if (explosion.interactsWithBlocks() && (level.isClientSide() || CreRacesConfig.MINI_RESPECT_HARDNESS.get())) {
            SlotExplosions.breakSlots(level, explosion, explosion.center(), explosion.radius(),
                    explosion.getBlockInteraction() == Explosion.BlockInteraction.DESTROY_WITH_DECAY);
        }
    }
}
