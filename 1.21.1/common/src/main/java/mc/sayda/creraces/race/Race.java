package mc.sayda.creraces.race;

import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** A race, from data/<namespace>/races/. */
public class Race {
    // Position of race art on the selection screen, relative to its panel. Splash art is 512x512,
    // scaled to the backdrop's height. Name art is 285x46, the size of the title banner's opening
    public static final int SPLASH_X = -23, SPLASH_Y = -26, SPLASH_SIZE = 220;
    public static final int NAME_TEX_X = 15, NAME_TEX_Y = -38, NAME_TEX_W = 142, NAME_TEX_H = 23;

    public enum RaceState {
        NEW, UNFINISHED, EXPERIMENTAL, FINISHED;

        public static RaceState fromString(String str) {
            if (str == null)
                return FINISHED;
            try {
                return valueOf(str.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return FINISHED;
            }
        }
    }

    private final ResourceLocation id;
    private final Component name;
    private final Component description;
    @Nullable
    private final Component passive;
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
    // Used instead of `scale` in these dimensions.
    private final Map<ResourceLocation, RaceScale> dimensionScales;
    private final ResourceType resourceType;
    private final ResourceLocation bgTexture;
    private final int difficulty;
    private final RaceRatings ratings;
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
    private final boolean isArthropod;
    private final boolean isUndead;
    private final boolean selectable;
    private final GState gState;
    private final RaceState state;
    @Nullable private final ResourceLocation selectionDimension;
    @Nullable private final double[] selectionPos;
    @Nullable private final ResourceLocation respawnDimension;
    @Nullable private final double[] respawnPos;
    @Nullable private final RaceFaith faith;
    private final boolean biomePreview;
    private final List<String> claimValidBiomes;
    private final float claimBiomeThreshold;
    private final boolean enableTerritory;

    private Race(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.passive = builder.passive;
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
        this.dimensionScales = Map.copyOf(builder.dimensionScales);
        this.resourceType = builder.resourceType;
        this.bgTexture = builder.bgTexture;
        this.difficulty = builder.difficulty;
        this.ratings = builder.ratings;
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
        this.isArthropod = builder.isArthropod;
        this.isUndead = builder.isUndead;
        this.selectable = builder.selectable;
        this.gState = builder.gState;
        this.state = builder.state;
        this.selectionDimension = builder.selectionDimension;
        this.selectionPos = builder.selectionPos;
        this.respawnDimension = builder.respawnDimension;
        this.respawnPos = builder.respawnPos;
        this.faith = builder.faith;
        this.biomePreview = builder.biomePreview;
        this.claimValidBiomes = builder.claimValidBiomes;
        this.claimBiomeThreshold = builder.claimBiomeThreshold;
        this.enableTerritory = builder.enableTerritory;
    }

    public static class Builder {
        private final ResourceLocation id;
        private final Component name;

        private Component description = Component.empty();
        @Nullable
        private Component passive = null;
        private ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/barrier.png");
        private ResourceLocation portrait = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/race.png");
        private ResourceLocation splash = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/unknown_splash.png");
        private ResourceLocation nameTexture = null;
        private List<ResourceLocation> parentRaces = new ArrayList<>();
        private double index = Double.MAX_VALUE;
        private int baseAp = 0, baseAd = 0, baseAh = 0, baseCr = 5;
        private RaceScale scale = null;
        private Map<ResourceLocation, RaceScale> dimensionScales = Map.of();
        private ResourceType resourceType = ResourceType.NONE;
        private ResourceLocation bgTexture = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/selection_bg.png");
        private int difficulty = 0;
        private RaceRatings ratings = RaceRatings.NONE;
        private int splashX = SPLASH_X, splashY = SPLASH_Y, splashW = SPLASH_SIZE, splashH = SPLASH_SIZE;
        private int nameTexX = NAME_TEX_X, nameTexY = NAME_TEX_Y, nameTexW = NAME_TEX_W, nameTexH = NAME_TEX_H;
        private List<RaceCustomization> customization = new ArrayList<>();
        private List<ResourceLocation> startingAbilities = new ArrayList<>();
        private List<ResourceLocation> startingItems = new ArrayList<>();
        private Passives passives = null;
        private List<RaceTrait> traits = new ArrayList<>();
        private List<OverlayBar> overlayBars = new ArrayList<>();
        private boolean isSpirit = false;
        private boolean isAquatic = false;
        private boolean isArthropod = false;
        private boolean isUndead = false;
        private boolean selectable = true;
        private GState gState = GState.BOTH;
        private RaceState state = RaceState.FINISHED;
        @Nullable private ResourceLocation selectionDimension = null;
        @Nullable private double[] selectionPos = null;
        @Nullable private ResourceLocation respawnDimension = null;
        @Nullable private double[] respawnPos = null;
        @Nullable private RaceFaith faith = null;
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

