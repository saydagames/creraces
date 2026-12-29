package mc.sayda.creraces.capability;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.EntitySets;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.engine.ManagedModifier;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.spellcraft.SpellBook;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** The implementation behind IPlayerVariables, saved with the player. */
public class PlayerVariables implements IPlayerVariables {
    private Identifier race = RaceRegistry.NONE;
    private boolean hasChosenRace = false;
    private double karma = 0.0;
    private double ap = 0.0;
    private double ad = 0.0;
    private double ah = 0.0;
    private double cr = 0.0;
    private double coins = 0.0;
    private double faith = 0.0;
    private long raceAgeTicks = 0;
    // Not saved, so days spent offline don't count
    private long lastDay = NO_DAY;
    private double mana = 0.0;
    private double rage = 0.0;
    private double energy = 0.0;
    private double grit = 0.0;
    private double soul = 0.0;
    private double passiveCooldown = 0.0;
    private final Map<Identifier, Integer> cooldowns = new ConcurrentHashMap<>();
    private final Set<Identifier> unlockedAbilities = ConcurrentHashMap.newKeySet();
    private final Map<AbilitySlot, Identifier> equippedAbilities = new ConcurrentHashMap<>();
    private final Map<Identifier, Integer> traitTimers = new ConcurrentHashMap<>();
    private final Map<String, String> customizations = new ConcurrentHashMap<>();

    private final Map<Identifier, Double> abilityStates = new ConcurrentHashMap<>();
    private final Map<Identifier, Integer> abilityLevels = new ConcurrentHashMap<>();
    private boolean morphed = false;
    private UUID teamId = null;
    private String teamName = "";
    private boolean abilityActive = false;
    private Identifier activeAbility = null;
    private int activeAbilityDuration = 0;
    private double activeAbilityDrain = 0.0;
    private int gState = GState.AUTOMATIC;
    private int gStatePreference = GState.MASCULINE;
    private boolean hasPocket = false;
    private double pocketSize = 0.0;
    private int pocketIndex = 0;
    private final Set<UUID> pocketInvitations = ConcurrentHashMap.newKeySet();
    private double pocketX = 0.0;
    private double pocketY = 0.0;
    private double pocketZ = 0.0;
    private double pocketSpawnX = 0.0;
    private double pocketSpawnY = 0.0;
    private double pocketSpawnZ = 0.0;
    private double returnX = 0.0;
    private double returnY = 0.0;
    private double returnZ = 0.0;
    private String returnDim = "minecraft:overworld";
    private boolean isInSpiritRealm = false;
    private boolean miniBuild = false;
    private boolean miniBuildFullScale = false;
    private boolean largeBuild = false;
    private boolean largeMine = false;
    private boolean isSpirit = false;
    private boolean isMini = false;
    private boolean isLarge = false;
    private String shoulderSeat = "";
    private boolean isAquatic = false;
    private boolean isUndead = false;
    private long resourceTimer = 0;
    private final Map<Identifier, ManagedModifier> managedModifiers = new ConcurrentHashMap<>();
    private final SpellBook spellBook = new SpellBook();
    private final EntitySets entitySets = new EntitySets();
    private final Set<Identifier> persistentStateIds = ConcurrentHashMap.newKeySet();
    /** Addons added by this mod, see CosmeticIncidents. */
    private final Set<String> racialAddons = ConcurrentHashMap.newKeySet();
    private final Set<String> grantedPassives = ConcurrentHashMap.newKeySet();
    private final Set<Identifier> heldItemPowers = ConcurrentHashMap.newKeySet();

    // The client predicts these, so only full syncs send them
    private static final String[] CLIENT_PREDICTED_KEYS = {
            "mana", "rage", "energy", "grit", "soul", "passiveCooldown", "resourceTimer", "raceAge",
            // The Mirror changes this on the client for its preview
            "racialAddons" };

    @Override
    public Identifier getRace() {
        return race;
    }

    @Override
    public void setRace(Identifier race) {
        if (race == null) {
            CreRaces.LOGGER.warn("setRace() called with null; ignoring");
            return;
        }
        this.race = race;
    }

    @Override
    public boolean hasChosenRace() {
        return hasChosenRace;
    }

    @Override
    public void setHasChosenRace(boolean hasChosen) {
        this.hasChosenRace = hasChosen;
    }

    @Override
    public double getKarma() {
        return karma;
    }

    @Override
    public void setKarma(double karma) {
        this.karma = karma;
    }

