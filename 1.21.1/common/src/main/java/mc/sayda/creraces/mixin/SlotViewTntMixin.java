package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mc.sayda.creraces.block.scaled.SlotExplosions;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Scales TNT in mini blocks (see SlotExplosions). */
@Mixin(PrimedTnt.class)
public abstract class SlotViewTntMixin {

    @WrapMethod(method = "explode()V")
    private void creraces$explodeAtSlotScale(Operation<Void> original) {
        if (SlotExplosions.isMiniTnt((PrimedTnt) (Object) this)) {
            SlotExplosions.explodeMini(() -> original.call());
        } else {
            original.call();
        }
    }

    @ModifyArg(method = "explode()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"), index = 6)
    private float creraces$slotScalePower(float power) {
        return SlotExplosions.power(power);
    }
}
