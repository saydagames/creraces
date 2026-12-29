package mc.sayda.creraces.capability;

import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.EntitySets;
import mc.sayda.creraces.engine.ManagedModifier;
import mc.sayda.creraces.spellcraft.SpellBook;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Everything CreRaces stores on a player. */
public interface IPlayerVariables extends ISerializableData {
    ResourceLocation getRace();

    void setRace(ResourceLocation race);

    boolean hasChosenRace();

    void setHasChosenRace(boolean hasChosen);

    double getKarma();

    void setKarma(double karma);

    double getAp();

    void setAp(double ap);

    double getAd();

    double getAh();

    double getCr();

    void setAd(double ad);

    void setAh(double ah);

    void setCr(double cr);

    double getCoins();

    void setCoins(double coins);

    double getFaith();

    void setFaith(double faith);

    /** Online ticks as the current race, read in days as race:age. */
    long getRaceAgeTicks();

    void setRaceAgeTicks(long ticks);

    long NO_DAY = Long.MIN_VALUE;

    /** NO_DAY until the first check after joining. Not saved. */
    long getLastDay();

    void setLastDay(long day);

    double getMana();

    void setMana(double mana);

    double getRage();

    void setRage(double rage);

    double getEnergy();

    void setEnergy(double energy);

    double getGrit();

    void setGrit(double grit);

    double getSoul();

    void setSoul(double soul);

    double getPassiveCooldown();

    void setPassiveCooldown(double ticks);

    Map<ResourceLocation, Integer> getCooldowns();

    void setCooldown(ResourceLocation abilityId, int ticks);

    boolean isAbilityActive();

    void setAbilityActive(boolean active);

    ResourceLocation getActiveAbility();

    void setActiveAbility(ResourceLocation abilityId);

    int getActiveAbilityDuration();

    void setActiveAbilityDuration(int ticks);

    double getActiveAbilityDrain();

    void setActiveAbilityDrain(double drain);

    int getCooldown(ResourceLocation abilityId);

    void sakuyaTimeControl();

    Set<ResourceLocation> getUnlockedAbilities();

    void unlockAbility(ResourceLocation abilityId);

    void revokeAbility(ResourceLocation abilityId);

    boolean isAbilityUnlocked(ResourceLocation abilityId);

    int getAbilityLevel(ResourceLocation abilityId);

    void setAbilityLevel(ResourceLocation abilityId, int level);

    Map<AbilitySlot, ResourceLocation> getEquippedAbilities();

    void equipAbility(AbilitySlot slot, ResourceLocation abilityId);

    ResourceLocation getAbilityInSlot(AbilitySlot slot);

    void fantasySealReset();

    Map<String, String> getCustomizations();

    /** Twilight Lib addons added by this mod. */
    Set<String> getRacialAddons();

    /** The creraces:passives traits that were active at the last check, see RacePassives. */
    Set<String> getGrantedPassives();

    /** Powers from equipment at the last check, see ItemPowerTracker. Kept through death and race changes. */
    Set<ResourceLocation> getHeldItemPowers();

    void setCustomization(String key, String value);

    String getCustomization(String key);

    double getPersistentState(ResourceLocation id);

    void setPersistentState(ResourceLocation id, double value);

    /** Persistent states survive death. */
    void setStatePersistent(ResourceLocation id, boolean persistent);

    boolean isStatePersistent(ResourceLocation id);

    AbilitySlot getSlotForAbility(ResourceLocation abilityId);

    boolean isMorphed();

    void setMorphed(boolean morphed);

    UUID getTeamId();

    void setTeamId(UUID teamId);

    String getTeamName();

    void setTeamName(String teamName);

    int getGState();

    void setGState(int state);

    /** GState.MASCULINE or FEMININE, used by Automatic when the race allows both. */
    int getGStatePreference();

    void setGStatePreference(int preference);

    boolean hasPocket();

    void setHasPocket(boolean hasPocket);

    double getPocketSize();

    void setPocketSize(double size);

    int getPocketIndex();

    void setPocketIndex(int index);

    Set<UUID> getPocketInvitations();

    void inviteToPocket(UUID uuid);

    void revokePocketInvitation(UUID uuid);

    double getPocketX();

    void setPocketX(double x);

    double getPocketY();

    void setPocketY(double y);

    double getPocketZ();

    void setPocketZ(double z);

    double getPocketSpawnX();

    void setPocketSpawnX(double x);

    double getPocketSpawnY();

    void setPocketSpawnY(double y);

    double getPocketSpawnZ();

    void setPocketSpawnZ(double z);

    double getReturnX();

    void setReturnX(double x);

    double getReturnY();

    void setReturnY(double y);

    double getReturnZ();

    void setReturnZ(double z);

    String getReturnDim();

    void setReturnDim(String dim);

    boolean isInSpiritRealm();

    void setInSpiritRealm(boolean inSpiritRealm);

    boolean isMiniBuild();

    void setMiniBuild(boolean miniBuild);

    /** Mini Build: Special, which shows full-size textures. */
    boolean isMiniBuildFullScale();

    void setMiniBuildFullScale(boolean fullScale);

    /** Placed blocks fill a 2×2×2 cell. */
    boolean isLargeBuild();

    void setLargeBuild(boolean largeBuild);

    /** Digging mines a whole 2×2×2 cell, see LargeMining. */
    boolean isLargeMine();

    void setLargeMine(boolean largeMine);

    boolean isUndead();

    void setUndead(boolean undead);

    boolean isAquatic();

    void setAquatic(boolean aquatic);

    boolean isSpirit();

    void setSpirit(boolean spirit);

    boolean isMini();

    void setMini(boolean mini);

    boolean isLarge();

    void setLarge(boolean large);

    /** "head", "left_shoulder", "right_shoulder" or "". */
    String getShoulderSeat();

    void setShoulderSeat(String seat);

    Map<ResourceLocation, Integer> getTraitTimers();

    void setTraitTimer(ResourceLocation id, int ticks);

    long getResourceTimer();

    void setResourceTimer(long ticks);

    void resetOnDeath();

    // Checked again on their own interval by AttributeIncidents
    Collection<ManagedModifier> getManagedModifiers();

    Optional<ManagedModifier> getManagedModifier(ResourceLocation id);

    void addManagedModifier(ManagedModifier mod);

    void removeManagedModifier(ResourceLocation id);

    void clearManagedModifiers();

    SpellBook getSpellBook();

    EntitySets getEntitySets();

    /** Sends the data to the player's own client. */
    void sync(Player player);
}
