package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.neoforge.CreRacesNeoForge;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.extensions.IEntityExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Splashes and fall distance for Fairy Source. NeoForge only does this for water-like fluids, but
 * those also count for isInWater(), which washes off fairy dust.
 */
@Mixin(Entity.class)
public abstract class FairySourceSplashMixin {

    @Unique
    private boolean creraces$wasTouchingFairySource;

    @Shadow
    protected boolean firstTick;

    @Shadow
    protected abstract void doWaterSplashEffect();

    @Shadow
    public abstract void resetFallDistance();

    @Inject(method = "updateFluidInteraction()Z", at = @At("RETURN"))
    private void creraces$fairySourceSplash(CallbackInfoReturnable<Boolean> cir) {
        IEntityExtension self = (IEntityExtension) this;
        boolean touching = CreRacesNeoForge.FAIRY_FLUID_TYPE != null
                && self.isInFluidType(CreRacesNeoForge.FAIRY_FLUID_TYPE.get());

        if (touching) {
            if (!this.creraces$wasTouchingFairySource && !this.firstTick) {
                this.doWaterSplashEffect();
            }
            this.resetFallDistance();
        }
        this.creraces$wasTouchingFairySource = touching;
    }
}
