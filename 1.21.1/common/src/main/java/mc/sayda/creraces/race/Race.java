package mc.sayda.creraces.race;

import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** A playable race, loaded from data/creraces/races/. */
public class Race {
    public enum RaceState {
        NEW, UNFINISHED, EXPERIMENTAL, FINISHED;

        public static RaceState fromString(String str) {
            if (str == null)
                return FINISHED;
            try {
                return valueOf(str.toUpperCase());
            } catch (IllegalArgumentException e) {
                return FINISHED;
            }
        }
    }

    private final ResourceLocation id;
    private final Component name;
    private final Component description;
    private final ResourceLocation icon;
    private final ResourceLocation portrait;
    private final ResourceLocation splash;
    private final ResourceLocation nameTexture;
    private final List<ResourceLocation> parentRaces;
    private final double index;
    private final int baseAp;
    private final int baseAd;
    private final int baseAh;
    private final int baseCr;
    private final RaceScale scale;
    private final ResourceType resourceType;
    private final ResourceLocation bgTexture;
    private final int difficulty;
    private final int splashX, splashY, splashW, splashH;
    private final int nameTexX, nameTexY, nameTexW, nameTexH;
    private final List<RaceCustomization> customization;
    private final List<ResourceLocation> startingAbilities;
    private final List<ResourceLocation> startingItems;
    private final Passives passives;
    private final List<RaceTrait> traits;
    private final List<OverlayBar> overlayBars;
    private final boolean isSpirit;
    private final boolean isAquatic;
    private final boolean isUndead;
    private final boolean selectable;
    private final GState gState;
    private final RaceState state;
    @Nullable private final ResourceLocation selectionDimension;
    @Nullable private final double[] selectionPos;
    @Nullable private final ResourceLocation respawnDimension;
    @Nullable private final double[] respawnPos;
    private final boolean biomePreview;
    private final List<String> claimValidBiomes;
    private final float claimBiomeThreshold;
    private final boolean enableTerritory;

    private Race(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.icon = builder.icon;
        this.portrait = builder.portrait;
        this.splash = builder.splash;
        this.nameTexture = builder.nameTexture;
        this.parentRaces = builder.parentRaces;
        this.index = builder.index;
        this.baseAp = builder.baseAp;
        this.baseAd = builder.baseAd;
        this.baseAh = builder.baseAh;
        this.baseCr = builder.baseCr;
        this.scale = builder.scale;
        this.resourceType = builder.resourceType;
        this.bgTexture = builder.bgTexture;
        this.difficulty = builder.difficulty;
        this.splashX = builder.splashX;
        this.splashY = builder.splashY;
        this.splashW = builder.splashW;
        this.splashH = builder.splashH;
        this.nameTexX = builder.nameTexX;
        this.nameTexY = builder.nameTexY;
        this.nameTexW = builder.nameTexW;
        this.nameTexH = builder.nameTexH;
        this.customization = builder.customization;
        this.startingAbilities = builder.startingAbilities;
        this.startingItems = builder.startingItems;
        this.passives = builder.passives;
        this.traits = builder.traits;
        this.overlayBars = builder.overlayBars;
        this.isSpirit = builder.isSpirit;
        this.isAquatic = builder.isAquatic;
        this.isUndead = builder.isUndead;
        this.selectable = builder.selectable;
        this.gState = builder.gState;
        this.state = builder.state;
        this.selectionDimension = builder.selectionDimension;
        this.selectionPos = builder.selectionPos;
        this.respawnDimension = builder.respawnDimension;
        this.respawnPos = builder.respawnPos;
        this.biomePreview = builder.biomePreview;
        this.claimValidBiomes = builder.claimValidBiomes;
        this.claimBiomeThreshold = builder.claimBiomeThreshold;
        this.enableTerritory = builder.enableTerritory;
    }

    public static class Builder {
        private final ResourceLocation id;
        private final Component name;

