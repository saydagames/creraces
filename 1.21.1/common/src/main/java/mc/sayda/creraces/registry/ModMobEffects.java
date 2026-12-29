package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.effect.AsleepEffect;
import mc.sayda.creraces.effect.BanishmentEffect;
import mc.sayda.creraces.effect.BleedingEffect;
import mc.sayda.creraces.effect.BlindedEffect;
import mc.sayda.creraces.effect.BoilingEffect;
import mc.sayda.creraces.effect.BrokenWingsEffect;
import mc.sayda.creraces.effect.CamouflageEffect;
import mc.sayda.creraces.effect.CharmedEffect;
import mc.sayda.creraces.effect.DizzinessEffect;
import mc.sayda.creraces.effect.DrowsyEffect;
import mc.sayda.creraces.effect.FairyDustEffect;
import mc.sayda.creraces.effect.FeatherstormEffect;
import mc.sayda.creraces.effect.FrozenEffect;
import mc.sayda.creraces.effect.InvulnerabilityEffect;
import mc.sayda.creraces.effect.LifeDrainEffect;
import mc.sayda.creraces.effect.RatVenomEffect;
import mc.sayda.creraces.effect.ResourceRestorationEffect;
import mc.sayda.creraces.effect.RevealingEffect;
import mc.sayda.creraces.effect.ShieldEffect;
import mc.sayda.creraces.effect.SimpleEffect;
import mc.sayda.creraces.effect.SizeShiftEffect;
import mc.sayda.creraces.effect.SoggyEffect;
import mc.sayda.creraces.effect.SugarRushEffect;
import mc.sayda.creraces.effect.TalonStrikeEffect;
import mc.sayda.creraces.effect.ThornsEffect;
import mc.sayda.creraces.effect.TrollCurseEffect;
import mc.sayda.creraces.effect.TrueInvisibilityEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(CreRaces.MODID,
            Registries.MOB_EFFECT);

    private static final RegistrySupplier<MobEffect> TALON_STRIKE_ENTRY = MOB_EFFECTS.register("talon_strike",
            () -> new TalonStrikeEffect(MobEffectCategory.HARMFUL, 0x8B0000));
    private static final RegistrySupplier<MobEffect> LIFE_DRAIN_ENTRY = MOB_EFFECTS.register("life_drain",
            () -> new LifeDrainEffect(MobEffectCategory.HARMFUL, 0x4B0082));
    private static final RegistrySupplier<MobEffect> RAT_VENOM_ENTRY = MOB_EFFECTS.register("rat_venom",
            RatVenomEffect::new);
    private static final RegistrySupplier<MobEffect> TRUE_INVISIBILITY_ENTRY = MOB_EFFECTS.register(
            "true_invisibility", () -> new TrueInvisibilityEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF));
    private static final RegistrySupplier<MobEffect> SOGGY_ENTRY = MOB_EFFECTS.register("soggy",
            SoggyEffect::new);

    private static final RegistrySupplier<MobEffect> NYMPH_CALL_ENTRY = MOB_EFFECTS.register("nymph_call",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x00FF00));

    private static final RegistrySupplier<MobEffect> ROOTED_ENTRY = MOB_EFFECTS.register("rooted",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x654321)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath("creraces", "rooted_speed"), -1.0D,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Prevents attacking and interacting with entities (PlayerMixin). */
    private static final RegistrySupplier<MobEffect> DISARMED_ENTRY = MOB_EFFECTS.register("disarmed",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x808080));

    /** Like ROOTED, but also prevents attacking, interacting and abilities. */
    private static final RegistrySupplier<MobEffect> STUNNED_ENTRY = MOB_EFFECTS.register("stunned",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0xFFFF00)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath("creraces", "stunned_speed"), -1.0D,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    private static final RegistrySupplier<MobEffect> FROZEN_ENTRY = MOB_EFFECTS.register("frozen",
            () -> new FrozenEffect(MobEffectCategory.HARMFUL, 0xADD8E6));

    private static final RegistrySupplier<MobEffect> TROLL_CURSE_ENTRY = MOB_EFFECTS.register("troll_curse",
            TrollCurseEffect::new);

    private static final RegistrySupplier<MobEffect> DIZZINESS_ENTRY = MOB_EFFECTS.register("dizziness",
            () -> new DizzinessEffect(MobEffectCategory.HARMFUL, 0x87CEEB));

    private static final RegistrySupplier<MobEffect> FEATHERSTORM_ENTRY = MOB_EFFECTS.register("featherstorm",
            FeatherstormEffect::new);

    /** From the Troll. A charged hit removes it to heal and deal extra damage. */
    private static final RegistrySupplier<MobEffect> MAUL_ENTRY = MOB_EFFECTS.register("maul",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x8B4513));

    private static final RegistrySupplier<MobEffect> BOILING_ENTRY = MOB_EFFECTS.register("boiling",
            BoilingEffect::new);

    private static final RegistrySupplier<MobEffect> CHARMED_ENTRY = MOB_EFFECTS.register("charmed",
            CharmedEffect::new);
    private static final RegistrySupplier<MobEffect> BLEEDING_ENTRY = MOB_EFFECTS.register("bleeding",
            BleedingEffect::new);

    private static final RegistrySupplier<MobEffect> BROKEN_WINGS_ENTRY = MOB_EFFECTS.register("broken_wings",
            BrokenWingsEffect::new);

    private static final RegistrySupplier<MobEffect> FAIRY_DUST_EFFECT_ENTRY = MOB_EFFECTS.register("fairy_dust",
            FairyDustEffect::new);

    private static final RegistrySupplier<MobEffect> SUGAR_RUSH_ENTRY = MOB_EFFECTS.register("sugar_rush",
            SugarRushEffect::new);
    private static final RegistrySupplier<MobEffect> DROWSY_ENTRY = MOB_EFFECTS.register("drowsy",
            () -> new DrowsyEffect().addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    ResourceLocation.fromNamespaceAndPath("creraces", "drowsy_speed"), -0.15D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    private static final RegistrySupplier<MobEffect> ASLEEP_ENTRY = MOB_EFFECTS.register("asleep",
            AsleepEffect::new);
    private static final RegistrySupplier<MobEffect> MANA_RESTORATION_ENTRY = MOB_EFFECTS.register(
            "mana_restoration", () -> new ResourceRestorationEffect(0x3F6FFF, "mana", "max_mana",
                    () -> CreRacesConfig.MANA_POTION_SHARE.get()));
    private static final RegistrySupplier<MobEffect> ENERGY_RESTORATION_ENTRY = MOB_EFFECTS.register(
            "energy_restoration", () -> new ResourceRestorationEffect(0xFFD24A, "energy", "max_energy",
                    () -> CreRacesConfig.ENERGY_POTION_SHARE.get()));

    private static final RegistrySupplier<MobEffect> SHRINKING_ENTRY = MOB_EFFECTS.register("shrinking",
            () -> new SizeShiftEffect(0.5f, 0x8F6FD8));
    private static final RegistrySupplier<MobEffect> ENLARGEMENT_ENTRY = MOB_EFFECTS.register("enlargement",
            () -> new SizeShiftEffect(2.0f, 0x3FC8B8));

    // Elements, not used by the mod itself
    private static final RegistrySupplier<MobEffect> AIR_ELEMENT_ENTRY = MOB_EFFECTS.register("air_element",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x87CEEB));
    private static final RegistrySupplier<MobEffect> EARTH_ELEMENT_ENTRY = MOB_EFFECTS.register("earth_element",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x8B4513));
    private static final RegistrySupplier<MobEffect> FIRE_ELEMENT_ENTRY = MOB_EFFECTS.register("fire_element",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xFF4500));
    private static final RegistrySupplier<MobEffect> WATER_ELEMENT_ENTRY = MOB_EFFECTS.register("water_element",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x0000FF));

    private static final RegistrySupplier<MobEffect> BLINDED_ENTRY = MOB_EFFECTS.register("blinded",
            BlindedEffect::new);
    private static final RegistrySupplier<MobEffect> CAMOUFLAGE_ENTRY = MOB_EFFECTS.register("camouflage",
            CamouflageEffect::new);
    private static final RegistrySupplier<MobEffect> FOUL_PLAY_ENTRY = MOB_EFFECTS.register("foul_play",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x4B0082));
    private static final RegistrySupplier<MobEffect> INVULNERABILITY_ENTRY = MOB_EFFECTS.register("invulnerability",
            InvulnerabilityEffect::new);
    private static final RegistrySupplier<MobEffect> THORNS_ENTRY = MOB_EFFECTS.register("thorns",
            ThornsEffect::new);
    private static final RegistrySupplier<MobEffect> SHIELD_ENTRY = MOB_EFFECTS.register("shield",
            () -> new ShieldEffect(MobEffectCategory.BENEFICIAL, 0xFFFF00));
    private static final RegistrySupplier<MobEffect> AP_SHIELD_ENTRY = MOB_EFFECTS.register("ap_shield",
            () -> new ShieldEffect(MobEffectCategory.BENEFICIAL, 0x00FFFF));
    private static final RegistrySupplier<MobEffect> AD_SHIELD_ENTRY = MOB_EFFECTS.register("ad_shield",
            () -> new ShieldEffect(MobEffectCategory.BENEFICIAL, 0xFF00FF));

    private static final RegistrySupplier<MobEffect> BANISHMENT_ENTRY = MOB_EFFECTS.register("banishment",
            BanishmentEffect::new);
    private static final RegistrySupplier<MobEffect> REVEALING_ENTRY = MOB_EFFECTS.register("revealing",
            RevealingEffect::new);

    /** Protects from burning in sunlight, for players in ResourceTicker and mobs in MobMixin. */
    private static final RegistrySupplier<MobEffect> SUN_RESISTANCE_ENTRY = MOB_EFFECTS.register("sun_resistance",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xFFD700));

    /** Reduces HEALING_RECEIVED to 60%. */
    private static final RegistrySupplier<MobEffect> GRIEVOUS_WOUNDS_ENTRY = MOB_EFFECTS.register("grievous_wounds",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x8B0000)
                    .addAttributeModifier(ModAttributes.HEALING_RECEIVED,
                            ResourceLocation.fromNamespaceAndPath("creraces", "grievous_wounds_healing"), -0.4D,
                            AttributeModifier.Operation.ADD_VALUE));

    // Always use these and not the RegistrySupplier. It's also a Holder, but not the registry's own
    // Holder.Reference: a MobEffectInstance with one can't be saved ("Unregistered holder"), and
    // isn't the same effect to LivingEntity
    public static Holder<MobEffect> TALON_STRIKE;
    public static Holder<MobEffect> LIFE_DRAIN;
    public static Holder<MobEffect> RAT_VENOM;
    public static Holder<MobEffect> TRUE_INVISIBILITY;
    public static Holder<MobEffect> SOGGY;
    public static Holder<MobEffect> NYMPH_CALL;
    public static Holder<MobEffect> ROOTED;
    public static Holder<MobEffect> DISARMED;
    public static Holder<MobEffect> STUNNED;
    public static Holder<MobEffect> FROZEN;
    public static Holder<MobEffect> TROLL_CURSE;
    public static Holder<MobEffect> DIZZINESS;
    public static Holder<MobEffect> FEATHERSTORM;
    public static Holder<MobEffect> MAUL;
    public static Holder<MobEffect> BOILING;
    public static Holder<MobEffect> BLEEDING;
    public static Holder<MobEffect> CHARMED;
    public static Holder<MobEffect> BROKEN_WINGS;
    public static Holder<MobEffect> FAIRY_DUST_EFFECT;
    public static Holder<MobEffect> SUGAR_RUSH;
    public static Holder<MobEffect> DROWSY;
    public static Holder<MobEffect> ASLEEP;
    public static Holder<MobEffect> MANA_RESTORATION;
    public static Holder<MobEffect> ENERGY_RESTORATION;
    public static Holder<MobEffect> SHRINKING;
    public static Holder<MobEffect> ENLARGEMENT;
    public static Holder<MobEffect> AIR_ELEMENT;
    public static Holder<MobEffect> EARTH_ELEMENT;
    public static Holder<MobEffect> FIRE_ELEMENT;
    public static Holder<MobEffect> WATER_ELEMENT;
    public static Holder<MobEffect> BLINDED;
    public static Holder<MobEffect> CAMOUFLAGE;
    public static Holder<MobEffect> FOUL_PLAY;
    public static Holder<MobEffect> INVULNERABILITY;
    public static Holder<MobEffect> THORNS;
    public static Holder<MobEffect> SHIELD;
    public static Holder<MobEffect> AP_SHIELD;
    public static Holder<MobEffect> AD_SHIELD;
    public static Holder<MobEffect> BANISHMENT;
    public static Holder<MobEffect> REVEALING;
    public static Holder<MobEffect> GRIEVOUS_WOUNDS;
    public static Holder<MobEffect> SUN_RESISTANCE;

    @SuppressWarnings("null")
    public static boolean isInvisible(LivingEntity entity) {
        return entity.hasEffect(TRUE_INVISIBILITY) || entity.hasEffect(CAMOUFLAGE);
    }

    public static void register() {
        MOB_EFFECTS.register();
        TALON_STRIKE_ENTRY.listen(v -> TALON_STRIKE = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        LIFE_DRAIN_ENTRY.listen(v -> LIFE_DRAIN = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        RAT_VENOM_ENTRY.listen(v -> RAT_VENOM = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        TRUE_INVISIBILITY_ENTRY.listen(v -> TRUE_INVISIBILITY = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        SOGGY_ENTRY.listen(v -> SOGGY = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        NYMPH_CALL_ENTRY.listen(v -> NYMPH_CALL = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        ROOTED_ENTRY.listen(v -> ROOTED = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        DISARMED_ENTRY.listen(v -> DISARMED = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        STUNNED_ENTRY.listen(v -> STUNNED = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        FROZEN_ENTRY.listen(v -> FROZEN = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        TROLL_CURSE_ENTRY.listen(v -> TROLL_CURSE = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        DIZZINESS_ENTRY.listen(v -> DIZZINESS = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        FEATHERSTORM_ENTRY.listen(v -> FEATHERSTORM = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        MAUL_ENTRY.listen(v -> MAUL = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        BOILING_ENTRY.listen(v -> BOILING = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        BLEEDING_ENTRY.listen(v -> BLEEDING = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        CHARMED_ENTRY.listen(v -> CHARMED = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        BROKEN_WINGS_ENTRY.listen(v -> BROKEN_WINGS = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        FAIRY_DUST_EFFECT_ENTRY.listen(v -> FAIRY_DUST_EFFECT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        SUGAR_RUSH_ENTRY.listen(v -> SUGAR_RUSH = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        DROWSY_ENTRY.listen(v -> DROWSY = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        ASLEEP_ENTRY.listen(v -> ASLEEP = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        MANA_RESTORATION_ENTRY.listen(v -> MANA_RESTORATION = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        ENERGY_RESTORATION_ENTRY.listen(v -> ENERGY_RESTORATION = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        SHRINKING_ENTRY.listen(v -> SHRINKING = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        ENLARGEMENT_ENTRY.listen(v -> ENLARGEMENT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        AIR_ELEMENT_ENTRY.listen(v -> AIR_ELEMENT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        EARTH_ELEMENT_ENTRY.listen(v -> EARTH_ELEMENT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        FIRE_ELEMENT_ENTRY.listen(v -> FIRE_ELEMENT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        WATER_ELEMENT_ENTRY.listen(v -> WATER_ELEMENT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        BLINDED_ENTRY.listen(v -> BLINDED = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        CAMOUFLAGE_ENTRY.listen(v -> CAMOUFLAGE = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        FOUL_PLAY_ENTRY.listen(v -> FOUL_PLAY = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        INVULNERABILITY_ENTRY.listen(v -> INVULNERABILITY = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        THORNS_ENTRY.listen(v -> THORNS = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        SHIELD_ENTRY.listen(v -> SHIELD = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        AP_SHIELD_ENTRY.listen(v -> AP_SHIELD = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        AD_SHIELD_ENTRY.listen(v -> AD_SHIELD = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        BANISHMENT_ENTRY.listen(v -> BANISHMENT = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        REVEALING_ENTRY.listen(v -> REVEALING = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        GRIEVOUS_WOUNDS_ENTRY.listen(v -> GRIEVOUS_WOUNDS = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
        SUN_RESISTANCE_ENTRY.listen(v -> SUN_RESISTANCE = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(v));
    }
}