        public Builder passive(@Nullable Component passive) {
            this.passive = passive;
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

        public Builder dimensionScales(Map<ResourceLocation, RaceScale> dimensionScales) {
            this.dimensionScales = dimensionScales;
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

        public Builder ratings(RaceRatings ratings) {
            this.ratings = ratings;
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
            if (bars != null)
                this.overlayBars = bars;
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

        public Builder isArthropod(boolean isArthropod) {
            this.isArthropod = isArthropod;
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

        public Builder faith(@Nullable RaceFaith faith) {
            this.faith = faith;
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
                throw new IllegalStateException("Race id cannot be null");
            if (this.name == null)
                throw new IllegalStateException("Race name cannot be null");
            if (this.scale == null)
                throw new IllegalStateException("Race scale cannot be null for race " + this.id);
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

    /** creraces:passive, a summary of the race's passives. Can be null. */
    @Nullable
    public Component passive() {
        return passive;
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

    /** Falls back to scale(). */
    public RaceScale scaleIn(ResourceKey<Level> dimension) {
        return dimensionScales.getOrDefault(dimension.location(), scale);
    }

    public boolean hasDimensionScale(ResourceKey<Level> dimension) {
        return dimensionScales.containsKey(dimension.location());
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

    /** For the skill wheel. */
    public RaceRatings ratings() {
        return ratings;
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

    /** Only the race's own flag, see RaceUtils.isMini for players. */
    public boolean isMini() {
        return passives != null && passives.isMini();
    }

    /** Only the race's own flag, see RaceUtils.isLarge for players. */
    public boolean isLarge() {
        return passives != null && passives.isLarge();
    }

    public boolean isAquatic() {
        return isAquatic;
    }

    /** For Bane of Arthropods. */
    public boolean isArthropod() {
        return isArthropod;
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

    /** Races with the same group share leaders and claims. Null without territory. */
    public @Nullable String factionGroup() {
        return enableTerritory ? id().getPath() : null;
    }

    public boolean selectable() {
        return selectable;
    }

    /** BOTH lets the player pick. */
    public GState getGState() {
        return gState;
    }

    public RaceState state() {
        return state;
    }

    /** Passives that don't need an ability or effect. */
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
        private final boolean canControlTurrets;
        private final boolean canTinker;
        private final boolean isMini;
        private final boolean isLarge;
        private final ScalingValue exhaustionMultiplier;
        private final boolean keepInventory;
        private final List<String> blockedArmor;
        private final ArmorCaps maxArmor;
        @Nullable
        private final Phasing phasing;
        private final ScalingValue airSpeedMultiplier;
        private final ScalingValue experienceMultiplier;
        private final List<String> blockedGameEvents;
        private final List<String> unselectableBlocks;
        private final boolean conduitPowerOnLand;
        private final boolean cannotGlide;
        private final boolean grounded;
        private final boolean swimming;
        private final boolean shaking;
        private final List<String> hiddenRenderLayers;
        private final ScalingValue insomniaMultiplier;
        private final List<String> allowedEffects;
        @Nullable
        private final Pose pose;
        private final ScalingValue fovMultiplier;
        private final Movement movementMultiplier;
        private final List<String> walkOnFluids;
        @Nullable
        private final Climbing climbing;
        @Nullable
        private final Falling falling;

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
                boolean canCommandSocials, boolean canControlTurrets, boolean canTinker,
                boolean isMini, boolean isLarge,
                ScalingValue exhaustionMultiplier,
                boolean keepInventory, List<String> blockedArmor, ArmorCaps maxArmor, @Nullable Phasing phasing,
                ScalingValue airSpeedMultiplier, ScalingValue experienceMultiplier, List<String> blockedGameEvents,
                List<String> unselectableBlocks, boolean conduitPowerOnLand, boolean cannotGlide, boolean grounded,
                boolean swimming, boolean shaking, List<String> hiddenRenderLayers, ScalingValue insomniaMultiplier,
                List<String> allowedEffects, @Nullable Pose pose, ScalingValue fovMultiplier,
                Movement movementMultiplier, List<String> walkOnFluids, @Nullable Climbing climbing,
                @Nullable Falling falling) {
            // can_breathe_in_water includes it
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
            this.canControlTurrets = canControlTurrets;
            this.canTinker = canTinker;
            this.isMini = isMini;
            this.isLarge = isLarge;
            this.exhaustionMultiplier = exhaustionMultiplier;
            this.keepInventory = keepInventory;
            this.blockedArmor = blockedArmor;
            this.maxArmor = maxArmor;
            this.phasing = phasing;
            this.airSpeedMultiplier = airSpeedMultiplier;
            this.experienceMultiplier = experienceMultiplier;
            this.blockedGameEvents = blockedGameEvents;
            this.unselectableBlocks = unselectableBlocks;
            this.conduitPowerOnLand = conduitPowerOnLand;
            this.cannotGlide = cannotGlide;
            this.grounded = grounded;
            this.swimming = swimming;
            this.shaking = shaking;
            this.hiddenRenderLayers = hiddenRenderLayers;
            this.insomniaMultiplier = insomniaMultiplier;
            this.allowedEffects = allowedEffects;
            this.pose = pose;
            this.fovMultiplier = fovMultiplier;
            this.movementMultiplier = movementMultiplier;
            this.walkOnFluids = walkOnFluids;
            this.climbing = climbing;
            this.falling = falling;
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

        /** Whether the race breathes something else than just air, see Breathing. */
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

        /** Bounces like on slime blocks, without fall damage, unless sneaking. */
        public boolean bouncy() {
            return bounceFall >= 0;
        }

        /** Minimum fall in blocks at normal size, -1 if not bouncy. */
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

        /** Can unpack Turret Crates and load, upgrade and pack up their turrets. */
        public boolean canControlTurrets() {
            return canControlTurrets;
        }

        /** Can use a Tinkerer's Workshop. */
        public boolean canTinker() {
            return canTinker;
        }

        /** For mini-only abilities, mini build and the mini flag. */
        public boolean isMini() {
            return isMini;
        }

        /** For large-only abilities, large blocks and the large flag. */
        public boolean isLarge() {
            return isLarge;
        }

        /** 1 is normal. */
        public ScalingValue exhaustionMultiplier() {
            return exhaustionMultiplier;
        }

        /** Keeps items and experience on death. */
        public boolean keepInventory() {
            return keepInventory;
        }

        /** Item ids and #tags. */
        public List<String> blockedArmor() {
            return blockedArmor;
        }

        public ArmorCaps maxArmor() {
            return maxArmor;
        }

        public @Nullable Phasing phasing() {
            return phasing;
        }

        /** 1 is normal, doesn't affect flying. */
        public ScalingValue airSpeedMultiplier() {
            return airSpeedMultiplier;
        }

        /** 1 is normal. */
        public ScalingValue experienceMultiplier() {
            return experienceMultiplier;
        }

        /** Game event ids and #tags that cause no vibrations. */
        public List<String> blockedGameEvents() {
            return blockedGameEvents;
        }

        /** Block ids and #tags the player looks through. */
        public List<String> unselectableBlocks() {
            return unselectableBlocks;
        }

        /** Conduit Power also gives vision on land. */
        public boolean conduitPowerOnLand() {
            return conduitPowerOnLand;
        }

        /** No elytra flight. */
        public boolean cannotGlide() {
            return cannotGlide;
        }

        /** Counts as on the ground in the air, for walking and jumping. */
        public boolean grounded() {
            return grounded;
        }

        /** Sprinting swims, even without water. */
        public boolean swimming() {
            return swimming;
        }

        /** Shakes like a strider out of lava. */
        public boolean shaking() {
            return shaking;
        }

        /** Hidden parts of the player's model, e.g. armor, elytra, held_item or cape. */
        public List<String> hiddenRenderLayers() {
            return hiddenRenderLayers;
        }

        /** Scales the time since the last sleep, for phantoms. 0 means none. */
        public ScalingValue insomniaMultiplier() {
            return insomniaMultiplier;
        }

        /** If not empty, only these effects work on the player. */
        public List<String> allowedEffects() {
            return allowedEffects;
        }

        /** Forced pose, or null. */
        public @Nullable Pose pose() {
            return pose;
        }

        /** 1 is normal. */
        public ScalingValue fovMultiplier() {
            return fovMultiplier;
        }

        public Movement movementMultiplier() {
            return movementMultiplier;
        }

        /** Fluid ids and #tags the player can stand on, like striders on lava. */
        public List<String> walkOnFluids() {
            return walkOnFluids;
        }

        public @Nullable Climbing climbing() {
            return climbing;
        }

        public @Nullable Falling falling() {
            return falling;
        }

        /**
         * Adds a creraces:passives grant. Flags are switched on, lists are combined, and numbers in
         * {@code keys} replace the ones here.
         */
        public Passives with(Passives grant, Set<String> keys) {
            return new Passives(
                    canBreatheUnderwater || grant.canBreatheUnderwater,
                    canBreatheInWater || grant.canBreatheInWater,
                    canBreatheInLava || grant.canBreatheInLava,
                    keys.contains("creraces:can_breathe_on_land") ? grant.landSuffocationInterval
                            : landSuffocationInterval,
                    keys.contains("creraces:burns_in_sunlight") ? grant.sunlightBurnInterval : sunlightBurnInterval,
                    joined(immuneToDamageTypes, grant.immuneToDamageTypes),
                    joined(immuneToPotionEffects, grant.immuneToPotionEffects),
                    waterVision || grant.waterVision,
                    lavaVision || grant.lavaVision,
                    keys.contains("creraces:liquid_speed_multiplier") ? grant.liquidSpeedMultiplier
                            : liquidSpeedMultiplier,
                    unaffectedByWater || grant.unaffectedByWater,
                    unaffectedByLava || grant.unaffectedByLava,
                    cannotSprint || grant.cannotSprint,
                    keys.contains("creraces:bouncy") ? grant.bounceFall : bounceFall,
                    keys.contains("creraces:regeneration_multiplier") ? grant.regenerationMultiplier
                            : regenerationMultiplier,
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
                    canControlTurrets || grant.canControlTurrets,
                    canTinker || grant.canTinker,
                    isMini || grant.isMini,
                    isLarge || grant.isLarge,
                    keys.contains("creraces:exhaustion_multiplier") ? grant.exhaustionMultiplier : exhaustionMultiplier,
                    keepInventory || grant.keepInventory,
                    joined(blockedArmor, grant.blockedArmor),
                    maxArmor.stricter(grant.maxArmor),
                    grant.phasing != null ? grant.phasing : phasing,
                    keys.contains("creraces:air_speed_multiplier") ? grant.airSpeedMultiplier : airSpeedMultiplier,
                    keys.contains("creraces:experience_multiplier") ? grant.experienceMultiplier : experienceMultiplier,
                    joined(blockedGameEvents, grant.blockedGameEvents),
                    joined(unselectableBlocks, grant.unselectableBlocks),
                    conduitPowerOnLand || grant.conduitPowerOnLand,
                    cannotGlide || grant.cannotGlide,
                    grounded || grant.grounded,
                    swimming || grant.swimming,
                    shaking || grant.shaking,
                    joined(hiddenRenderLayers, grant.hiddenRenderLayers),
                    keys.contains("creraces:insomnia_multiplier") ? grant.insomniaMultiplier : insomniaMultiplier,
                    joined(allowedEffects, grant.allowedEffects),
                    grant.pose != null ? grant.pose : pose,
                    keys.contains("creraces:fov_multiplier") ? grant.fovMultiplier : fovMultiplier,
                    keys.contains("creraces:movement_multiplier") ? grant.movementMultiplier : movementMultiplier,
                    joined(walkOnFluids, grant.walkOnFluids),
                    grant.climbing != null ? grant.climbing : climbing,
                    grant.falling != null ? grant.falling : falling);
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
                false, false, false, -1, -1, new ArrayList<>(), new ArrayList<>(), // Breathing, sunlight, immunities
                false, false, // Vision (water, lava)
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
                false, // canControlTurrets
                false, // canTinker
                false, // isMini
                false, // isLarge
                ScalingValue.fixed(1.0), // exhaustionMultiplier
                false, // keepInventory
                new ArrayList<>(), ArmorCaps.NONE, // Armor (blocked, max per piece)
                null, // phasing
                ScalingValue.fixed(1.0), ScalingValue.fixed(1.0), // air speed, experience
                new ArrayList<>(), new ArrayList<>(), // blocked game events, unselectable blocks
                false, // conduitPowerOnLand
                false, false, false, false, // cannotGlide, grounded, swimming, shaking
                new ArrayList<>(), // hiddenRenderLayers
                ScalingValue.fixed(1.0), // insomniaMultiplier
                new ArrayList<>(), // allowedEffects
                null, // pose
                ScalingValue.fixed(1.0), // fovMultiplier
                Movement.NONE, // movementMultiplier
                new ArrayList<>(), // walkOnFluids
                null, // climbing
                null // falling
        );
    }

    /** Multiplies the player's movement on each axis. */
    public record Movement(ScalingValue x, ScalingValue y, ScalingValue z) {
        public static final Movement NONE = new Movement(ScalingValue.fixed(1.0), ScalingValue.fixed(1.0),
                ScalingValue.fixed(1.0));

        public Vec3 apply(Player player, Vec3 movement) {
            return new Vec3(movement.x * x.evaluate(player), movement.y * y.evaluate(player),
                    movement.z * z.evaluate(player));
        }
    }

    /**
     * Climbs like on a ladder while condition is true. With hold, hold_condition (or sneaking)
     * stops them from sliding down.
     */
    public record Climbing(@Nullable Condition condition, boolean hold, @Nullable Condition holdCondition) {
        public boolean climbs(Player player) {
            return condition == null || condition.evaluate(player, player, null, null);
        }

        public boolean holds(Player player) {
            return hold && (holdCondition != null ? holdCondition.evaluate(player, player, null, null)
                    : player.isShiftKeyDown());
        }
    }

    /**
     * Changes falling while condition is true. Normal gravity is 0.08, Slow Falling's 0.01.
     * fall_damage false keeps the fall distance at 0.
     */
    public record Falling(@Nullable Condition condition, @Nullable ScalingValue gravity, boolean fallDamage) {
        public boolean applies(Player player) {
            return condition == null || condition.evaluate(player, player, null, null);
        }
    }

    /** Maximum armor points per piece, negative for no limit. */
    public record ArmorCaps(double head, double chest, double legs, double feet) {
        public static final ArmorCaps NONE = new ArmorCaps(-1, -1, -1, -1);

        /** -1 if the slot has no limit. */
        public double of(EquipmentSlot slot) {
            return switch (slot) {
                case HEAD -> head;
                case CHEST -> chest;
                case LEGS -> legs;
                case FEET -> feet;
                default -> -1;
            };
        }

        /** The lower limit of the two for each slot. */
        public ArmorCaps stricter(ArmorCaps other) {
            return new ArmorCaps(lower(head, other.head), lower(chest, other.chest),
                    lower(legs, other.legs), lower(feet, other.feet));
        }

        private static double lower(double cap, double other) {
            if (cap < 0) {
                return other;
            }
            return other < 0 ? cap : Math.min(cap, other);
        }
    }

    /**
     * Walking through the given blocks, or with blacklist all others. phase_down (or sneaking)
     * sinks through the floor. Inside blocks fog limits the view to view_distance blocks, unless
     * it's 0 or less.
     */
    public record Phasing(List<String> blocks, boolean blacklist, @Nullable Condition phaseDown,
            double viewDistance) {

        public boolean canPhase(BlockState state) {
            boolean listed = false;
            for (String block : blocks) {
                if (BlockDefinitionMatcher.matches(state, block)) {
                    listed = true;
                    break;
                }
            }
            return listed != blacklist;
        }

        public boolean phasesDown(Player player) {
            return phaseDown != null ? phaseDown.evaluate(player, player, null, null) : player.isCrouching();
        }
    }

    /** An entry of creraces:spawn_on_death. */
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

    /** Where to teleport on race selection, or null. */
    public @Nullable ResourceLocation selectionDimension() {
        return selectionDimension;
    }

    /**
     * Position to teleport to on race selection. If null it's (0.5, 65, 0.5) in selectionDimension,
     * or no teleport without one.
     */
    public @Nullable double[] selectionPos() {
        return selectionPos;
    }

    /** Null for the dimension vanilla picked. */
    public @Nullable ResourceLocation respawnDimension() {
        return respawnDimension;
    }

    /** Respawn position without a bed or anchor, or null for vanilla's. */
    public @Nullable double[] respawnPos() {
        return respawnPos;
    }

    /** Null if the race can't have believers. */
    public @Nullable RaceFaith faith() {
        return faith;
    }
}