        private Component description = Component.empty();
        private ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/barrier.png");
        private ResourceLocation portrait = ResourceLocation.fromNamespaceAndPath("creraces", "textures/screens/race.png");
        private ResourceLocation splash = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/unknown_splash.png");
        private ResourceLocation nameTexture = null;
        private List<ResourceLocation> parentRaces = new ArrayList<>();
        private double index = Double.MAX_VALUE;
        private int baseAp = 0, baseAd = 0, baseAh = 0, baseCr = 5;
        private RaceScale scale = null;
        private ResourceType resourceType = ResourceType.NONE;
        private ResourceLocation bgTexture = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/selection_bg.png");
        private int difficulty = 0;
        private int splashX = 15, splashY = -10, splashW = 141, splashH = 199;
        private int nameTexX = 44, nameTexY = -35, nameTexW = 86, nameTexH = 20;
        private List<RaceCustomization> customization = new ArrayList<>();
        private List<ResourceLocation> startingAbilities = new ArrayList<>();
        private List<ResourceLocation> startingItems = new ArrayList<>();
        private Passives passives = null;
        private List<RaceTrait> traits = new ArrayList<>();
        private List<OverlayBar> overlayBars = new ArrayList<>();
        private boolean isSpirit = false;
        private boolean isAquatic = false;
        private boolean isUndead = false;
        private boolean selectable = true;
        private GState gState = GState.BOTH;
        private RaceState state = RaceState.FINISHED;
        @Nullable private ResourceLocation selectionDimension = null;
        @Nullable private double[] selectionPos = null;
        @Nullable private ResourceLocation respawnDimension = null;
        @Nullable private double[] respawnPos = null;
        private boolean biomePreview = false;
        private List<String> claimValidBiomes = new ArrayList<>();
        private float claimBiomeThreshold = 0.5f;
        private boolean enableTerritory = false;

        public Builder(ResourceLocation id, Component name) {
            this.id = id;
            this.name = name;
        }

        public Builder description(Component description) {
            this.description = description;
            return this;
        }

        public Builder icon(ResourceLocation icon) {
            if (icon != null)
                this.icon = icon;
            return this;
        }

        public Builder portrait(ResourceLocation portrait) {
            if (portrait != null)
                this.portrait = portrait;
            return this;
        }

        public Builder splash(ResourceLocation splash) {
            if (splash != null)
                this.splash = splash;
            return this;
        }

        public Builder nameTexture(@Nullable ResourceLocation nameTexture) {
            this.nameTexture = nameTexture;
            return this;
        }

        public Builder parentRaces(List<ResourceLocation> parentRaces) {
            this.parentRaces = parentRaces;
            return this;
        }

        public Builder index(double index) {
            this.index = index;
            return this;
        }

        public Builder stats(int baseAp, int baseAd, int baseAh, int baseCr) {
            this.baseAp = baseAp;
            this.baseAd = baseAd;
            this.baseAh = baseAh;
            this.baseCr = baseCr;
            return this;
        }

        public Builder scale(RaceScale scale) {
            this.scale = scale;
            return this;
        }

        public Builder resource(ResourceType type) {
            this.resourceType = type;
            return this;
        }

        public Builder bgTexture(ResourceLocation bgTexture) {
            if (bgTexture != null)
                this.bgTexture = bgTexture;
            return this;
        }

        public Builder difficulty(int difficulty) {
            this.difficulty = difficulty;
            return this;
        }

        public Builder splashDimensions(int x, int y, int w, int h) {
            this.splashX = x;
            this.splashY = y;
            this.splashW = w;
            this.splashH = h;
            return this;
        }

        public Builder nameBoxDimensions(int x, int y, int w, int h) {
            this.nameTexX = x;
            this.nameTexY = y;
            this.nameTexW = w;
            this.nameTexH = h;
            return this;
        }

        public Builder customizations(List<RaceCustomization> customization) {
            if (customization != null)
                this.customization = customization;
            return this;
        }

        public Builder startingAbilities(List<ResourceLocation> abilities) {
            if (abilities != null)
                this.startingAbilities = abilities;
            return this;
        }

        public Builder startingItems(List<ResourceLocation> items) {
            if (items != null)
                this.startingItems = items;
            return this;
        }

        public Builder passives(@Nullable Passives passives) {
            this.passives = passives;
            return this;
        }

        public Builder overlayBars(List<OverlayBar> bars) {
            if (bars != null) this.overlayBars = bars;
            return this;
        }

