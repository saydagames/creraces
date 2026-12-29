package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.engine.TakenDamage;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.race.MiningRules;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Race passives and traits for players. */
@Mixin(Player.class)
public abstract class PlayerPassivesMixin {

    // creraces:air_speed_multiplier, except for creative flight
    @ModifyReturnValue(method = "getFlyingSpeed", at = @At("RETURN"))
    private float creraces$airSpeed(float speed) {
        Player player = (Player) (Object) this;
        if (player.getAbilities().flying) {
            return speed;
        }
        return speed * (float) Math.max(0, RacePassives.of(player).airSpeedMultiplier().evaluate(player));
    }

    // creraces:experience_multiplier, only when gaining some
    @ModifyVariable(method = "giveExperiencePoints", at = @At("HEAD"), argsOnly = true)
    private int creraces$experience(int points) {
        Player player = (Player) (Object) this;
        if (points <= 0 || player.level().isClientSide()) {
            return points;
        }
        return (int) Math.round(points * Math.max(0, RacePassives.of(player).experienceMultiplier().evaluate(player)));
    }

    @Inject(method = "stopSleepInBed", at = @At("HEAD"))
    private void creraces$wakeUp(boolean wakeImmediately, boolean updateLevelList, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide() && player.isSleeping()) {
            BlockPos bed = player.getSleepingPos().orElse(null);
            TraitDispatch.runVoid("onWakeUp", player, trait -> trait.onWakeUp(player, bed));
        }
    }

    // creraces:mining "harvest" (see MiningRules)
    @ModifyReturnValue(method = "hasCorrectToolForDrops(Lnet/minecraft/world/level/block/state/BlockState;)Z",
            at = @At("RETURN"))
    private boolean creraces$harvest(boolean withTool, BlockState state) {
        return MiningRules.harvest((Player) (Object) this, withTool);
    }

    // creraces:pose
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void creraces$heldPose(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        Pose pose = RacePassives.of(player).pose();
        if (pose != null) {
            player.setPose(pose);
            ci.cancel();
        }
    }

    // creraces:cannot_glide
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void creraces$cannotGlide(CallbackInfoReturnable<Boolean> cir) {
        if (RacePassives.of((Player) (Object) this).cannotGlide()) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float creraces$zeroDamageHits(float amount, ServerLevel level, DamageSource source) {
        return TakenDamage.beforeZeroCheck((Player) (Object) this, source, amount);
    }
}