    @Override
    public double getAp() {
        return ap;
    }

    @Override
    public void setAp(double ap) {
        this.ap = ap;
    }

    @Override
    public double getAd() {
        return ad;
    }

    @Override
    public double getAh() {
        return ah;
    }

    @Override
    public double getCr() {
        return cr;
    }

    @Override
    public void setAd(double ad) {
        this.ad = ad;
    }

    @Override
    public void setAh(double ah) {
        this.ah = ah;
    }

    @Override
    public void setCr(double cr) {
        this.cr = cr;
    }

    @Override
    public double getCoins() {
        return coins;
    }

    @Override
    public void setCoins(double coins) {
        this.coins = coins;
    }

    @Override
    public double getFaith() {
        return faith;
    }

    @Override
    public void setFaith(double faith) {
        this.faith = faith;
    }

    @Override
    public long getRaceAgeTicks() {
        return raceAgeTicks;
    }

    @Override
    public void setRaceAgeTicks(long ticks) {
        this.raceAgeTicks = ticks;
    }

    @Override
    public long getLastDay() {
        return lastDay;
    }

    @Override
    public void setLastDay(long day) {
        this.lastDay = day;
    }

    @Override
    public double getMana() {
        return mana;
    }

    @Override
    public void setMana(double mana) {
        this.mana = mana;
    }

    @Override
    public double getRage() {
        return rage;
    }

    @Override
    public void setRage(double rage) {
        this.rage = rage;
    }

    @Override
    public double getEnergy() {
        return energy;
    }

    @Override
    public void setEnergy(double energy) {
        this.energy = energy;
    }

    @Override
    public double getGrit() {
        return grit;
    }

    @Override
    public void setGrit(double grit) {
        this.grit = grit;
    }

    @Override
    public double getSoul() {
        return soul;
    }

    @Override
    public void setSoul(double soul) {
        this.soul = soul;
    }

    @Override
    public long getResourceTimer() {
        return resourceTimer;
    }

    @Override
    public void setResourceTimer(long ticks) {
        this.resourceTimer = ticks;
    }

    @Override
    public double getPassiveCooldown() {
        return passiveCooldown;
    }

    @Override
    public void setPassiveCooldown(double ticks) {
        this.passiveCooldown = ticks;
    }

    @Override
    public Map<Identifier, Integer> getCooldowns() {
        return cooldowns;
    }

    @Override
    public void setCooldown(Identifier abilityId, int ticks) {
        if (ticks <= 0)
            cooldowns.remove(abilityId);
        else
            cooldowns.put(abilityId, ticks);
    }

    @Override
    public int getCooldown(Identifier abilityId) {
        return cooldowns.getOrDefault(abilityId, 0);
    }

    @Override
    public void sakuyaTimeControl() {
        if (passiveCooldown > 0)
            passiveCooldown--;

        for (Identifier id : new HashSet<>(cooldowns.keySet())) {
            cooldowns.computeIfPresent(id, (k, v) -> {
                int next = v - 1;
                return next <= 0 ? null : next;
            });
        }
    }

    @Override
    public Set<Identifier> getUnlockedAbilities() {
        return unlockedAbilities;
    }

    @Override
    public void unlockAbility(Identifier abilityId) {
        unlockedAbilities.add(abilityId);
        abilityLevels.putIfAbsent(abilityId, 1);
    }

    @Override
    public void revokeAbility(Identifier abilityId) {
        unlockedAbilities.remove(abilityId);
        // Can't stay equipped once revoked
        equippedAbilities.entrySet().removeIf(entry -> entry.getValue().equals(abilityId));
    }

    @Override
    public boolean isAbilityUnlocked(Identifier abilityId) {
        return unlockedAbilities.contains(abilityId);
    }

    @Override
    public int getAbilityLevel(Identifier abilityId) {
        return abilityLevels.getOrDefault(abilityId, 1);
    }

    @Override
    public void setAbilityLevel(Identifier abilityId, int level) {
        if (abilityId == null)
            return;
        abilityLevels.put(abilityId, Math.max(1, level));
    }

    @Override
    public Map<AbilitySlot, Identifier> getEquippedAbilities() {
        return equippedAbilities;
    }

    @Override
    public void equipAbility(AbilitySlot slot, Identifier abilityId) {
        if (abilityId == null) {
            equippedAbilities.remove(slot);
        } else {
            equippedAbilities.put(slot, abilityId);
        }
    }