        public Builder traits(List<RaceTrait> traits) {
            if (traits != null)
                this.traits = traits;
            return this;
        }

        public Builder isSpirit(boolean isSpirit) {
            this.isSpirit = isSpirit;
            return this;
        }

        public Builder isAquatic(boolean isAquatic) {
            this.isAquatic = isAquatic;
            return this;
        }

        public Builder isUndead(boolean isUndead) {
            this.isUndead = isUndead;
            return this;
        }

        public Builder selectable(boolean selectable) {
            this.selectable = selectable;
            return this;
        }

        public Builder gState(GState gState) {
            if (gState != null)
                this.gState = gState;
            return this;
        }

        public Builder state(RaceState state) {
            if (state != null)
                this.state = state;
            return this;
        }

        public Builder selectionDimension(@Nullable ResourceLocation selectionDimension) {
            this.selectionDimension = selectionDimension;
            return this;
        }

        public Builder selectionPos(@Nullable double[] selectionPos) {
            this.selectionPos = selectionPos;
            return this;
        }

        public Builder respawnDimension(@Nullable ResourceLocation respawnDimension) {
            this.respawnDimension = respawnDimension;
            return this;
        }

        public Builder respawnPos(@Nullable double[] respawnPos) {
            this.respawnPos = respawnPos;
            return this;
        }

        public Builder biomePreview(boolean biomePreview) {
            this.biomePreview = biomePreview;
            return this;
        }

        public Builder claimValidBiomes(List<String> claimValidBiomes) {
            this.claimValidBiomes = claimValidBiomes;
            return this;
        }

        public Builder claimBiomeThreshold(float claimBiomeThreshold) {
            this.claimBiomeThreshold = claimBiomeThreshold;
            return this;
        }

        public Builder enableTerritory(boolean enableTerritory) {
            this.enableTerritory = enableTerritory;
            return this;
        }

        public Race build() {
            if (this.id == null)
                throw new IllegalStateException("Race ID cannot be null");
            if (this.name == null)
                throw new IllegalStateException("Race Name cannot be null");
            if (this.scale == null)
                throw new IllegalStateException("Race Scale cannot be null for race " + this.id);
            return new Race(this);
        }
    }

    public ResourceLocation id() {
        return id;
    }

    public Component name() {
        return name;
    }

    public Component description() {
        return description;
    }

    public ResourceLocation icon() {
        return icon;
    }

    public ResourceLocation portrait() {
        return portrait;
    }

    public ResourceLocation splash() {
        return splash;
    }

    public @Nullable ResourceLocation nameTexture() {
        return nameTexture;
    }

    public List<ResourceLocation> parentRaces() {
        return parentRaces;
    }

    public double index() {
        return index;
    }

    public int baseAp() {
        return baseAp;
    }

    public int baseAd() {
        return baseAd;
    }

    public int baseAh() {
        return baseAh;
    }

    public int baseCr() {
        return baseCr;
    }

    public RaceScale scale() {
        return scale;
    }

    public ResourceType resourceType() {
        return resourceType;
    }

    public ResourceLocation bgTexture() {
        return bgTexture;
    }

    public int difficulty() {
        return difficulty;
    }

    public int splashX() {
        return splashX;
    }

    public int splashY() {
        return splashY;
    }

    public int splashW() {
        return splashW;
    }

    public int splashH() {
        return splashH;
    }

    public int nameTexX() {
        return nameTexX;
    }

    public int nameTexY() {
        return nameTexY;
    }

    public int nameTexW() {
        return nameTexW;
    }

    public int nameTexH() {
        return nameTexH;
    }

    public List<RaceCustomization> customization() {
        return customization;
    }

    public List<ResourceLocation> startingAbilities() {
        return startingAbilities;
    }

    public List<ResourceLocation> startingItems() {
        return startingItems;
    }

    public @Nullable Passives passives() {
        return passives;
    }

    public List<RaceTrait> traits() {
        return traits;
    }

    public List<OverlayBar> overlayBars() {
        return overlayBars;
    }

    public boolean isSpirit() {
        return isSpirit;
    }

