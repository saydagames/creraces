package mc.sayda.creraces.registry;

import dev.architectury.platform.Platform;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

public class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(CreRaces.MODID,
            Registries.ATTRIBUTE);

    // Resources
    private static final RegistrySupplier<Attribute> MAX_MANA_ENTRY = ATTRIBUTES.register("max_mana",
            () -> new RangedAttribute("attribute.creraces.max_mana",
                    500.0, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> MAX_RAGE_ENTRY = ATTRIBUTES.register("max_rage",
            () -> new RangedAttribute("attribute.creraces.max_rage",
                    100.0, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> MAX_ENERGY_ENTRY = ATTRIBUTES.register("max_energy",
            () -> new RangedAttribute("attribute.creraces.max_energy",
                    200.0, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> MAX_GRIT_ENTRY = ATTRIBUTES.register("max_grit",
            () -> new RangedAttribute("attribute.creraces.max_grit",
                    100.0, 0.0, 1000.0).setSyncable(true));

    // RPG stats
    private static final RegistrySupplier<Attribute> ABILITY_POWER_ENTRY = ATTRIBUTES.register("ability_power",
            () -> new RangedAttribute("attribute.creraces.ability_power", 0.0, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> ATTACK_DAMAGE_ENTRY = ATTRIBUTES.register("attack_damage",
            () -> new RangedAttribute("attribute.creraces.attack_damage", 0.0, 0.0, 1000.0).setSyncable(true));

    /**
     * Critical strike chance (0.25 = 25%), 5% by default like in Apothic Attributes. Can crit
     * several times above 1.0, see CriticalStrikes.
     */
    private static final RegistrySupplier<Attribute> CRIT_RATE_ENTRY = ATTRIBUTES.register("crit_rate",
            () -> new RangedAttribute("attribute.creraces.crit_rate", 0.05, 0.0, 10.0).setSyncable(true));

    /** Damage multiplier for critical strikes (1.5 = 150%). */
    private static final RegistrySupplier<Attribute> CRIT_DAMAGE_ENTRY = ATTRIBUTES.register("crit_damage",
            () -> new RangedAttribute("attribute.creraces.crit_damage", 1.5, 1.0, 100.0).setSyncable(true));

    /** Cooldown reduction in percent, limited by ABILITY_HASTE_CAP. */
    private static final RegistrySupplier<Attribute> ABILITY_HASTE_ENTRY = ATTRIBUTES.register("ability_haste",
            () -> new RangedAttribute("attribute.creraces.ability_haste", 0.0, 0.0, 100.0).setSyncable(true));

    // Regeneration and decay
    private static final RegistrySupplier<Attribute> MANA_REGEN_ENTRY = ATTRIBUTES.register("mana_regeneration",
            () -> new RangedAttribute("attribute.creraces.mana_regen", 0.1, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> ENERGY_REGEN_ENTRY = ATTRIBUTES.register("energy_regeneration",
            () -> new RangedAttribute("attribute.creraces.energy_regen", 0.25, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> GRIT_DECAY_ENTRY = ATTRIBUTES.register("grit_decay",
            () -> new RangedAttribute("attribute.creraces.grit_decay", 0.25, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> RAGE_DECAY_ENTRY = ATTRIBUTES.register("rage_decay",
            () -> new RangedAttribute("attribute.creraces.rage_decay", 0.25, 0.0, 1000.0).setSyncable(true));

    private static final RegistrySupplier<Attribute> DOUBLE_JUMP_ENTRY = ATTRIBUTES.register("double_jump",
            () -> new RangedAttribute("attribute.creraces.double_jump", 0.0, 0.0, 10.0).setSyncable(true));

    // Combat stats like in LoL. resolve() uses the ones from Apothic Attributes if it's installed

    /** Multiplier for all healing (1.0 = 100%). */
    private static final RegistrySupplier<Attribute> HEALING_RECEIVED_ENTRY = ATTRIBUTES.register("healing_received",
            () -> new RangedAttribute("attribute.creraces.healing_received", 1.0, 0.0, 100.0).setSyncable(true));

    /** Flat armor penetration. */
    private static final RegistrySupplier<Attribute> ARMOR_PIERCE_ENTRY = ATTRIBUTES.register("armor_pierce",
            () -> new RangedAttribute("attribute.creraces.armor_pierce", 0.0, 0.0, 1000.0).setSyncable(true));

    /** Percentage of the target's armor to ignore (0.3 = 30%). */
    private static final RegistrySupplier<Attribute> ARMOR_SHRED_ENTRY = ATTRIBUTES.register("armor_shred",
            () -> new RangedAttribute("attribute.creraces.armor_shred", 0.0, 0.0, 1.0).setSyncable(true));

    /** Flat magic resistance, damage is multiplied by 100 / (100 + MR). */
    private static final RegistrySupplier<Attribute> MAGIC_RESIST_ENTRY = ATTRIBUTES.register("magic_resist",
            () -> new RangedAttribute("attribute.creraces.magic_resist", 0.0, 0.0, 1000.0).setSyncable(true));

    /** Flat magic penetration. */
    private static final RegistrySupplier<Attribute> MAGIC_PIERCE_ENTRY = ATTRIBUTES.register("magic_pierce",
            () -> new RangedAttribute("attribute.creraces.magic_pierce", 0.0, 0.0, 1000.0).setSyncable(true));

    /** Percentage of the target's magic resistance to ignore (0.3 = 30%). */
    private static final RegistrySupplier<Attribute> MAGIC_SHRED_ENTRY = ATTRIBUTES.register("magic_shred",
            () -> new RangedAttribute("attribute.creraces.magic_shred", 0.0, 0.0, 1.0).setSyncable(true));

    /** Added to a crafted spell's total, which can't be above 0. With -10 spells can be worth up to 10. */
    private static final RegistrySupplier<Attribute> SPELL_BALANCE_ENTRY = ATTRIBUTES.register("spell_balance",
            () -> new RangedAttribute("attribute.creraces.spell_balance", 0.0, -1000.0, 1000.0).setSyncable(true));

    // Always use these and not the RegistrySupplier. It's also a Holder, but not the registry's own
    // Holder.Reference: attribute syncing rejects it, and AttributeSupplier compares holders by
    // identity
    public static Holder<Attribute> MAX_MANA;
    public static Holder<Attribute> MAX_RAGE;
    public static Holder<Attribute> MAX_ENERGY;
    public static Holder<Attribute> MAX_GRIT;
    public static Holder<Attribute> ABILITY_POWER;
    public static Holder<Attribute> ATTACK_DAMAGE;
    public static Holder<Attribute> CRIT_RATE;
    public static Holder<Attribute> CRIT_DAMAGE;
    public static Holder<Attribute> ABILITY_HASTE;
    public static Holder<Attribute> MANA_REGEN;
    public static Holder<Attribute> ENERGY_REGEN;
    public static Holder<Attribute> GRIT_DECAY;
    public static Holder<Attribute> RAGE_DECAY;
    public static Holder<Attribute> DOUBLE_JUMP;
    public static Holder<Attribute> HEALING_RECEIVED;
    public static Holder<Attribute> ARMOR_PIERCE;
    public static Holder<Attribute> ARMOR_SHRED;
    public static Holder<Attribute> MAGIC_RESIST;
    public static Holder<Attribute> MAGIC_PIERCE;
    public static Holder<Attribute> MAGIC_SHRED;
    public static Holder<Attribute> SPELL_BALANCE;

    private static boolean initialized = false;

    public static final String APOTHIC_ID = "apothic_attributes";

    /** Apothic Attributes' id on 1.20.1, then called AttributesLib. */
    private static final String OLD_APOTHIC_ID = "attributeslib";

    public static boolean isApothicLoaded() {
        return Platform.isModLoaded(APOTHIC_ID);
    }

    /** Null if there is no such attribute. */
    private static Holder<Attribute> holderFor(String namespace, String path) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .map(h -> (Holder<Attribute>) h).orElse(null);
    }

    /** Returns Apothic's version of the attribute if the mod is installed. */
    public static Holder<Attribute> resolve(Holder<Attribute> attr) {
        if (attr == null || !isApothicLoaded())
            return attr;

        ResourceLocation id = attr.unwrapKey().map(ResourceKey::location).orElse(null);
        if (id == null || !id.getNamespace().equals(CreRaces.MODID))
            return attr;

        Holder<Attribute> apothic = holderFor(APOTHIC_ID, apothicName(id.getPath()));
        return apothic != null ? apothic : attr;
    }

    /** Most have the same name. */
    private static String apothicName(String path) {
        return switch (path) {
            case "crit_rate" -> "crit_chance";
            case "ability_haste" -> "cooldown_reduction";
            default -> path;
        };
    }

    /** Whether it's stored as 0.0-1.0 and not 0-100: crit rate, both shreds and Apothic's. */
    public static boolean isPercentAttribute(Holder<Attribute> attr) {
        if (attr == null)
            return false;
        ResourceLocation id = attr.unwrapKey().map(ResourceKey::location).orElse(null);
        if (id == null)
            return false;

        return switch (id.getPath()) {
            case "crit_rate", "crit_chance", "cooldown_reduction", "armor_shred", "magic_shred", "prot_shred",
                    "life_steal", "overheal", "current_hp_damage", "dodge_chance" -> true;
            default -> false;
        };
    }

    /**
     * Finds an attribute by id, or Apothic's version if the mod is installed. Apothic's own
     * attributes also work with their id from 1.20.1.
     */
    public static Holder<Attribute> getAttribute(ResourceLocation id) {
        if (id == null)
            return null;
        String namespace = id.getNamespace().equals(OLD_APOTHIC_ID) ? APOTHIC_ID : id.getNamespace();
        return resolve(holderFor(namespace, id.getPath()));
    }

    public static void init() {
        if (initialized)
            return;
        ATTRIBUTES.register();
        MAX_MANA_ENTRY.listen(v -> MAX_MANA = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MAX_RAGE_ENTRY.listen(v -> MAX_RAGE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MAX_ENERGY_ENTRY.listen(v -> MAX_ENERGY = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MAX_GRIT_ENTRY.listen(v -> MAX_GRIT = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        ABILITY_POWER_ENTRY.listen(v -> ABILITY_POWER = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        ATTACK_DAMAGE_ENTRY.listen(v -> ATTACK_DAMAGE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        CRIT_RATE_ENTRY.listen(v -> CRIT_RATE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        CRIT_DAMAGE_ENTRY.listen(v -> CRIT_DAMAGE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        ABILITY_HASTE_ENTRY.listen(v -> ABILITY_HASTE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MANA_REGEN_ENTRY.listen(v -> MANA_REGEN = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        ENERGY_REGEN_ENTRY.listen(v -> ENERGY_REGEN = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        GRIT_DECAY_ENTRY.listen(v -> GRIT_DECAY = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        RAGE_DECAY_ENTRY.listen(v -> RAGE_DECAY = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        DOUBLE_JUMP_ENTRY.listen(v -> DOUBLE_JUMP = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        HEALING_RECEIVED_ENTRY.listen(v -> HEALING_RECEIVED = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        ARMOR_PIERCE_ENTRY.listen(v -> ARMOR_PIERCE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        ARMOR_SHRED_ENTRY.listen(v -> ARMOR_SHRED = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MAGIC_RESIST_ENTRY.listen(v -> MAGIC_RESIST = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MAGIC_PIERCE_ENTRY.listen(v -> MAGIC_PIERCE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        MAGIC_SHRED_ENTRY.listen(v -> MAGIC_SHRED = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        SPELL_BALANCE_ENTRY.listen(v -> SPELL_BALANCE = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(v));
        initialized = true;
    }
}