    @Override
    public Identifier getAbilityInSlot(AbilitySlot slot) {
        return equippedAbilities.get(slot);
    }

    @Override
    public void fantasySealReset() {
        this.race = RaceRegistry.NONE;
        this.hasChosenRace = false;
        this.karma = 0;
        this.ap = 0;
        this.ad = 0;
        this.ah = 0;
        this.cr = 0;
        // Coins are kept
        this.faith = 0;
        this.raceAgeTicks = 0;
        this.lastDay = NO_DAY;
        this.mana = 0;
        this.rage = 0;
        this.energy = 0;
        this.grit = 0;
        this.soul = 0;
        this.passiveCooldown = 0;
        this.cooldowns.clear();
        this.unlockedAbilities.clear();
        this.equippedAbilities.clear();
        this.customizations.clear();
        this.abilityStates.clear();
        this.persistentStateIds.clear();
        this.grantedPassives.clear();
        this.abilityLevels.clear();
        this.traitTimers.clear();
        this.morphed = false;
        this.teamId = null;
        this.teamName = "";
        this.gState = GState.AUTOMATIC;
        // gStatePreference is the player's own setting, not the race's
        this.hasPocket = false;
        this.pocketX = 0;
        this.pocketY = 0;
        this.pocketZ = 0;
        this.pocketSpawnX = 0;
        this.pocketSpawnY = 0;
        this.pocketSpawnZ = 0;
        this.pocketIndex = 0;
        this.pocketSize = 0;
        this.pocketInvitations.clear();
        this.managedModifiers.clear();
        this.spellBook.clear();
        this.entitySets.clear();
        this.returnX = 0;
        this.returnY = 0;
        this.returnZ = 0;
        this.returnDim = "minecraft:overworld";
        this.isInSpiritRealm = false;
        this.isSpirit = false;
        this.isMini = false;
        this.isLarge = false;
        this.shoulderSeat = "";
        this.isAquatic = false;
        this.isUndead = false;
        this.miniBuild = false;
        this.miniBuildFullScale = false;
        this.largeBuild = false;
        this.largeMine = false;
        this.abilityActive = false;
        this.activeAbility = null;
        this.activeAbilityDuration = 0;
        this.activeAbilityDrain = 0;
    }

    @Override
    public void sync(Player player) {
        // Syncing is done in PlayerMixin
    }

    @Override
    public void resetOnDeath() {
        this.mana = 0;
        this.rage = 0;
        this.energy = 0;
        this.grit = 0;
        this.passiveCooldown = 0;

        this.cooldowns.entrySet().removeIf(entry -> {
            Ability ability = AbilityRegistry.get(entry.getKey());
            return ability == null || !ability.persistent();
        });

        // Kept if marked persistent or shared with a persistent ability
        abilityStates.entrySet().removeIf(entry -> {
            Identifier id = entry.getKey();
            if (persistentStateIds.contains(id))
                return false;
            Ability ability = AbilityRegistry.get(id);
            return ability == null || !ability.persistent();
        });

        this.traitTimers.clear();

        this.abilityActive = false;
        this.activeAbility = null;
        this.activeAbilityDuration = 0;
        this.activeAbilityDrain = 0;

        this.isInSpiritRealm = false;
    }

    @Override
    public Map<String, String> getCustomizations() {
        return customizations;
    }

    @Override
    public Set<String> getRacialAddons() {
        return racialAddons;
    }

    @Override
    public Set<String> getGrantedPassives() {
        return grantedPassives;
    }

    @Override
    public Set<Identifier> getHeldItemPowers() {
        return heldItemPowers;
    }

    @Override
    public void setCustomization(String key, String value) {
        if (value == null)
            customizations.remove(key);
        else
            customizations.put(key, value);
    }

    @Override
    public String getCustomization(String key) {
        return customizations.get(key);
    }

    @Override
    public double getPersistentState(Identifier id) {
        return abilityStates.getOrDefault(id, 0.0);
    }

    @Override
    public void setPersistentState(Identifier id, double value) {
        if (id == null)
            return;
        if (value == 0)
            abilityStates.remove(id);
        else
            abilityStates.put(id, value);
    }

    @Override
    public void setStatePersistent(Identifier id, boolean persistent) {
        if (id == null)
            return;
        if (persistent)
            persistentStateIds.add(id);
        else
            persistentStateIds.remove(id);
    }

    @Override
    public boolean isStatePersistent(Identifier id) {
        return persistentStateIds.contains(id);
    }