    /** Whether the race itself is tiny; a creraces:passives grant can make a player tiny too, see RaceUtils.isTiny. */
    public boolean isTiny() {
        return passives != null && passives.isTiny();
    }

    public boolean isAquatic() {
        return isAquatic;
    }

    public boolean isUndead() {
        return isUndead;
    }

    public boolean biomePreview() {
        return biomePreview;
    }

    public List<String> claimValidBiomes() {
        return claimValidBiomes;
    }

    public float claimBiomeThreshold() {
        return claimBiomeThreshold;
    }

    public boolean enableTerritory() {
        return enableTerritory;
    }

    /** Territory group used for leader election and claim ownership, or null when territory is disabled. */
    public @Nullable String factionGroup() {
        return enableTerritory ? id().getPath() : null;
    }

    public boolean selectable() {
        return selectable;
    }

    /**
     * The forced gender state for this race.
     */
    public GState getGState() {
        return gState;
    }

    public RaceState state() {
        return state;
    }

    /**
     * Static passive traits that don't require abilities/effects
     */
    public static class Passives {
        private final boolean canBreatheUnderwater;
        private final boolean canBreatheInWater;
        private final boolean canBreatheInLava;
        private final int landSuffocationInterval;
        private final int sunlightBurnInterval;
        private final List<String> immuneToDamageTypes;
        private final List<String> immuneToPotionEffects;
        private final boolean waterVision;
        private final boolean lavaVision;
        private final ScalingValue liquidSpeedMultiplier;
        private final boolean unaffectedByWater;
        private final boolean unaffectedByLava;
        private final boolean cannotSprint;
        private final double bounceFall;
        private final ScalingValue regenerationMultiplier;
        private final boolean immuneToKnockback;
        private final boolean noHunger;
        private final boolean noHungerDrain;
        private final ScalingValue fixedHunger;
        private final List<String> blockedFoodTypes;
        private final List<String> allowedFoodTypes;
        private final boolean canEatWhenFull;
        private final List<String> hatedByEntities;
        private final List<String> respectedByEntities;
        private final List<String> defendedByEntities;
        private final EntitySpawnData spawnOnDeath;
        private final boolean canCommandSocials;
        private final boolean isTiny;

        public Passives(boolean canBreatheUnderwater, boolean canBreatheInWater, boolean canBreatheInLava,
                int landSuffocationInterval,
                int sunlightBurnInterval,
                List<String> immuneToDamageTypes, List<String> immuneToPotionEffects,
                boolean waterVision, boolean lavaVision,
                ScalingValue liquidSpeedMultiplier,
                boolean unaffectedByWater,
                boolean unaffectedByLava, boolean cannotSprint, double bounceFall,
                ScalingValue regenerationMultiplier, boolean immuneToKnockback,
                boolean noHunger,
                boolean noHungerDrain, ScalingValue fixedHunger,
                List<String> blockedFoodTypes,
                List<String> allowedFoodTypes,
                boolean canEatWhenFull, List<String> hatedByEntities, List<String> respectedByEntities,
                List<String> defendedByEntities, @Nullable EntitySpawnData spawnOnDeath,
                boolean canCommandSocials, boolean isTiny) {
            // can_breathe_in_water is the looser rule, so it includes breathing with the head under.
            this.canBreatheUnderwater = canBreatheUnderwater || canBreatheInWater;
            this.canBreatheInWater = canBreatheInWater;
            this.canBreatheInLava = canBreatheInLava;
            this.landSuffocationInterval = landSuffocationInterval;
            this.sunlightBurnInterval = sunlightBurnInterval;
            this.immuneToDamageTypes = immuneToDamageTypes;
            this.immuneToPotionEffects = immuneToPotionEffects;
            this.waterVision = waterVision;
            this.lavaVision = lavaVision;
            this.liquidSpeedMultiplier = liquidSpeedMultiplier;
            this.unaffectedByWater = unaffectedByWater;
            this.unaffectedByLava = unaffectedByLava;
            this.cannotSprint = cannotSprint;
            this.bounceFall = bounceFall;
            this.regenerationMultiplier = regenerationMultiplier;
            this.immuneToKnockback = immuneToKnockback;
            this.noHunger = noHunger;
            this.noHungerDrain = noHungerDrain;
            this.fixedHunger = fixedHunger;
            this.blockedFoodTypes = blockedFoodTypes != null ? blockedFoodTypes
                    : new ArrayList<>();
            this.allowedFoodTypes = allowedFoodTypes != null ? allowedFoodTypes
                    : new ArrayList<>();
            this.canEatWhenFull = canEatWhenFull;
            this.hatedByEntities = hatedByEntities;
            this.respectedByEntities = respectedByEntities;
            this.defendedByEntities = defendedByEntities;
            this.spawnOnDeath = spawnOnDeath;
            this.canCommandSocials = canCommandSocials;
            this.isTiny = isTiny;
        }

