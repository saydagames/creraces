package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.capability.PlayerVariables;
import mc.sayda.creraces.effect.ShieldEffect;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AttackCharge;
import mc.sayda.creraces.engine.Breathing;
import mc.sayda.creraces.engine.EntitySets;
import mc.sayda.creraces.engine.ManagedModifier;
import mc.sayda.creraces.item.CommandingStaffItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.race.ResourceTicker;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.spellcraft.SpellBook;
import mc.sayda.creraces.util.CriticalStrikes;
import mc.sayda.creraces.util.ItemNbt;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Mixin(Player.class)
public class PlayerMixin implements IPlayerVariables {
    @Unique
    private final PlayerVariables creraces$variables = new PlayerVariables();

    @Inject(method = "tick", at = @At("TAIL"))
    private void creraces$tick(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        // Only the client, IncidentResolver.onIncidentTick already does this on the server
        if (!player.level().isClientSide()) {
            creraces$handleStaffPreselection(player);
            return;
        }
        ResourceTicker.tick(player);
    }

    /** For attack_charged, before vanilla resets the meter. */
    @Inject(method = "attack", at = @At("HEAD"))
    private void creraces$rememberAttackCharge(Entity target, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide()) {
            AttackCharge.remember(player);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void creraces$cancelAttack(Entity target, CallbackInfo ci) {
        if (creraces$isRestrained((Player) (Object) this)) {
            ci.cancel();
        }
    }

    // Whether the player is out of water, for the turtle helmet. NeoForge asks its fluid types, so
    // only one of these exists on each loader
    @Group(name = "creraces$turtleHelmetWater", min = 1, max = 1)
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean creraces$turtleHelmetWater(boolean eyesInWater) {
        return Breathing.turtleHelmetSeesWater((Player) (Object) this, eyesInWater);
    }

    @Group(name = "creraces$turtleHelmetWater", min = 1, max = 1)
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/"
            + "EntityFluidInteraction;isEyeInFluidMatching(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/neoforged/neoforge/fluids/InFluidPredicate;)Z"))
    private boolean creraces$turtleHelmetWaterByType(boolean eyesInWater) {
        return Breathing.turtleHelmetSeesWater((Player) (Object) this, eyesInWater);
    }

    /** 1.5F is only used for jump crits. */
    @ModifyConstant(method = "attack", constant = @Constant(floatValue = 1.5f))
    private float creraces$jumpCritDamage(float vanilla) {
        return CriticalStrikes.jumpCritMultiplier((Player) (Object) this, vanilla);
    }

    /** Player overrides LivingEntity.actuallyHurt, so shields are needed here too. */
    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
    private float creraces$applyPlayerShields(float amount, ServerLevel level, DamageSource source) {
        return ShieldEffect.absorb((Player) (Object) this, source, amount);
    }

    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private void creraces$canEatWhenFull(boolean ignoreHunger, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        ItemStack stack = player.getUseItem();
        if (stack.isEmpty()) {
            stack = player.getMainHandItem();
            if (stack.get(DataComponents.FOOD) == null)
                stack = player.getOffhandItem();
        }
        if (RaceUtils.isFoodBlocked(player, stack)) {
            cir.setReturnValue(false);
        } else if (RacePassives.of(player).canEatWhenFull()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void creraces$cancelInteraction(Entity target, InteractionHand hand, Vec3 location,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (creraces$isRestrained((Player) (Object) this)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    /** Stunned, disarmed or frozen. */
    @Unique
    private static boolean creraces$isRestrained(Player player) {
        return player.hasEffect(ModMobEffects.STUNNED)
                || player.hasEffect(ModMobEffects.DISARMED)
                || player.hasEffect(ModMobEffects.FROZEN);
    }

    @Inject(method = "createAttributes", at = @At("RETURN"))
    private static void creraces$createAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        // Not through a loader event, to have the same code everywhere
        try {
            AttributeSupplier.Builder builder = cir.getReturnValue();
            @SuppressWarnings("unchecked")
            Holder<Attribute>[] attributes = new Holder[] {
                    ModAttributes.MAX_MANA,
                    ModAttributes.MAX_RAGE,
                    ModAttributes.MAX_ENERGY,
                    ModAttributes.MAX_GRIT,
                    ModAttributes.ABILITY_POWER,
                    ModAttributes.ATTACK_DAMAGE,
                    ModAttributes.CRIT_RATE,
                    ModAttributes.CRIT_DAMAGE,
                    ModAttributes.ABILITY_HASTE,
                    ModAttributes.MANA_REGEN,
                    ModAttributes.ENERGY_REGEN,
                    ModAttributes.GRIT_DECAY,
                    ModAttributes.RAGE_DECAY,
                    ModAttributes.DOUBLE_JUMP,
                    ModAttributes.HEALING_RECEIVED,
                    ModAttributes.ARMOR_PIERCE,
                    ModAttributes.ARMOR_SHRED,
                    ModAttributes.MAGIC_RESIST,
                    ModAttributes.MAGIC_PIERCE,
                    ModAttributes.MAGIC_SHRED,
                    ModAttributes.SPELL_BALANCE
            };
            for (Holder<Attribute> attribute : attributes) {
                // Null until the attribute is registered. BootstrapMixin does that early on Fabric
                if (attribute != null)
                    builder.add(attribute);
            }
        } catch (Exception e) {
            CreRaces.LOGGER.error(
                    "Failed to add custom attributes to Player.createAttributes: {}", e.getMessage());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void creraces$readAdditionalSaveData(ValueInput input, CallbackInfo ci) {
        input.read("creraces:data", CompoundTag.CODEC).ifPresent(this::deserialize);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void creraces$addAdditionalSaveData(ValueOutput output, CallbackInfo ci) {
        output.store("creraces:data", CompoundTag.CODEC, this.serialize());
    }

    @Override
    public Identifier getRace() {
        return creraces$variables.getRace();
    }

    @Override
    public void setRace(Identifier race) {
        creraces$variables.setRace(race);
    }

    @Override
    public boolean hasChosenRace() {
        return creraces$variables.hasChosenRace();
    }

    @Override
    public void setHasChosenRace(boolean hasChosen) {
        creraces$variables.setHasChosenRace(hasChosen);
    }

    @Override
    public double getKarma() {
        return creraces$variables.getKarma();
    }

    @Override
    public void setKarma(double karma) {
        creraces$variables.setKarma(karma);
    }

    @Override
    public double getAp() {
        var attr = ModAttributes.ABILITY_POWER;
        return attr != null ? ((Player) (Object) this).getAttributeValue(attr) : 0.0;
    }

    @Override
    public void setAp(double ap) {
        var attr = ModAttributes.ABILITY_POWER;
        if (attr != null) {
            var inst = ((Player) (Object) this).getAttribute(attr);
            if (inst != null)
                inst.setBaseValue(ap);
        }
    }

    @Override
    public double getAd() {
        var attr = ModAttributes.ATTACK_DAMAGE;
        return attr != null ? ((Player) (Object) this).getAttributeValue(attr) : 0.0;
    }

    @Override
    public void setAd(double ad) {
        var attr = ModAttributes.ATTACK_DAMAGE;
        if (attr != null) {
            var inst = ((Player) (Object) this).getAttribute(attr);
            if (inst != null)
                inst.setBaseValue(ad);
        }
    }

    @Override
    public double getAh() {
        var attr = ModAttributes.resolve(ModAttributes.ABILITY_HASTE);
        if (attr != null) {
            double val = ((Player) (Object) this).getAttributeValue(attr);
            if (ModAttributes.isPercentAttribute(attr))
                return val * 100.0;
            return val;
        }
        return 0.0;
    }

    @Override
    public void setAh(double ah) {
        var attr = ModAttributes.resolve(ModAttributes.ABILITY_HASTE);
        if (attr != null) {
            var inst = ((Player) (Object) this).getAttribute(attr);
            if (inst != null) {
                if (ModAttributes.isPercentAttribute(attr))
                    inst.setBaseValue(ah / 100.0);
                else
                    inst.setBaseValue(ah);
            }
        }
    }

    @Override
    public double getCr() {
        var attr = ModAttributes.resolve(ModAttributes.CRIT_RATE);
        if (attr != null) {
            double val = ((Player) (Object) this).getAttributeValue(attr);
            if (ModAttributes.isPercentAttribute(attr))
                return val * 100.0;
            return val;
        }
        return 0.0;
    }

    @Override
    public void setCr(double cr) {
        var attr = ModAttributes.resolve(ModAttributes.CRIT_RATE);
        if (attr != null) {
            var inst = ((Player) (Object) this).getAttribute(attr);
            if (inst != null) {
                if (ModAttributes.isPercentAttribute(attr))
                    inst.setBaseValue(cr / 100.0);
                else
                    inst.setBaseValue(cr);
            }
        }
    }

    @Override
    public double getCoins() {
        return creraces$variables.getCoins();
    }

    @Override
    public void setCoins(double coins) {
        creraces$variables.setCoins(coins);
    }

    @Override
    public double getFaith() {
        return creraces$variables.getFaith();
    }

    @Override
    public void setFaith(double faith) {
        creraces$variables.setFaith(faith);
    }

    @Override
    public long getRaceAgeTicks() {
        return creraces$variables.getRaceAgeTicks();
    }

    @Override
    public void setRaceAgeTicks(long ticks) {
        creraces$variables.setRaceAgeTicks(ticks);
    }

    @Override
    public long getLastDay() {
        return creraces$variables.getLastDay();
    }

    @Override
    public void setLastDay(long day) {
        creraces$variables.setLastDay(day);
    }

    @Override
    public double getMana() {
        return creraces$variables.getMana();
    }

    @Override
    public void setMana(double mana) {
        creraces$variables.setMana(mana);
    }

    @Override
    public double getRage() {
        return creraces$variables.getRage();
    }

    @Override
    public void setRage(double rage) {
        creraces$variables.setRage(rage);
    }

    @Override
    public double getEnergy() {
        return creraces$variables.getEnergy();
    }

    @Override
    public void setEnergy(double energy) {
        creraces$variables.setEnergy(energy);
    }

    @Override
    public double getGrit() {
        return creraces$variables.getGrit();
    }

    @Override
    public void setGrit(double grit) {
        creraces$variables.setGrit(grit);
    }

    @Override
    public double getSoul() {
        return creraces$variables.getSoul();
    }

    @Override
    public void setSoul(double soul) {
        creraces$variables.setSoul(soul);
    }

    @Override
    public double getPassiveCooldown() {
        return creraces$variables.getPassiveCooldown();
    }

    @Override
    public void setPassiveCooldown(double ticks) {
        creraces$variables.setPassiveCooldown(ticks);
    }

    @Override
    public Map<Identifier, Integer> getCooldowns() {
        return creraces$variables.getCooldowns();
    }

    @Override
    public void setCooldown(Identifier abilityId, int ticks) {
        creraces$variables.setCooldown(abilityId, ticks);
    }

    @Override
    public int getCooldown(Identifier abilityId) {
        return creraces$variables.getCooldown(abilityId);
    }

    @Override
    public void sakuyaTimeControl() {
        creraces$variables.sakuyaTimeControl();
    }

    @Override
    public Set<Identifier> getUnlockedAbilities() {
        return creraces$variables.getUnlockedAbilities();
    }

    @Override
    public void unlockAbility(Identifier abilityId) {
        creraces$variables.unlockAbility(abilityId);
    }

    @Override
    public void revokeAbility(Identifier abilityId) {
        creraces$variables.revokeAbility(abilityId);
    }

    @Override
    public boolean isAbilityUnlocked(Identifier abilityId) {
        return creraces$variables.isAbilityUnlocked(abilityId);
    }

    @Override
    public Map<AbilitySlot, Identifier> getEquippedAbilities() {
        return creraces$variables.getEquippedAbilities();
    }

    @Override
    public void equipAbility(AbilitySlot slot, Identifier abilityId) {
        creraces$variables.equipAbility(slot, abilityId);
    }

    @Override
    public Identifier getAbilityInSlot(AbilitySlot slot) {
        return creraces$variables.getAbilityInSlot(slot);
    }

    @Override
    public void fantasySealReset() {
        creraces$variables.fantasySealReset();
    }

    @Override
    public Map<String, String> getCustomizations() {
        return creraces$variables.getCustomizations();
    }

    @Override
    public Set<String> getRacialAddons() {
        return creraces$variables.getRacialAddons();
    }

    @Override
    public Set<String> getGrantedPassives() {
        return creraces$variables.getGrantedPassives();
    }

    @Override
    public Set<Identifier> getHeldItemPowers() {
        return creraces$variables.getHeldItemPowers();
    }

    @Override
    public void setCustomization(String key, String value) {
        creraces$variables.setCustomization(key, value);
    }

    @Override
    public String getCustomization(String key) {
        return creraces$variables.getCustomization(key);
    }

    @Override
    public double getPersistentState(Identifier id) {
        return creraces$variables.getPersistentState(id);
    }

    @Override
    public void setPersistentState(Identifier id, double value) {
        creraces$variables.setPersistentState(id, value);
    }

    @Override
    public void setStatePersistent(Identifier id, boolean persistent) {
        creraces$variables.setStatePersistent(id, persistent);
    }

    @Override
    public boolean isStatePersistent(Identifier id) {
        return creraces$variables.isStatePersistent(id);
    }

    @Override
    public AbilitySlot getSlotForAbility(Identifier abilityId) {
        return creraces$variables.getSlotForAbility(abilityId);
    }

    @Override
    public boolean isMorphed() {
        return creraces$variables.isMorphed();
    }

    @Override
    public void setMorphed(boolean morphed) {
        creraces$variables.setMorphed(morphed);
    }

    @Override
    public UUID getTeamId() {
        return creraces$variables.getTeamId();
    }

    @Override
    public void setTeamId(UUID teamId) {
        creraces$variables.setTeamId(teamId);
    }

    @Override
    public String getTeamName() {
        return creraces$variables.getTeamName();
    }

    @Override
    public void setTeamName(String teamName) {
        creraces$variables.setTeamName(teamName);
    }

    @Override
    public int getGState() {
        return creraces$variables.getGState();
    }

    @Override
    public void setGState(int state) {
        creraces$variables.setGState(state);
    }

    @Override
    public int getGStatePreference() {
        return creraces$variables.getGStatePreference();
    }

    @Override
    public void setGStatePreference(int preference) {
        creraces$variables.setGStatePreference(preference);
    }

    @Override
    public boolean hasPocket() {
        return creraces$variables.hasPocket();
    }

    @Override
    public void setHasPocket(boolean hasPocket) {
        creraces$variables.setHasPocket(hasPocket);
    }

    @Override
    public double getPocketSize() {
        return creraces$variables.getPocketSize();
    }

    @Override
    public void setPocketSize(double size) {
        creraces$variables.setPocketSize(size);
    }

    @Override
    public int getPocketIndex() {
        return creraces$variables.getPocketIndex();
    }

    @Override
    public void setPocketIndex(int index) {
        creraces$variables.setPocketIndex(index);
    }

    @Override
    public Set<UUID> getPocketInvitations() {
        return creraces$variables.getPocketInvitations();
    }

    @Override
    public void inviteToPocket(UUID uuid) {
        creraces$variables.inviteToPocket(uuid);
    }

    @Override
    public void revokePocketInvitation(UUID uuid) {
        creraces$variables.revokePocketInvitation(uuid);
    }

    @Override
    public double getPocketX() {
        return creraces$variables.getPocketX();
    }

    @Override
    public void setPocketX(double x) {
        creraces$variables.setPocketX(x);
    }

    @Override
    public double getPocketY() {
        return creraces$variables.getPocketY();
    }

    @Override
    public void setPocketY(double y) {
        creraces$variables.setPocketY(y);
    }

    @Override
    public double getPocketZ() {
        return creraces$variables.getPocketZ();
    }

    @Override
    public void setPocketZ(double z) {
        creraces$variables.setPocketZ(z);
    }

    @Override
    public double getPocketSpawnX() {
        return creraces$variables.getPocketSpawnX();
    }

    @Override
    public void setPocketSpawnX(double x) {
        creraces$variables.setPocketSpawnX(x);
    }

    @Override
    public double getPocketSpawnY() {
        return creraces$variables.getPocketSpawnY();
    }

    @Override
    public void setPocketSpawnY(double y) {
        creraces$variables.setPocketSpawnY(y);
    }

    @Override
    public double getPocketSpawnZ() {
        return creraces$variables.getPocketSpawnZ();
    }

    @Override
    public void setPocketSpawnZ(double z) {
        creraces$variables.setPocketSpawnZ(z);
    }

    @Override
    public double getReturnX() {
        return creraces$variables.getReturnX();
    }

    @Override
    public void setReturnX(double x) {
        creraces$variables.setReturnX(x);
    }

    @Override
    public double getReturnY() {
        return creraces$variables.getReturnY();
    }

    @Override
    public void setReturnY(double y) {
        creraces$variables.setReturnY(y);
    }

    @Override
    public double getReturnZ() {
        return creraces$variables.getReturnZ();
    }

    @Override
    public void setReturnZ(double z) {
        creraces$variables.setReturnZ(z);
    }

    @Override
    public String getReturnDim() {
        return creraces$variables.getReturnDim();
    }

    @Override
    public void setReturnDim(String dim) {
        creraces$variables.setReturnDim(dim);
    }

    @Override
    public boolean isInSpiritRealm() {
        return creraces$variables.isInSpiritRealm();
    }

    @Override
    public void setInSpiritRealm(boolean inSpiritRealm) {
        creraces$variables.setInSpiritRealm(inSpiritRealm);
    }

    @Override
    public boolean isMiniBuild() {
        return creraces$variables.isMiniBuild();
    }

    @Override
    public void setMiniBuild(boolean miniBuild) {
        creraces$variables.setMiniBuild(miniBuild);
    }

    @Override
    public boolean isMiniBuildFullScale() {
        return creraces$variables.isMiniBuildFullScale();
    }

    @Override
    public void setMiniBuildFullScale(boolean fullScale) {
        creraces$variables.setMiniBuildFullScale(fullScale);
    }

    @Override
    public boolean isLargeBuild() {
        return creraces$variables.isLargeBuild();
    }

    @Override
    public void setLargeBuild(boolean largeBuild) {
        creraces$variables.setLargeBuild(largeBuild);
    }

    @Override
    public boolean isLargeMine() {
        return creraces$variables.isLargeMine();
    }

    @Override
    public void setLargeMine(boolean largeMine) {
        creraces$variables.setLargeMine(largeMine);
    }

    @Override
    public boolean isUndead() {
        return creraces$variables.isUndead();
    }

    @Override
    public void setUndead(boolean undead) {
        creraces$variables.setUndead(undead);
    }

    @Override
    public boolean isAquatic() {
        return creraces$variables.isAquatic();
    }

    @Override
    public void setAquatic(boolean aquatic) {
        creraces$variables.setAquatic(aquatic);
    }

    @Override
    public boolean isSpirit() {
        return creraces$variables.isSpirit();
    }

    @Override
    public void setSpirit(boolean spirit) {
        creraces$variables.setSpirit(spirit);
    }

    @Override
    public boolean isMini() {
        return creraces$variables.isMini();
    }

    @Override
    public void setMini(boolean mini) {
        creraces$variables.setMini(mini);
    }

    @Override
    public boolean isLarge() {
        return creraces$variables.isLarge();
    }

    @Override
    public void setLarge(boolean large) {
        creraces$variables.setLarge(large);
    }

    @Override
    public String getShoulderSeat() {
        return creraces$variables.getShoulderSeat();
    }

    @Override
    public void setShoulderSeat(String seat) {
        creraces$variables.setShoulderSeat(seat);
    }

    @Override
    public boolean isAbilityActive() {
        return creraces$variables.isAbilityActive();
    }

    @Override
    public void setAbilityActive(boolean active) {
        creraces$variables.setAbilityActive(active);
    }

    @Override
    public Identifier getActiveAbility() {
        return creraces$variables.getActiveAbility();
    }

    @Override
    public void setActiveAbility(Identifier abilityId) {
        creraces$variables.setActiveAbility(abilityId);
    }

    @Override
    public int getActiveAbilityDuration() {
        return creraces$variables.getActiveAbilityDuration();
    }

    @Override
    public void setActiveAbilityDuration(int ticks) {
        creraces$variables.setActiveAbilityDuration(ticks);
    }

    @Override
    public double getActiveAbilityDrain() {
        return creraces$variables.getActiveAbilityDrain();
    }

    @Override
    public void setActiveAbilityDrain(double drain) {
        creraces$variables.setActiveAbilityDrain(drain);
    }

    @Override
    public CompoundTag serialize() {
        return creraces$variables.serialize();
    }

    @Override
    public long getResourceTimer() {
        return creraces$variables.getResourceTimer();
    }

    @Override
    public void setResourceTimer(long ticks) {
        creraces$variables.setResourceTimer(ticks);
    }

    @Override
    public void deserialize(CompoundTag tag) {
        creraces$variables.deserialize(tag);
    }

    @Override
    public Map<Identifier, Integer> getTraitTimers() {
        return this.creraces$variables.getTraitTimers();
    }

    @Override
    public void setTraitTimer(Identifier id, int ticks) {
        this.creraces$variables.setTraitTimer(id, ticks);
    }

    @Override
    public void resetOnDeath() {
        creraces$variables.resetOnDeath();
        ActionRegistry.cleanup((Player) (Object) this);
    }

    @Override
    public void sync(Player player) {
        BoundaryHandler.resyncVariables((Player) (Object) this, player);
    }

    @Override
    public Collection<ManagedModifier> getManagedModifiers() {
        return creraces$variables.getManagedModifiers();
    }

    @Override
    public int getAbilityLevel(Identifier abilityId) {
        return creraces$variables.getAbilityLevel(abilityId);
    }

    @Override
    public void setAbilityLevel(Identifier abilityId, int level) {
        creraces$variables.setAbilityLevel(abilityId, level);
    }

    @Override
    public Optional<ManagedModifier> getManagedModifier(Identifier id) {
        return creraces$variables.getManagedModifier(id);
    }

    @Override
    public void addManagedModifier(ManagedModifier mod) {
        creraces$variables.addManagedModifier(mod);
    }

    @Override
    public void removeManagedModifier(Identifier id) {
        creraces$variables.removeManagedModifier(id);
    }

    @Override
    public void clearManagedModifiers() {
        creraces$variables.clearManagedModifiers();
    }

    @Override
    public SpellBook getSpellBook() {
        return creraces$variables.getSpellBook();
    }

    @Override
    public EntitySets getEntitySets() {
        return creraces$variables.getEntitySets();
    }

    /** Applies the commanding staff's new mode once the player stops sneaking. */
    @Unique
    private void creraces$handleStaffPreselection(Player player) {
        if (player.isShiftKeyDown())
            return;

        creraces$checkAndActivateStaff(player, player.getMainHandItem());
        creraces$checkAndActivateStaff(player, player.getOffhandItem());
    }

    @Unique
    private void creraces$checkAndActivateStaff(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof CommandingStaffItem))
            return;

        CompoundTag tag = ItemNbt.get(stack);
        if (tag.contains("PendingMode")) {
            String activatedMode = tag.getStringOr("PendingMode", "");
            ItemNbt.mutate(stack, t -> {
                t.putString("CommandMode", activatedMode);
                t.remove("PendingMode");
            });

            MutableComponent modeName = switch (activatedMode) {
                case "follow" -> Component.translatable("msg.creraces.mode_follow").withStyle(ChatFormatting.GREEN);
                case "move" -> Component.translatable("msg.creraces.mode_move").withStyle(ChatFormatting.AQUA);
                case "attack" -> Component.translatable("msg.creraces.mode_attack").withStyle(ChatFormatting.RED);
                case "free" -> Component.translatable("msg.creraces.mode_free").withStyle(ChatFormatting.YELLOW);
                default -> Component.translatable("msg.creraces.mode_unknown");
            };

            player.sendOverlayMessage(Component.translatable("msg.creraces.staff_activated", modeName));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.5f, 0.5f);

            if (player.level() instanceof ServerLevel serverLevel) {
                SimpleParticleType particle = switch (activatedMode) {
                    case "follow" -> ParticleTypes.HAPPY_VILLAGER;
                    case "move" -> ParticleTypes.SOUL;
                    case "attack" -> ParticleTypes.SOUL_FIRE_FLAME;
                    case "free" -> ParticleTypes.GLOW;
                    default -> ParticleTypes.SOUL;
                };
                serverLevel.sendParticles(particle, player.getX(), player.getY() + 2.5, player.getZ(),
                        10, 0.4, 0.4, 0.4, 0.05);
            }
        }
    }
}
