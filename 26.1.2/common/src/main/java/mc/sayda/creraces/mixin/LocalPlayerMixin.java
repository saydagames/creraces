package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.CharmClient;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Shadow
    public ClientInput input;

    @Inject(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = At.Shift.AFTER))
    private void creraces$charmedMovement(CallbackInfo ci) {
        CharmClient.restrictMovement((LocalPlayer) (Object) this, this.input);
    }

    // creraces:conduit_power_on_land
    @Inject(method = "getWaterVision", at = @At("HEAD"), cancellable = true)
    private void creraces$conduitPowerOnLand(CallbackInfoReturnable<Float> cir) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (!player.isEyeInFluid(FluidTags.WATER) && player.hasEffect(MobEffects.CONDUIT_POWER)
                && RacePassives.of(player).conduitPowerOnLand()) {
            cir.setReturnValue(1.0F);
        }
    }
}