        public boolean canBreatheUnderwater() {
            return canBreatheUnderwater;
        }

        public boolean canBreatheInWater() {
            return canBreatheInWater;
        }

        public boolean canBreatheInLava() {
            return canBreatheInLava;
        }

        public int landSuffocationInterval() {
            return landSuffocationInterval;
        }

        public boolean canBreatheOnLand() {
            return landSuffocationInterval <= 0;
        }

        /** Whether the race breathes anything but open air, or can't breathe open air; see Breathing. */
        public boolean hasCustomBreathing() {
            return canBreatheUnderwater || canBreatheInLava || !canBreatheOnLand();
        }

        public int sunlightBurnInterval() {
            return sunlightBurnInterval;
        }

        public List<String> immuneToDamageTypes() {
            return immuneToDamageTypes;
        }

        public List<String> immuneToPotionEffects() {
            return immuneToPotionEffects;
        }

        public boolean waterVision() {
            return waterVision;
        }

        public boolean lavaVision() {
            return lavaVision;
        }

        public ScalingValue liquidSpeedMultiplier() {
            return liquidSpeedMultiplier;
        }

        public boolean unaffectedByWater() {
            return unaffectedByWater;
        }

        public boolean unaffectedByLava() {
            return unaffectedByLava;
        }

        public boolean cannotSprint() {
            return cannotSprint;
        }

        /** Lands as if on a slime block: bounces back up and takes no fall damage, unless sneaking. */
        public boolean bouncy() {
            return bounceFall >= 0;
        }

        /** The least fall, in blocks at normal size, that bounces; -1 when not bouncy. */
        public double bounceFall() {
            return bounceFall;
        }

        public ScalingValue regenerationMultiplier() {
            return regenerationMultiplier;
        }

        public boolean immuneToKnockback() {
            return immuneToKnockback;
        }

        public boolean noHunger() {
            return noHunger;
        }

        public boolean noHungerDrain() {
            return noHungerDrain;
        }

        public ScalingValue fixedHunger() {
            return fixedHunger;
        }

        public List<String> blockedFoodTypes() {
            return blockedFoodTypes;
        }

        public List<String> allowedFoodTypes() {
            return allowedFoodTypes;
        }

        public boolean canEatWhenFull() {
            return canEatWhenFull;
        }

        public List<String> hatedByEntities() {
            return hatedByEntities;
        }

        public List<String> respectedByEntities() {
            return respectedByEntities;
        }

        public List<String> defendedByEntities() {
            return defendedByEntities;
        }

        public @Nullable EntitySpawnData spawnOnDeath() {
            return spawnOnDeath;
        }

        public boolean canCommandSocials() {
            return canCommandSocials;
        }

        /** Counts as a tiny race, for tiny-only abilities and the tiny flag. */
        public boolean isTiny() {
            return isTiny;
        }

