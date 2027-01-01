package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.IncidentResolver;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.effect.CharmedEffect;
import mc.sayda.creraces.effect.FairyDustEffect;
import mc.sayda.creraces.effect.ShieldEffect;
import mc.sayda.creraces.effect.SizeShiftEffect;
import mc.sayda.creraces.effect.SugarRushEffect;
import mc.sayda.creraces.effect.ThornsEffect;
import mc.sayda.creraces.enchantment.TaxingDrops;
import mc.sayda.creraces.engine.AquaticMovementHandler;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.engine.Breathing;
import mc.sayda.creraces.engine.ChannelingManager;
import mc.sayda.creraces.engine.SpiritMobilityHandler;
import mc.sayda.creraces.engine.TakenDamage;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.traits.FluidDefinitionMatcher;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.race.ResourceType;
import mc.sayda.creraces.race.StandInEntityTypes;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModDamageTags;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.registry.ModParticles;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.CombatAttributes;
import mc.sayda.creraces.util.CombatUtils;
import mc.sayda.creraces.util.CriticalStrikes;
import mc.sayda.creraces.util.DamageGuard;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import mc.sayda.creraces.util.ISleepSlotTracker;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import virtuoel.pehkui.api.ScaleTypes;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Optional;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements ISleepSlotTracker {

    public LivingEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Unique
    private int creraces$sleepSlot = -1;

    @Override
    public int creraces$getSleepSlot() {
        return creraces$sleepSlot;
    }

    @Override
    public void creraces$setSleepSlot(int slot) {
        this.creraces$sleepSlot = slot;
    }

    @Shadow
    protected abstract int decreaseAirSupply(int air);

    @Shadow
    protected abstract int increaseAirSupply(int air);

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float creraces$applyHealingReceived(float amount) {
        if (amount <= 0)
            return amount;
        return (float) (amount * CombatAttributes.getHealingReceived((LivingEntity) (Object) this));
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void creraces$cancelJump(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.hasEffect(ModMobEffects.STUNNED)
                || entity.hasEffect(ModMobEffects.ROOTED)
                || entity.hasEffect(ModMobEffects.FROZEN)) {
            ci.cancel();
        }
    }

    /** See Breathing. */
    @Inject(method = "baseTick", at = @At("HEAD"))
    private void creraces$takeOverBreathing(CallbackInfo ci) {
        Breathing.beginBaseTick((LivingEntity) (Object) this);
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void creraces$afterBaseTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        SpiritMobilityHandler.tick(self);
        AquaticMovementHandler.buoyancyTick(self);
        Breathing.endBaseTick(self, air -> this.decreaseAirSupply(air), air -> this.increaseAirSupply(air));
    }

    /** For NeoForge's canDrownInFluidType and others that ask. */
    @Inject(method = "canBreatheUnderwater", at = @At("HEAD"), cancellable = true)
    private void creraces$canBreatheUnderwater(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && RacePassives.of(player).canBreatheUnderwater()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void creraces$createAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        // Not through a loader event, see PlayerMixin.creraces$createAttributes
        try {
            AttributeSupplier.Builder builder = cir.getReturnValue();
            @SuppressWarnings("unchecked")
            Holder<Attribute>[] attributes = new Holder[] {
                    ModAttributes.HEALING_RECEIVED,
                    ModAttributes.ARMOR_PIERCE,
                    ModAttributes.ARMOR_SHRED,
                    ModAttributes.MAGIC_RESIST,
                    ModAttributes.MAGIC_PIERCE,
                    ModAttributes.MAGIC_SHRED
            };
            for (Holder<Attribute> attribute : attributes) {
                // Null until the attribute is registered
                if (attribute != null)
                    builder.add(attribute);
            }
        } catch (Exception e) {
            CreRaces.LOGGER.error(
                    "Failed to add custom attributes to LivingEntity.createLivingAttributes: {}", e.getMessage());
        }
    }

    // Whether the modifiers reduced the damage to 0. creraces$applyDamageModifiers sets it for
    // creraces$onHitLogic, which has to stay below it in this file
    @Unique
    private boolean creraces$hitNegated;

    // For the particles in creraces$showHitParticles
    @Unique
    private boolean creraces$hitCrit;

    @Shadow
    protected float lastHurt;

    @Shadow
    private Optional<BlockPos> lastClimbablePos;

    // True during on_hit actions, their damage is added to the hit
    @Unique
    private boolean creraces$addingToHit;

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float creraces$applyDamageModifiers(float amount, ServerLevel level, DamageSource source) {
        this.creraces$hitCrit = false;
        float modified = creraces$modifyIncomingDamage(amount, source);
        this.creraces$hitNegated = amount > 0 && modified <= 0;
        return modified;
    }

    @Unique
    private float creraces$modifyIncomingDamage(float amount, DamageSource source) {
        if (amount <= 0)
            return amount;

        // Damage the race is immune to
        if ((Object) this instanceof Player player) {
            Race.Passives passives = RacePassives.of(player);
            String idStr = source.typeHolder().unwrapKey().map(k -> k.identifier().toString()).orElse("");
            String path = source.typeHolder().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
            for (String blocked : passives.immuneToDamageTypes()) {
                if (blocked.equals(idStr) || blocked.equals(path))
                    return 0.0f;
            }
            if (passives.unaffectedByLava() && (path.equals("in_fire") || path.equals("on_fire")
                    || path.equals("lava") || path.equals("hot_floor")))
                return 0.0f;
            if (passives.unaffectedByWater() && path.equals("drown"))
                return 0.0f;
        }

        float currentAmount = CriticalStrikes.roll((LivingEntity) (Object) this, source, amount);
        this.creraces$hitCrit = currentAmount > amount;
        // May have run already for hits without damage, see TakenDamage
        if ((Object) this instanceof Player player && !TakenDamage.alreadyChanged(player, source)) {
            currentAmount = TraitDispatch.runFloatChain("modifyDamageTaken", player,
                    currentAmount, (trait, value) -> trait.modifyDamageTaken(player, source, value));
        }
        if (source.getEntity() instanceof Player attacker) {
            LivingEntity target = (LivingEntity) (Object) this;
            currentAmount = TraitDispatch.runFloatChain("modifyDamageDealt", attacker,
                    currentAmount, (trait, value) -> trait.modifyDamageDealt(attacker, target, source, value));
        }

        return currentAmount;
    }

    /**
     * During the hit cooldown vanilla only applies the damage above the last hit. With a last hit
     * of 0 the damage from on_hit actions counts in full, but without more knockback.
     */
    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void creraces$addToHit(ServerLevel level, DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (this.creraces$addingToHit) {
            this.lastHurt = 0.0f;
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void creraces$onHitLogic(ServerLevel level, DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (((LivingEntity) (Object) this).hasEffect(ModMobEffects.INVULNERABILITY)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(false);
            return;
        }

        // Only magic, true damage, the void, /kill and other spirits work on the spirit plane
        if (SpiritMobilityHandler.isOnSpiritPlane((LivingEntity) (Object) this)
                && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(ModDamageTags.IS_MAGIC) && !source.is(ModDamageTags.IS_TRUE)
                && !(source.getEntity() instanceof LivingEntity livingAttacker
                        && SpiritMobilityHandler.isOnSpiritPlane(livingAttacker))) {
            cir.setReturnValue(false);
            return;
        }

        if (this.creraces$hitNegated) {
            cir.setReturnValue(false);
            return;
        }

        // No damage to the source of a charm or to teammates
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (CharmedEffect.isCharmedBy(attacker, (LivingEntity) (Object) this)) {
                cir.setReturnValue(false);
                return;
            }
            if (!RaceTeamManager.canHurt((LivingEntity) (Object) this, attacker)) {
                creraces$healBlockedServantFire((LivingEntity) (Object) this, attacker, amount);
                cir.setReturnValue(false);
            }
        }
    }

    /**
     * Runs when vanilla applies the damage, after the hit cooldown, shields and fire resistance,
     * while the victim is still alive.
     */
    @Inject(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void creraces$onHitLanded(ServerLevel level, DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir, @Share("hitLanded") LocalBooleanRef hitLanded) {
        // Not for snowballs, eggs or fully blocked hits
        if (amount <= 0) {
            return;
        }

        if ((Object) this instanceof Player channelTarget) {
            ChannelingManager.onDamage(channelTarget);
        }

        // Summons and servants earn their owner the kill, as a tamed wolf does
        Player owner = CombatUtils.getRootOwner(source.getEntity());
        if (owner != null && !(source.getEntity() instanceof Player)) {
            ((LivingEntity) (Object) this).setLastHurtByPlayer(owner, 100);
        }

        // Races with rage get it for hitting
        if (source.getEntity() instanceof Player attackerPlayer) {
            DataUtils.getVariables(attackerPlayer).ifPresent(vars -> {
                Race race = RaceRegistry.get(vars.getRace());
                if (race != null && race.resourceType() == ResourceType.RAGE) {
                    double maxRage = attackerPlayer.getAttributeValue(ModAttributes.MAX_RAGE);
                    if (vars.getRage() < maxRage) {
                        vars.setRage(Math.min(maxRage, vars.getRage() + 5.0));
                        vars.setResourceTimer(attackerPlayer.level().getGameTime());
                        BoundaryHandler.resyncVariables(attackerPlayer, attackerPlayer, true);
                    }
                }
            });
        }

        if ((Object) this instanceof Player victimPlayer) {
            // Not for thorns damage, or two players would keep hurting each other
            MobEffectInstance thorns = victimPlayer.getEffect(ModMobEffects.THORNS);
            if (thorns != null && !source.is(DamageTypes.THORNS)
                    && source.getEntity() instanceof LivingEntity thornsTarget && thornsTarget != victimPlayer) {
                thornsTarget.hurtOrSimulate(victimPlayer.damageSources().thorns(victimPlayer),
                        ThornsEffect.retaliationDamage(amount, thorns.getAmplifier()));
                victimPlayer.level().playSound(null, victimPlayer.blockPosition(), SoundEvents.THORNS_HIT,
                        SoundSource.PLAYERS, 0.5f, 1.0f);
            }

            DataUtils.getVariables(victimPlayer).ifPresent(vars -> {
                Race race = RaceRegistry.get(vars.getRace());
                if (race == null)
                    return;

                // Races with grit get it for being hit
                if (race.resourceType() == ResourceType.GRIT) {
                    double maxGrit = victimPlayer.getAttributeValue(ModAttributes.MAX_GRIT);
                    if (vars.getGrit() < maxGrit) {
                        vars.setGrit(Math.min(maxGrit, vars.getGrit() + 5.0));
                        vars.setResourceTimer(victimPlayer.level().getGameTime());
                        BoundaryHandler.resyncVariables(victimPlayer, victimPlayer, true);
                    }
                }

                // Damage ends camouflage and starts its cooldown
                if (victimPlayer.hasEffect(ModMobEffects.CAMOUFLAGE)) {
                    victimPlayer.removeEffect(ModMobEffects.CAMOUFLAGE);
                    vars.setCooldown(Identifier.fromNamespaceAndPath("creraces", "camouflage"), 220);
                    BoundaryHandler.resyncVariables(victimPlayer, victimPlayer, true);
                }

                // The damage of on_hurt traits doesn't trigger any traits, or they could loop forever
                if (!DamageGuard.isProcessing()) {
                    DamageGuard.setProcessing(true);
                    try {
                        TraitDispatch.runVoid("onHurt", victimPlayer,
                                trait -> trait.onHurt(victimPlayer, source, amount));
                    } finally {
                        DamageGuard.setProcessing(false);
                    }
                }
            });
        }

        hitLanded.set(true);
    }

    /**
     * Runs on_hit traits, projectile actions and on_entity_hurt globals after the hit. Their damage
     * is added to it (see creraces$addToHit).
     */
    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void creraces$afterHitLanded(ServerLevel level, DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir, @Share("hitLanded") LocalBooleanRef hitLanded) {
        if (!hitLanded.get()) {
            return;
        }
        float hit = this.lastHurt;
        boolean wasAdding = this.creraces$addingToHit;
        this.creraces$addingToHit = true;
        try {
            IncidentResolver.onHitLanded((LivingEntity) (Object) this, source, amount);
        } finally {
            this.creraces$addingToHit = wasAdding;
            this.lastHurt = hit;
        }
    }

    // At RETURN to skip hits that didn't land
    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void creraces$showHitParticles(ServerLevel level, DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || amount <= 0)
            return;

        if (this.creraces$hitCrit) {
            CriticalStrikes.showCrit((LivingEntity) (Object) this);
        }

        SimpleParticleType particle = null;
        if (source.is(ModDamageTags.IS_MAGIC)) {
            particle = ModParticles.MAGIC_DAMAGE.get();
        } else if (source.is(ModDamageTags.IS_PHYSICAL)) {
            particle = ModParticles.PHYSICAL_DAMAGE.get();
        } else if (source.is(ModDamageTags.IS_TRUE)) {
            particle = ModParticles.TRUE_DAMAGE.get();
        }
        if (particle != null) {
            level.sendParticles(particle, this.getX(), this.getY(0.5), this.getZ(), 15, 0.2, 0.2, 0.2, 0.1);
        }
    }

    // minecraft:no_knockback is part of vanilla

    /** Moves dying players to another body, where vanilla checks for a totem. */
    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void creraces$takeOverBody(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && BodyManager.takeOverOnDeath(player, source)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
    private void creraces$knockbackPassive(double strength, double x, double z, CallbackInfo ci) {
        if ((Object) this instanceof Player player && RacePassives.of(player).immuneToKnockback()) {
            ci.cancel();
        }
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void creraces$fallDamagePassive(double distance, float multiplier, DamageSource source,
            CallbackInfoReturnable<Boolean> cir) {
        // Spirits take no fall damage
        if (SpiritMobilityHandler.isOnSpiritPlane((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onClimbable()Z", at = @At("RETURN"), cancellable = true)
    private void creraces$climbingPassive(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !((Object) this instanceof Player player) || player.isSpectator()) {
            return;
        }
        Race.Climbing climbing = RacePassives.of(player).climbing();
        if (climbing != null && climbing.climbs(player)) {
            // For the death message
            lastClimbablePos = Optional.of(player.blockPosition());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isSuppressingSlidingDownLadder()Z", at = @At("RETURN"), cancellable = true)
    private void creraces$climbingHold(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player) {
            Race.Climbing climbing = RacePassives.of(player).climbing();
            if (climbing != null && climbing.climbs(player)) {
                cir.setReturnValue(climbing.holds(player));
            }
        }
    }

    @Inject(method = "canStandOnFluid(Lnet/minecraft/world/level/material/FluidState;)Z", at = @At("RETURN"),
            cancellable = true)
    private void creraces$walkOnFluids(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (Object) this instanceof Player player
                && FluidDefinitionMatcher.matchesAny(fluid, RacePassives.of(player).walkOnFluids())) {
            cir.setReturnValue(true);
        }
    }

    // Vanilla needs a liquid collision shape, so use the strider's
    @ModifyReturnValue(method = "getLiquidCollisionShape()Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"))
    private VoxelShape creraces$walkOnFluidsSurface(VoxelShape shape) {
        if (shape.isEmpty() && (Object) this instanceof Player player
                && !RacePassives.of(player).walkOnFluids().isEmpty()) {
            return Block.column(16.0, 0.0, 8.0);
        }
        return shape;
    }

    // Gravity in travel, after Slow Falling
    @ModifyReturnValue(method = "getEffectiveGravity", at = @At("RETURN"))
    private double creraces$fallingPassive(double gravity) {
        if (!((Object) this instanceof Player player) || player.getDeltaMovement().y > 0) {
            return gravity;
        }
        Race.Falling falling = RacePassives.of(player).falling();
        if (falling == null || !falling.applies(player)) {
            return gravity;
        }
        if (!falling.fallDamage()) {
            player.fallDistance = 0;
        }
        return falling.gravity() != null ? falling.gravity().evaluate(player) : gravity;
    }

    @Inject(method = "onClimbable()Z", at = @At("HEAD"), cancellable = true)
    private void creraces$miniClimbable(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        BlockPos pos = entity.blockPosition();
        if (entity.level().getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            // Check around the entity as well, for thin ladders and vines
            double r = 0.1;
            if (creraces$checkGridClimbable(entity, pos, mini, 0, 0)
                    || creraces$checkGridClimbable(entity, pos, mini, r, 0)
                    || creraces$checkGridClimbable(entity, pos, mini, -r, 0)
                    || creraces$checkGridClimbable(entity, pos, mini, 0, r)
                    || creraces$checkGridClimbable(entity, pos, mini, 0, -r)) {
                cir.setReturnValue(true);
            }
        }
    }

    @Unique
    private boolean creraces$checkGridClimbable(LivingEntity entity, BlockPos hostPos,
            MiniBlockEntity mini, double ox, double oz) {
        // At the feet, half a block and a block up. clampSlot wraps the last one around to the same slot as the feet
        double x = entity.getX() + ox;
        double y = entity.getY();
        double z = entity.getZ() + oz;

        return creraces$isClimbableAt(hostPos, mini, x, y, z)
                || creraces$isClimbableAt(hostPos, mini, x, y + 0.5, z)
                || creraces$isClimbableAt(hostPos, mini, x, y + 1.0, z);
    }

    @Unique
    private boolean creraces$isClimbableAt(BlockPos hostPos, MiniBlockEntity mini, double x,
            double y, double z) {
        int sx = MiniBlockEntity.clampSlot(x - hostPos.getX());
        int sy = MiniBlockEntity.clampSlot(y - hostPos.getY());
        int sz = MiniBlockEntity.clampSlot(z - hostPos.getZ());
        BlockState slotState = mini.getSlot(sx, sy, sz);
        return slotState.is(BlockTags.CLIMBABLE) || slotState.getBlock() instanceof VineBlock;
    }

    @Inject(method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", at = @At("HEAD"),
            cancellable = true)
    private void creraces$lolDamageReduction(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (amount <= 0)
            return;
        LivingEntity victim = (LivingEntity) (Object) this;
        float modifiedAmount = amount;
        boolean applied = false;

        if (source.getEntity() instanceof LivingEntity attacker) {
            if (source.is(ModDamageTags.IS_PHYSICAL)) {
                double armor = CombatAttributes.getArmor(victim);
                double toughness = victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                double pierce = CombatAttributes.getArmorPierce(attacker);
                double shred = CombatAttributes.getArmorShred(attacker);

                // Each point of toughness lowers pierce and shred by 2%, up to 60%. Adapted from
                // Apothic Attributes by Shadows_of_Fire, MIT License
                // (META-INF/licenses/apothic_attributes.txt).
                double penEff = Math.max(0.4, 1.0 - (toughness * 0.02));
                double effectiveArmor = (armor * (1.0 - (shred * penEff))) - (pierce * penEff);

                if (effectiveArmor > 0) {
                    modifiedAmount *= (float) (100.0 / (100.0 + effectiveArmor));
                }
                applied = true;
            } else if (source.is(ModDamageTags.IS_MAGIC)) {
                double mr = CombatAttributes.getMagicResist(victim);
                double pierce = CombatAttributes.getMagicPierce(attacker);
                double shred = CombatAttributes.getMagicShred(attacker);

                double effectiveMR = (mr * (1.0 - shred)) - pierce;
                if (effectiveMR > 0) {
                    modifiedAmount *= (float) (100.0 / (100.0 + effectiveMR));
                }
                applied = true;
            }
        } else if (source.is(ModDamageTags.IS_MAGIC)) {
            // Without an attacker, e.g. from a potion
            double mr = CombatAttributes.getMagicResist(victim);
            if (mr > 0) {
                modifiedAmount *= (float) (100.0 / (100.0 + mr));
            }
            applied = true;
        }

        try {
            float defScale = ScaleTypes.DEFENSE.getScaleData(victim).getScale();
            if (defScale != 1.0f && defScale > 0) {
                modifiedAmount /= defScale;
                // Pehkui's defense applies even without armor or magic resist
                applied = true;
            }
        } catch (Throwable pehkuiMissing) {
            // No Pehkui
        }

        if (applied) {
            cir.setReturnValue(modifiedAmount);
        }
    }

    @Unique
    private boolean creraces$isServant(LivingEntity entity) {
        return ((IPersistentDataAccessor) entity).creraces$getPersistentData().contains("creraces:servant_of");
    }

    /** Arrows from a servant heal other servants of the same owner. Both also stop targeting each other. */
    @Unique
    private void creraces$healBlockedServantFire(LivingEntity victim, LivingEntity attacker, float amount) {
        if (attacker instanceof Mob attackerMob && attackerMob.getTarget() == victim) {
            attackerMob.setTarget(null);
        }
        if (victim instanceof Mob victimMob && victimMob.getTarget() == attacker) {
            victimMob.setTarget(null);
        }

        if (amount <= 0 || !(victim instanceof Mob) || !creraces$isServant(victim))
            return;

        Player victimOwner = CombatUtils.getRootOwner(victim);
        Player attackerOwner = CombatUtils.getRootOwner(attacker);
        if (victimOwner == null || attackerOwner == null || !victimOwner.getUUID().equals(attackerOwner.getUUID()))
            return;

        victim.heal(amount);
    }

    @Inject(method = "getVisibilityPercent", at = @At("HEAD"), cancellable = true)
    private void creraces$trueInvisibilityVisibility(Entity viewer, CallbackInfoReturnable<Double> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (ModMobEffects.isInvisible(entity)) {
            cir.setReturnValue(0.0);
        }
    }

    // Also in PlayerMixin, as Player overrides this method
    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
    private float creraces$applyShields(float amount, ServerLevel level, DamageSource source) {
        return ShieldEffect.absorb((LivingEntity) (Object) this, source, amount);
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$blockNegatedEffect(
            MobEffectInstance effectInstance,
            @Nullable Entity source,
            CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof Player player))
            return;
        Identifier effectId = BuiltInRegistries.MOB_EFFECT.getKey(effectInstance.getEffect().value());
        if (effectId == null)
            return;
        // negate_effects, or not in allowed_effects
        if (RaceUtils.isImmuneToEffect(player, effectId)) {
            cir.setReturnValue(false);
        }
    }

    // MobEffect has no entity for this, so reset pace and size here
    @Inject(method = "onEffectsRemoved", at = @At("TAIL"))
    private void creraces$resetFairyDust(Collection<MobEffectInstance> effects, CallbackInfo ci) {
        for (MobEffectInstance effect : effects) {
            if (effect.getEffect().value() instanceof FairyDustEffect) {
                FairyDustEffect.reset((LivingEntity) (Object) this);
            } else if (effect.getEffect().value() instanceof SugarRushEffect) {
                SugarRushEffect.reset((LivingEntity) (Object) this);
            } else if (effect.getEffect().value() instanceof SizeShiftEffect) {
                SizeShiftEffect.reset((LivingEntity) (Object) this);
            }
        }
    }

    // Immunities, inverted healing and underwater breathing also check the types a player counts as
    @WrapOperation(method = { "canBeAffected", "isInvertedHealAndHarm", "canBreatheUnderwater" },
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean creraces$checkStandInTypes(LivingEntity self, TagKey<EntityType<?>> tag,
            Operation<Boolean> original) {
        return original.call(self, tag) || StandInEntityTypes.standInIs(self, tag);
    }

    // 0.02F is the speed in both water and lava
    @ModifyConstant(method = { "travelInWater", "travelInLava" }, constant = @Constant(floatValue = 0.02f))
    private float creraces$applyLiquidSpeedMultiplier(float constant) {
        if ((Object) this instanceof Player player) {
            return constant * (float) RacePassives.of(player).liquidSpeedMultiplier().evaluate(player);
        }
        return constant;
    }

    /** Deaths by #creraces:smelts_loot count as burning for the loot table, which cooks the drops. */
    @WrapOperation(method = "dropAllDeathLoot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
    private void creraces$smeltLoot(LivingEntity self, ServerLevel level, DamageSource source, boolean hitByPlayer,
            Operation<Void> original) {
        if (!source.is(ModDamageTags.SMELTS_LOOT) || self.getRemainingFireTicks() > 0) {
            original.call(self, level, source, hitByPlayer);
            return;
        }
        self.setRemainingFireTicks(1);
        try {
            original.call(self, level, source, hitByPlayer);
        } finally {
            self.setRemainingFireTicks(0);
        }
    }

    // See EntityMixin.creraces$taxLootStack
    @Inject(method = "dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V",
            at = @At("HEAD"))
    private void creraces$beginTaxing(ServerLevel level, DamageSource source, boolean hitByPlayer, CallbackInfo ci) {
        TaxingDrops.begin((LivingEntity) (Object) this, source);
    }

    @Inject(method = "dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V",
            at = @At("RETURN"))
    private void creraces$endTaxing(ServerLevel level, DamageSource source, boolean hitByPlayer, CallbackInfo ci) {
        TaxingDrops.end();
    }
}
