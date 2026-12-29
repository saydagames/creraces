package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.neoforge.CreRacesNeoForge;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.extensions.IEntityExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Splashes, fall distance and fire for Fairy Source, which NeoForge only does for water. It isn't
 * in WATER_EQUIVALENT_FLUID_TYPES (see WaterEquivalentFluidMixin), since water makes fairy wings
 * soggy.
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

    @Shadow
    public abstract void clearFire();

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("TAIL"))
    private void creraces$fairySourceSplash(CallbackInfo ci) {
        IEntityExtension self = (IEntityExtension) this;
        boolean touching = CreRacesNeoForge.FAIRY_FLUID_TYPE != null
                && self.isInFluidType(CreRacesNeoForge.FAIRY_FLUID_TYPE.get());

        if (touching) {
            if (!this.creraces$wasTouchingFairySource && !this.firstTick) {
                this.doWaterSplashEffect();
            }
            this.resetFallDistance();
            this.creraces$wasTouchingFairySource = true;
            this.clearFire();
        } else {
            this.creraces$wasTouchingFairySource = false;
        }
    }
}
