package mc.sayda.creraces.mixin;

import mc.sayda.creraces.effect.CharmedEffect;
import mc.sayda.creraces.engine.SpiritMobilityHandler;
import mc.sayda.creraces.faith.Believers;
import mc.sayda.creraces.race.SocialPassivesHelper;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.util.CombatUtils;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Targeting rules for mobs, charm, Sun Resistance and believers that convert. */
@Mixin(Mob.class)
public abstract class MobMixin {

    @Unique
    private static final double CRERACES_HATE_SCAN_RANGE = 16.0;

    @Shadow
    public abstract void setTarget(LivingEntity target);

    @Shadow
    public abstract LivingEntity getTarget();

    /**
     * Mobs can't target the source of their charm, players they respect
     * (creraces:respected_by_entities), entities in the spirit realm, or mobs with the same owner.
     */
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void creraces$preventRespectedTargeting(LivingEntity target, CallbackInfo ci) {
        if (target == null)
            return;

        Mob self = (Mob) (Object) this;
        if (CharmedEffect.isCharmedBy(self, target)
                || target instanceof Player player && SocialPassivesHelper.isRespectedBy(player, self)
                || SpiritMobilityHandler.isOnSpiritPlane(target) && !SpiritMobilityHandler.isOnSpiritPlane(self)
                || creraces$sharesServantOwner(self, target)) {
            ci.cancel();
        }
    }

    @Unique
    private boolean creraces$sharesServantOwner(Mob mob, LivingEntity target) {
        Player mobOwner = CombatUtils.getRootOwner(mob);
        if (mobOwner == null)
            return false;
        Player targetOwner = CombatUtils.getRootOwner(target);
        return targetOwner != null && mobOwner.getUUID().equals(targetOwner.getUUID());
    }

    @Inject(method = "serverAiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/control/MoveControl;tick()V"))
    private void creraces$charmedSteering(CallbackInfo ci) {
        CharmedEffect.steer((Mob) (Object) this);
    }

    /** Mobs without a target look for players they hate once a second (creraces:hated_by_entities). */
    @Inject(method = "customServerAiStep", at = @At("HEAD"))
    private void creraces$hateRaces(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;

        // By id, so they don't all search on the same tick
        if (mob.level().getGameTime() % 20 != mob.getId() % 20)
            return;
        if (this.getTarget() != null)
            return;

        // Skips creative and spectator, like vanilla
        Player nearestHatedPlayer = mob.level().getNearestPlayer(
                mob.getX(), mob.getY(), mob.getZ(), CRERACES_HATE_SCAN_RANGE,
                entity -> entity instanceof Player player
                        && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
                        && SocialPassivesHelper.isHatedBy(player, mob));

        if (nearestHatedPlayer != null) {
            this.setTarget(nearestHatedPlayer);
        }
    }

    /** Keeps the faith, e.g. of cured zombie villagers. */
    @Inject(method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;"
            + "Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)"
            + "Lnet/minecraft/world/entity/Mob;", at = @At("RETURN"))
    private void creraces$keepBelief(EntityType<?> type, ConversionParams params, EntitySpawnReason spawnReason,
            ConversionParams.AfterConversion<?> afterConversion, CallbackInfoReturnable<Mob> cir) {
        Mob converted = cir.getReturnValue();
        if (converted != null) {
            Believers.copyMarks((Mob) (Object) this, converted);
        }
    }

    /** Sun Resistance protects mobs from burning in daylight. */
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void creraces$blockSunBurnWithResistance(CallbackInfoReturnable<Boolean> cir) {
        if (((Mob) (Object) this).hasEffect(ModMobEffects.SUN_RESISTANCE)) {
            cir.setReturnValue(false);
        }
    }
}