        /**
         * These passives with a creraces:passives grant laid on top. A grant can switch a passive
         * on and add to a list, and a number or interval it names replaces this one.
         */
        public Passives with(Passives grant, Set<String> keys) {
            return new Passives(
                    canBreatheUnderwater || grant.canBreatheUnderwater,
                    canBreatheInWater || grant.canBreatheInWater,
                    canBreatheInLava || grant.canBreatheInLava,
                    keys.contains("creraces:can_breathe_on_land") ? grant.landSuffocationInterval : landSuffocationInterval,
                    keys.contains("creraces:burns_in_sunlight") ? grant.sunlightBurnInterval : sunlightBurnInterval,
                    joined(immuneToDamageTypes, grant.immuneToDamageTypes),
                    joined(immuneToPotionEffects, grant.immuneToPotionEffects),
                    waterVision || grant.waterVision,
                    lavaVision || grant.lavaVision,
                    keys.contains("creraces:liquid_speed_multiplier") ? grant.liquidSpeedMultiplier : liquidSpeedMultiplier,
                    unaffectedByWater || grant.unaffectedByWater,
                    unaffectedByLava || grant.unaffectedByLava,
                    cannotSprint || grant.cannotSprint,
                    keys.contains("creraces:bouncy") ? grant.bounceFall : bounceFall,
                    keys.contains("creraces:regeneration_multiplier") ? grant.regenerationMultiplier : regenerationMultiplier,
                    immuneToKnockback || grant.immuneToKnockback,
                    noHunger || grant.noHunger,
                    noHungerDrain || grant.noHungerDrain,
                    keys.contains("creraces:fixed_hunger") ? grant.fixedHunger : fixedHunger,
                    joined(blockedFoodTypes, grant.blockedFoodTypes),
                    joined(allowedFoodTypes, grant.allowedFoodTypes),
                    canEatWhenFull || grant.canEatWhenFull,
                    joined(hatedByEntities, grant.hatedByEntities),
                    joined(respectedByEntities, grant.respectedByEntities),
                    joined(defendedByEntities, grant.defendedByEntities),
                    grant.spawnOnDeath != null ? grant.spawnOnDeath : spawnOnDeath,
                    canCommandSocials || grant.canCommandSocials,
                    isTiny || grant.isTiny);
        }

        private static List<String> joined(List<String> own, List<String> granted) {
            if (granted.isEmpty()) {
                return own;
            }
            List<String> all = new ArrayList<>(own);
            all.addAll(granted);
            return all;
        }

        public static final Passives DEFAULT = new Passives(
                false, false, false, -1, -1, new ArrayList<>(), new ArrayList<>(), // Breathing (+ effect immunity)
                false, false, // Vision (Water, Lava)
                ScalingValue.fixed(1.0), // liquidSpeedMultiplier
                false, false, false, -1, // Environmental (unaffected by water/lava, cannot sprint, bounce fall)
                ScalingValue.fixed(1.0), // regenerationMultiplier
                false, // immuneToKnockback
                false, false, // noHunger, noHungerDrain
                ScalingValue.fixed(0.0), // fixedHunger
                new ArrayList<>(), new ArrayList<>(), false, // Food (blocked, allowed, canEatWhenFull)
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), // Social (hated, respected, defended)
                null, // spawnOnDeath
                false, // canCommandSocials
                false // isTiny
        );
    }

    /**
     * Entity spawn configuration for spawnOnDeath
     */
    public static class EntitySpawnData {
        private final String entityType;
        private final String nbt;
        private final int count;

        public EntitySpawnData(String entityType, String nbt, int count) {
            this.entityType = entityType;
            this.nbt = nbt;
            this.count = count;
        }

        public String entityType() {
            return entityType;
        }

        public String nbt() {
            return nbt;
        }

        public int count() {
            return count;
        }
    }

    public String getTranslationKey() {
        return "race." + id.getNamespace() + "." + id.getPath();
    }

    /** Dimension to teleport to on race selection, or null for no dimension swap. */
    public @Nullable ResourceLocation selectionDimension() {
        return selectionDimension;
    }

    /** [x, y, z] destination on race selection, or null for no teleport. */
    public @Nullable double[] selectionPos() {
        return selectionPos;
    }

    /**
     * Dimension to respawn in when no bed/anchor spawn is set.
     * Falls back to world spawn if null.
     */
    public @Nullable ResourceLocation respawnDimension() {
        return respawnDimension;
    }

    /**
     * [x, y, z] position to respawn at when no bed/anchor spawn is set.
     * Only used when this is non-null; dimension defaults to overworld if
     * respawnDimension is null.
     */
    public @Nullable double[] respawnPos() {
        return respawnPos;
    }
}