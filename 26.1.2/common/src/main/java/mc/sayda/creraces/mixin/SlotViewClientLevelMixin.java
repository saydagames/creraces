package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.client.render.SlotParticles;
import mc.sayda.creraces.client.render.SlotShading;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The client's part of SlotView. */
@Mixin(ClientLevel.class)
public abstract class SlotViewClientLevelMixin {

    // Slots are synced with their holder. A single update, like for a sign's editor, can arrive before it
    @Inject(method = "setServerVerifiedBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$ignoreSlotUpdate(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
        }
    }

    // Neighbours affect the shading of mini and large blocks
    @Inject(method = "sendBlockUpdated(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;I)V",
            at = @At("TAIL"))
    private void creraces$reshadeSlotsBeside(BlockPos pos, BlockState old, BlockState now, int flags,
            CallbackInfo ci) {
        if (!SlotView.isVirtual(pos) && old != now) {
            SlotShading.realBlockChanged((ClientLevel) (Object) this, pos);
        }
    }

    // Client sounds like campfires, from the real position
    @Inject(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotLocalSound(double x, double y, double z, SoundEvent sound, SoundSource source,
            float volume, float pitch, boolean distanceDelay, CallbackInfo ci) {
        if (SlotView.isVirtual(x)) {
            ci.cancel();
            ClientLevel level = (ClientLevel) (Object) this;
            Vec3 real = SlotView.toReal(level, x, y, z);
            if (real != null) {
                level.playLocalSound(real.x, real.y, real.z, sound, source, volume, pitch, distanceDelay);
            }
        }
    }

    // NeoForge has its own overload, see SlotViewHitEffectsMixin
    @Inject(method = "addBreakingBlockEffect(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$chipLargeBlock(BlockPos pos, Direction side, CallbackInfo ci) {
        if (SlotParticles.chipLargeBlock((ClientLevel) (Object) this, pos, side)) {
            ci.cancel();
        }
    }

    // Biome colours, from the real position
    @Inject(method = "getBlockTint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ColorResolver;)I",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotTint(BlockPos pos, ColorResolver resolver, CallbackInfoReturnable<Integer> cir) {
        if (SlotView.isVirtual(pos)) {
            ClientLevel level = (ClientLevel) (Object) this;
            BlockPos real = SlotView.toRealBlock(level, pos);
            if (real != null) {
                cir.setReturnValue(level.getBlockTint(real, resolver));
            }
        }
    }
}