    @Override
    public AbilitySlot getSlotForAbility(Identifier abilityId) {
        for (Map.Entry<AbilitySlot, Identifier> entry : equippedAbilities.entrySet()) {
            if (entry.getValue().equals(abilityId)) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    public boolean isMorphed() {
        return morphed;
    }

    @Override
    public void setMorphed(boolean morphed) {
        this.morphed = morphed;
    }

    @Override
    public UUID getTeamId() {
        return teamId;
    }

    @Override
    public void setTeamId(UUID teamId) {
        this.teamId = teamId;
    }

    @Override
    public String getTeamName() {
        return teamName;
    }

    @Override
    public void setTeamName(String teamName) {
        this.teamName = teamName != null ? teamName : "";
    }

    @Override
    public int getGState() {
        return gState;
    }

    @Override
    public void setGState(int state) {
        this.gState = state;
    }

    @Override
    public int getGStatePreference() {
        return gStatePreference;
    }

    @Override
    public void setGStatePreference(int preference) {
        this.gStatePreference = preference;
    }

    @Override
    public boolean hasPocket() {
        return hasPocket;
    }

    @Override
    public void setHasPocket(boolean hasPocket) {
        this.hasPocket = hasPocket;
    }

    @Override
    public double getPocketSize() {
        return pocketSize;
    }

    @Override
    public void setPocketSize(double size) {
        this.pocketSize = size;
    }

    @Override
    public int getPocketIndex() {
        return pocketIndex;
    }

    @Override
    public void setPocketIndex(int index) {
        this.pocketIndex = index;
    }

    @Override
    public Set<UUID> getPocketInvitations() {
        return pocketInvitations;
    }

    @Override
    public void inviteToPocket(UUID uuid) {
        pocketInvitations.add(uuid);
    }

    @Override
    public void revokePocketInvitation(UUID uuid) {
        pocketInvitations.remove(uuid);
    }

    @Override
    public double getPocketX() {
        return pocketX;
    }

    @Override
    public void setPocketX(double x) {
        this.pocketX = x;
    }

    @Override
    public double getPocketY() {
        return pocketY;
    }

    @Override
    public void setPocketY(double y) {
        this.pocketY = y;
    }

    @Override
    public double getPocketZ() {
        return pocketZ;
    }

    @Override
    public void setPocketZ(double z) {
        this.pocketZ = z;
    }

    @Override
    public double getPocketSpawnX() {
        return pocketSpawnX;
    }

    @Override
    public void setPocketSpawnX(double x) {
        this.pocketSpawnX = x;
    }

    @Override
    public double getPocketSpawnY() {
        return pocketSpawnY;
    }

    @Override
    public void setPocketSpawnY(double y) {
        this.pocketSpawnY = y;
    }

    @Override
    public double getPocketSpawnZ() {
        return pocketSpawnZ;
    }

    @Override
    public void setPocketSpawnZ(double z) {
        this.pocketSpawnZ = z;
    }

    @Override
    public double getReturnX() {
        return returnX;
    }

    @Override
    public void setReturnX(double x) {
        this.returnX = x;
    }

    @Override
    public double getReturnY() {
        return returnY;
    }

    @Override
    public void setReturnY(double y) {
        this.returnY = y;
    }

    @Override
    public double getReturnZ() {
        return returnZ;
    }

    @Override
    public void setReturnZ(double z) {
        this.returnZ = z;
    }

    @Override
    public String getReturnDim() {
        return returnDim;
    }

    @Override
    public void setReturnDim(String dim) {
        this.returnDim = dim != null ? dim : "minecraft:overworld";
    }

    @Override
    public boolean isInSpiritRealm() {
        return isInSpiritRealm;
    }

    @Override
    public void setInSpiritRealm(boolean inSpiritRealm) {
        this.isInSpiritRealm = inSpiritRealm;
    }

    @Override
    public boolean isAbilityActive() {
        return this.abilityActive;
    }

    @Override
    public void setAbilityActive(boolean active) {
        this.abilityActive = active;
    }

    @Override
    public Identifier getActiveAbility() {
        return this.activeAbility;
    }

    @Override
    public void setActiveAbility(Identifier abilityId) {
        this.activeAbility = abilityId;
    }

    @Override
    public int getActiveAbilityDuration() {
        return this.activeAbilityDuration;
    }

    @Override
    public void setActiveAbilityDuration(int ticks) {
        this.activeAbilityDuration = ticks;
    }

    @Override
    public double getActiveAbilityDrain() {
        return this.activeAbilityDrain;
    }

    @Override
    public void setActiveAbilityDrain(double drain) {
        this.activeAbilityDrain = drain;
    }

    @Override
    public Map<Identifier, Integer> getTraitTimers() {
        return traitTimers;
    }

    @Override
    public void setTraitTimer(Identifier id, int ticks) {
        if (ticks <= 0)
            traitTimers.remove(id);
        else
            traitTimers.put(id, ticks);
    }

    @Override
    public boolean isMiniBuild() {
        return miniBuild;
    }

    @Override
    public void setMiniBuild(boolean miniBuild) {
        this.miniBuild = miniBuild;
    }

    @Override
    public boolean isMiniBuildFullScale() {
        return miniBuildFullScale;
    }

    @Override
    public void setMiniBuildFullScale(boolean fullScale) {
        this.miniBuildFullScale = fullScale;
    }

    @Override
    public boolean isLargeBuild() {
        return largeBuild;
    }

    @Override
    public void setLargeBuild(boolean largeBuild) {
        this.largeBuild = largeBuild;
    }

    @Override
    public boolean isLargeMine() {
        return largeMine;
    }

    @Override
    public void setLargeMine(boolean largeMine) {
        this.largeMine = largeMine;
    }

    @Override
    public boolean isUndead() {
        return isUndead;
    }

    @Override
    public void setUndead(boolean undead) {
        this.isUndead = undead;
    }

    @Override
    public boolean isAquatic() {
        return isAquatic;
    }

    @Override
    public void setAquatic(boolean aquatic) {
        this.isAquatic = aquatic;
    }

    @Override
    public boolean isSpirit() {
        return isSpirit;
    }

    @Override
    public void setSpirit(boolean spirit) {
        this.isSpirit = spirit;
    }

    @Override
    public boolean isMini() {
        return isMini;
    }

    @Override
    public void setMini(boolean mini) {
        this.isMini = mini;
    }

    @Override
    public boolean isLarge() {
        return isLarge;
    }

    @Override
    public void setLarge(boolean large) {
        this.isLarge = large;
    }

    @Override
    public String getShoulderSeat() {
        return shoulderSeat;
    }

    @Override
    public void setShoulderSeat(String seat) {
        this.shoulderSeat = seat;
    }

    @Override
    @SuppressWarnings("null")
    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("race", race.toString());
        tag.putBoolean("hasChosenRace", hasChosenRace);
        tag.putDouble("karma", karma);
        tag.putDouble("coins", coins);
        tag.putDouble("faith", faith);
        tag.putLong("raceAge", raceAgeTicks);
        tag.putDouble("mana", mana);
        tag.putDouble("rage", rage);
        tag.putDouble("energy", energy);
        tag.putDouble("grit", grit);
        tag.putDouble("soul", soul);
        tag.putLong("resourceTimer", resourceTimer);
        tag.putDouble("passiveCooldown", passiveCooldown);

        // Always sent, for the countdown on the HUD
        CompoundTag cooldownsTag = new CompoundTag();
        cooldowns.forEach((id, val) -> cooldownsTag.putInt(id.toString(), val));
        tag.put("cooldowns", cooldownsTag);

        ListTag unlockedList = new ListTag();
        unlockedAbilities.forEach(id -> unlockedList.add(StringTag.valueOf(id.toString())));
        tag.put("unlockedAbilities", unlockedList);

        CompoundTag equippedTag = new CompoundTag();
        equippedAbilities.forEach((slot, id) -> equippedTag.putString(slot.name(), id.toString()));
        tag.put("equippedAbilities", equippedTag);

        CompoundTag custTag = new CompoundTag();
        customizations.forEach(custTag::putString);
        tag.put("customizations", custTag);
        CompoundTag statesTag = new CompoundTag();
        abilityStates.forEach((id, val) -> statesTag.putDouble(id.toString(), val));
        tag.put("abilityStates", statesTag);

        ListTag persistentList = new ListTag();
        persistentStateIds.forEach(id -> persistentList.add(StringTag.valueOf(id.toString())));
        tag.put("persistentStateIds", persistentList);

        ListTag racialAddonList = new ListTag();
        racialAddons.forEach(id -> racialAddonList.add(StringTag.valueOf(id)));
        tag.put("racialAddons", racialAddonList);

        ListTag grantedPassiveList = new ListTag();
        grantedPassives.forEach(id -> grantedPassiveList.add(StringTag.valueOf(id)));
        tag.put("grantedPassives", grantedPassiveList);

        ListTag heldItemPowerList = new ListTag();
        heldItemPowers.forEach(id -> heldItemPowerList.add(StringTag.valueOf(id.toString())));
        tag.put("heldItemPowers", heldItemPowerList);

        CompoundTag levelsTag = new CompoundTag();
        abilityLevels.forEach((id, val) -> levelsTag.putInt(id.toString(), val));
        tag.put("abilityLevels", levelsTag);

        CompoundTag traitTimersTag = new CompoundTag();
        traitTimers.forEach((id, val) -> traitTimersTag.putInt(id.toString(), val));
        tag.put("traitTimers", traitTimersTag);

        tag.putBoolean("morphed", morphed);

        // Written without a team too, so clients notice when it is gone
        tag.putBoolean("hasTeam", teamId != null);
        if (teamId != null) {
            tag.store("teamId", UUIDUtil.CODEC, teamId);
        }
        tag.putString("teamName", teamName);
        tag.putInt("gState", gState);
        tag.putInt("gStatePreference", gStatePreference);
        tag.putBoolean("hasPocket", hasPocket);
        tag.putDouble("pocketSize", pocketSize);
        tag.putDouble("pocketX", pocketX);
        tag.putDouble("pocketY", pocketY);
        tag.putDouble("pocketZ", pocketZ);
        tag.putDouble("pocketSpawnX", pocketSpawnX);
        tag.putDouble("pocketSpawnY", pocketSpawnY);
        tag.putDouble("pocketSpawnZ", pocketSpawnZ);
        tag.putDouble("returnX", returnX);
        tag.putDouble("returnY", returnY);
        tag.putDouble("returnZ", returnZ);
        tag.putString("returnDim", returnDim);
        tag.putInt("pocketIndex", pocketIndex);
        ListTag invitationsList = new ListTag();
        pocketInvitations.forEach(uuid -> invitationsList.add(StringTag.valueOf(uuid.toString())));
        tag.put("pocketInvitations", invitationsList);
        tag.putBoolean("isInSpiritRealm", isInSpiritRealm);
        tag.putBoolean("miniBuild", miniBuild);
        tag.putBoolean("miniBuildFullScale", miniBuildFullScale);
        tag.putBoolean("largeBuild", largeBuild);
        tag.putBoolean("largeMine", largeMine);
        tag.putBoolean("isSpirit", isSpirit);
        tag.putBoolean("isMini", isMini);
        tag.putBoolean("isLarge", isLarge);
        tag.putString("shoulderSeat", shoulderSeat);
        tag.putBoolean("isAquatic", isAquatic);
        tag.putBoolean("isUndead", isUndead);
        tag.putBoolean("abilityActive", abilityActive);
        if (activeAbility != null) {
            tag.putString("activeAbility", activeAbility.toString());
        }
        tag.putInt("activeAbilityDuration", activeAbilityDuration);
        tag.putDouble("activeAbilityDrain", activeAbilityDrain);

        ListTag managedList = new ListTag();
        for (ManagedModifier mod : managedModifiers.values()) {
            managedList.add(mod.toNBT());
        }
        tag.put("managedModifiers", managedList);
        tag.put("spellbook", spellBook.save());
        tag.put("entitySets", entitySets.save());

        return tag;
    }

    @Override
    public CompoundTag serialize(boolean fullSync) {
        if (fullSync) {
            return serialize();
        }

        CompoundTag tag = serialize();
        for (String key : CLIENT_PREDICTED_KEYS) {
            tag.remove(key);
        }
        return tag;
    }

    /** Only changes what is in the tag, for partial syncs. */
    @Override
    @SuppressWarnings("null")
    public void deserialize(CompoundTag tag) {
        if (tag.contains("race")) {
            Identifier parsedRace = Identifier.tryParse(tag.getStringOr("race", ""));
            if (parsedRace != null)
                this.race = parsedRace;
        }
        this.hasChosenRace = tag.getBooleanOr("hasChosenRace", this.hasChosenRace);
        this.resourceTimer = tag.getLongOr("resourceTimer", this.resourceTimer);
        this.karma = tag.getDoubleOr("karma", this.karma);
        this.coins = tag.getDoubleOr("coins", this.coins);
        this.faith = tag.getDoubleOr("faith", this.faith);
        this.raceAgeTicks = tag.getLongOr("raceAge", this.raceAgeTicks);
        // Only in full syncs, see CLIENT_PREDICTED_KEYS
        this.mana = tag.getDoubleOr("mana", this.mana);
        this.rage = tag.getDoubleOr("rage", this.rage);
        this.energy = tag.getDoubleOr("energy", this.energy);
        this.grit = tag.getDoubleOr("grit", this.grit);
        this.soul = tag.getDoubleOr("soul", this.soul);
        this.passiveCooldown = tag.getDoubleOr("passiveCooldown", this.passiveCooldown);

        tag.getCompound("cooldowns").ifPresent(cooldownsTag -> {
            this.cooldowns.clear();
            for (String key : cooldownsTag.keySet()) {
                Identifier id = Identifier.tryParse(key);
                if (id != null)
                    this.cooldowns.put(id, cooldownsTag.getIntOr(key, 0));
            }
        });

        tag.getList("unlockedAbilities").ifPresent(list -> {
            this.unlockedAbilities.clear();
            for (int i = 0; i < list.size(); i++) {
                Identifier id = Identifier.tryParse(list.getStringOr(i, ""));
                if (id != null)
                    this.unlockedAbilities.add(id);
            }
        });

        tag.getCompound("equippedAbilities").ifPresent(equippedTag -> {
            this.equippedAbilities.clear();
            for (AbilitySlot slot : AbilitySlot.values()) {
                if (equippedTag.contains(slot.name())) {
                    Identifier id = Identifier.tryParse(equippedTag.getStringOr(slot.name(), ""));
                    if (id != null)
                        this.equippedAbilities.put(slot, id);
                }
            }
        });

        tag.getCompound("customizations").ifPresent(custTag -> {
            this.customizations.clear();
            for (String key : custTag.keySet()) {
                this.customizations.put(key, custTag.getStringOr(key, ""));
            }
        });
        tag.getCompound("abilityStates").ifPresent(statesTag -> {
            this.abilityStates.clear();
            for (String key : statesTag.keySet()) {
                Identifier id = Identifier.tryParse(key);
                if (id != null)
                    this.abilityStates.put(id, statesTag.getDoubleOr(key, 0.0));
            }
        });

        tag.getList("racialAddons").ifPresent(list -> {
            this.racialAddons.clear();
            for (int i = 0; i < list.size(); i++) {
                this.racialAddons.add(list.getStringOr(i, ""));
            }
        });
        tag.getList("grantedPassives").ifPresent(list -> {
            this.grantedPassives.clear();
            for (int i = 0; i < list.size(); i++) {
                this.grantedPassives.add(list.getStringOr(i, ""));
            }
        });
        tag.getList("heldItemPowers").ifPresent(list -> {
            this.heldItemPowers.clear();
            for (int i = 0; i < list.size(); i++) {
                Identifier id = Identifier.tryParse(list.getStringOr(i, ""));
                if (id != null)
                    this.heldItemPowers.add(id);
            }
        });
        tag.getList("persistentStateIds").ifPresent(list -> {
            this.persistentStateIds.clear();
            for (int i = 0; i < list.size(); i++) {
                Identifier id = Identifier.tryParse(list.getStringOr(i, ""));
                if (id != null)
                    this.persistentStateIds.add(id);
            }
        });

        tag.getCompound("traitTimers").ifPresent(traitTimersTag -> {
            this.traitTimers.clear();
            for (String key : traitTimersTag.keySet()) {
                Identifier id = Identifier.tryParse(key);
                if (id != null)
                    this.traitTimers.put(id, traitTimersTag.getIntOr(key, 0));
            }
        });

        this.morphed = tag.getBooleanOr("morphed", this.morphed);

        tag.read("teamId", UUIDUtil.CODEC).ifPresent(id -> this.teamId = id);
        if (!tag.getBooleanOr("hasTeam", true)) {
            this.teamId = null;
        }

        this.teamName = tag.getStringOr("teamName", this.teamName);
        this.gState = tag.getIntOr("gState", this.gState);
        this.gStatePreference = tag.getIntOr("gStatePreference", this.gStatePreference);
        this.hasPocket = tag.getBooleanOr("hasPocket", this.hasPocket);
        this.pocketSize = tag.getDoubleOr("pocketSize", this.pocketSize);
        this.pocketX = tag.getDoubleOr("pocketX", this.pocketX);
        this.pocketY = tag.getDoubleOr("pocketY", this.pocketY);
        this.pocketZ = tag.getDoubleOr("pocketZ", this.pocketZ);
        this.pocketSpawnX = tag.getDoubleOr("pocketSpawnX", this.pocketSpawnX);
        this.pocketSpawnY = tag.getDoubleOr("pocketSpawnY", this.pocketSpawnY);
        this.pocketSpawnZ = tag.getDoubleOr("pocketSpawnZ", this.pocketSpawnZ);
        this.pocketIndex = tag.getIntOr("pocketIndex", this.pocketIndex);
        tag.getList("pocketInvitations").ifPresent(list -> {
            this.pocketInvitations.clear();
            for (int i = 0; i < list.size(); i++) {
                try {
                    this.pocketInvitations.add(UUID.fromString(list.getStringOr(i, "")));
                } catch (IllegalArgumentException ignored) {
                    // Skip a broken entry and keep the rest
                }
            }
        });
        this.returnX = tag.getDoubleOr("returnX", this.returnX);
        this.returnY = tag.getDoubleOr("returnY", this.returnY);
        this.returnZ = tag.getDoubleOr("returnZ", this.returnZ);
        this.returnDim = tag.getStringOr("returnDim", this.returnDim);
        this.isInSpiritRealm = tag.getBooleanOr("isInSpiritRealm", this.isInSpiritRealm);
        this.miniBuild = tag.getBooleanOr("miniBuild", this.miniBuild);
        this.miniBuildFullScale = tag.getBooleanOr("miniBuildFullScale", this.miniBuildFullScale);
        this.largeBuild = tag.getBooleanOr("largeBuild", this.largeBuild);
        this.largeMine = tag.getBooleanOr("largeMine", this.largeMine);
        this.isSpirit = tag.getBooleanOr("isSpirit", this.isSpirit);
        this.isMini = tag.getBooleanOr("isMini", this.isMini);
        this.isLarge = tag.getBooleanOr("isLarge", this.isLarge);
        this.shoulderSeat = tag.getStringOr("shoulderSeat", this.shoulderSeat);
        this.isAquatic = tag.getBooleanOr("isAquatic", this.isAquatic);
        this.isUndead = tag.getBooleanOr("isUndead", this.isUndead);
        this.abilityActive = tag.getBooleanOr("abilityActive", this.abilityActive);
        if (tag.contains("activeAbility")) {
            String activeId = tag.getStringOr("activeAbility", "");
            if (!activeId.isEmpty()) {
                Identifier parsed = Identifier.tryParse(activeId);
                if (parsed != null)
                    this.activeAbility = parsed;
            }
        }
        this.activeAbilityDuration = tag.getIntOr("activeAbilityDuration", this.activeAbilityDuration);
        this.activeAbilityDrain = tag.getDoubleOr("activeAbilityDrain", this.activeAbilityDrain);

        tag.getList("managedModifiers").ifPresent(list -> {
            this.managedModifiers.clear();
            for (int i = 0; i < list.size(); i++) {
                ManagedModifier mod = ManagedModifier.fromNBT(list.getCompoundOrEmpty(i));
                if (mod != null) this.managedModifiers.put(mod.id(), mod);
            }
        });
        tag.getCompound("spellbook").ifPresent(this.spellBook::load);
        tag.getCompound("entitySets").ifPresent(this.entitySets::load);

        tag.getCompound("abilityLevels").ifPresent(levelsTag -> {
            this.abilityLevels.clear();
            for (String key : levelsTag.keySet()) {
                Identifier id = Identifier.tryParse(key);
                if (id != null)
                    this.abilityLevels.put(id, levelsTag.getIntOr(key, 0));
            }
        });
    }

    @Override
    public SpellBook getSpellBook() {
        return spellBook;
    }

    @Override
    public EntitySets getEntitySets() {
        return entitySets;
    }

    @Override
    public Collection<ManagedModifier> getManagedModifiers() {
        return managedModifiers.values();
    }

    @Override
    public Optional<ManagedModifier> getManagedModifier(Identifier id) {
        return Optional.ofNullable(managedModifiers.get(id));
    }

    @Override
    public void addManagedModifier(ManagedModifier mod) {
        managedModifiers.put(mod.id(), mod);
    }

    @Override
    public void removeManagedModifier(Identifier id) {
        managedModifiers.remove(id);
    }

    @Override
    public void clearManagedModifiers() {
        managedModifiers.clear();
    }
}
