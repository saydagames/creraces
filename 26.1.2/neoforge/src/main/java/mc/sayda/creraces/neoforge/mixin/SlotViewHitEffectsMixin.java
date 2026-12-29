package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.client.render.SlotParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/** NeoForge's own overload for hit particles. */
@Mixin(ClientLevel.class)
public abstract class SlotViewHitEffectsMixin {

    @Inject(method = "addBreakingBlockEffect(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;"
            + "Lnet/minecraft/world/phys/HitResult;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$chipLargeBlock(BlockPos pos, Direction side, @Nullable HitResult hit, CallbackInfo ci) {
        if (SlotParticles.chipLargeBlock((ClientLevel) (Object) this, pos, side)) {
            ci.cancel();
        }
    }
}
