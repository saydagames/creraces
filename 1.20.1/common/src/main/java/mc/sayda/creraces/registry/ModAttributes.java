package mc.sayda.creraces.registry;

import dev.architectury.platform.Platform;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

public class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(CreRaces.MODID,
            Registries.ATTRIBUTE);

    // Resources
    public static final RegistrySupplier<Attribute> MAX_MANA = ATTRIBUTES.register("max_mana",
            () -> new RangedAttribute("attribute.creraces.max_mana",
                    500.0, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> MAX_RAGE = ATTRIBUTES.register("max_rage",
            () -> new RangedAttribute("attribute.creraces.max_rage",
                    100.0, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> MAX_ENERGY = ATTRIBUTES.register("max_energy",
            () -> new RangedAttribute("attribute.creraces.max_energy",
                    200.0, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> MAX_GRIT = ATTRIBUTES.register("max_grit",
            () -> new RangedAttribute("attribute.creraces.max_grit",
                    100.0, 0.0, 1000.0).setSyncable(true));

    // RPG stats
    public static final RegistrySupplier<Attribute> ABILITY_POWER = ATTRIBUTES.register("ability_power",
            () -> new RangedAttribute("attribute.creraces.ability_power", 0.0, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> ATTACK_DAMAGE = ATTRIBUTES.register("attack_damage",
            () -> new RangedAttribute("attribute.creraces.attack_damage", 0.0, 0.0, 1000.0).setSyncable(true));

    /**
     * Critical strike chance (0.25 = 25%), 5% by default like in Apothic Attributes. Can crit
     * several times above 1.0, see CriticalStrikes.
     */
    public static final RegistrySupplier<Attribute> CRIT_RATE = ATTRIBUTES.register("crit_rate",
            () -> new RangedAttribute("attribute.creraces.crit_rate", 0.05, 0.0, 10.0).setSyncable(true));

    /** Damage multiplier for critical strikes (1.5 = 150%). */
    public static final RegistrySupplier<Attribute> CRIT_DAMAGE = ATTRIBUTES.register("crit_damage",
            () -> new RangedAttribute("attribute.creraces.crit_damage", 1.5, 1.0, 100.0).setSyncable(true));

    /** Cooldown reduction in percent, limited by ABILITY_HASTE_CAP. */
    public static final RegistrySupplier<Attribute> ABILITY_HASTE = ATTRIBUTES.register("ability_haste",
            () -> new RangedAttribute("attribute.creraces.ability_haste", 0.0, 0.0, 100.0).setSyncable(true));

    // Regeneration and decay
    public static final RegistrySupplier<Attribute> MANA_REGEN = ATTRIBUTES.register("mana_regeneration",
            () -> new RangedAttribute("attribute.creraces.mana_regen", 0.1, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> ENERGY_REGEN = ATTRIBUTES.register("energy_regeneration",
            () -> new RangedAttribute("attribute.creraces.energy_regen", 0.25, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> GRIT_DECAY = ATTRIBUTES.register("grit_decay",
            () -> new RangedAttribute("attribute.creraces.grit_decay", 0.25, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> RAGE_DECAY = ATTRIBUTES.register("rage_decay",
            () -> new RangedAttribute("attribute.creraces.rage_decay", 0.25, 0.0, 1000.0).setSyncable(true));

    public static final RegistrySupplier<Attribute> DOUBLE_JUMP = ATTRIBUTES.register("double_jump",
            () -> new RangedAttribute("attribute.creraces.double_jump", 0.0, 0.0, 10.0).setSyncable(true));

    // Combat stats like in LoL. resolve() uses the ones from Apothic Attributes if it's installed

    /** Multiplier for all healing (1.0 = 100%). */
    public static final RegistrySupplier<Attribute> HEALING_RECEIVED = ATTRIBUTES.register("healing_received",
            () -> new RangedAttribute("attribute.creraces.healing_received", 1.0, 0.0, 100.0).setSyncable(true));

    /** Flat armor penetration. */
    public static final RegistrySupplier<Attribute> ARMOR_PIERCE = ATTRIBUTES.register("armor_pierce",
            () -> new RangedAttribute("attribute.creraces.armor_pierce", 0.0, 0.0, 1000.0).setSyncable(true));

    /** Percentage of the target's armor to ignore (0.3 = 30%). */
    public static final RegistrySupplier<Attribute> ARMOR_SHRED = ATTRIBUTES.register("armor_shred",
            () -> new RangedAttribute("attribute.creraces.armor_shred", 0.0, 0.0, 1.0).setSyncable(true));

    /** Flat magic resistance, damage is multiplied by 100 / (100 + MR). */
    public static final RegistrySupplier<Attribute> MAGIC_RESIST = ATTRIBUTES.register("magic_resist",
            () -> new RangedAttribute("attribute.creraces.magic_resist", 0.0, 0.0, 1000.0).setSyncable(true));

    /** Flat magic penetration. */
    public static final RegistrySupplier<Attribute> MAGIC_PIERCE = ATTRIBUTES.register("magic_pierce",
            () -> new RangedAttribute("attribute.creraces.magic_pierce", 0.0, 0.0, 1000.0).setSyncable(true));

    /** Percentage of the target's magic resistance to ignore (0.3 = 30%). */
    public static final RegistrySupplier<Attribute> MAGIC_SHRED = ATTRIBUTES.register("magic_shred",
            () -> new RangedAttribute("attribute.creraces.magic_shred", 0.0, 0.0, 1.0).setSyncable(true));

    /** Added to a crafted spell's total, which can't be above 0. With -10 spells can be worth up to 10. */
    public static final RegistrySupplier<Attribute> SPELL_BALANCE = ATTRIBUTES.register("spell_balance",
            () -> new RangedAttribute("attribute.creraces.spell_balance", 0.0, -1000.0, 1000.0).setSyncable(true));

    /** Jump strength, 0.42 is normal. Same as generic.jump_strength in 1.21 (see LivingEntityJumpMixin). */
    public static final RegistrySupplier<Attribute> JUMP_STRENGTH = ATTRIBUTES.register("jump_strength",
            () -> new RangedAttribute("attribute.creraces.jump_strength", 0.42, 0.0, 32.0).setSyncable(true));

    /** Multiplies mining speed. Same as player.block_break_speed in 1.21 (see BlockBreakSpeedMixin). */
    public static final RegistrySupplier<Attribute> BLOCK_BREAK_SPEED = ATTRIBUTES.register("block_break_speed",
            () -> new RangedAttribute("attribute.creraces.block_break_speed", 1.0, 0.0, 1024.0).setSyncable(true));

    private static boolean initialized = false;

    public static final String APOTHIC_ID = "attributeslib";

    public static boolean isApothicLoaded() {
        return Platform.isModLoaded(APOTHIC_ID);
    }

    /** Returns Apothic's version of the attribute if the mod is installed. */
    public static Attribute resolve(RegistrySupplier<Attribute> supplier) {
        if (supplier == null)
            return null;
        if (!isApothicLoaded())
            return supplier.get();

        Attribute apothic = BuiltInRegistries.ATTRIBUTE.get(
                new ResourceLocation(APOTHIC_ID, apothicName(supplier.getId().getPath())));
        return apothic != null ? apothic : supplier.get();
    }

    public static Attribute resolve(Attribute attr) {
        if (attr == null || !isApothicLoaded())
            return attr;

        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attr);
        if (id == null || !id.getNamespace().equals(CreRaces.MODID))
            return attr;

        Attribute apothic = BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation(APOTHIC_ID,
                apothicName(id.getPath())));
        return apothic != null ? apothic : attr;
    }

    /** Most have the same name. */
    private static String apothicName(String path) {
        return path.equals("crit_rate") ? "crit_chance" : path;
    }

    /** Whether it's stored as 0.0-1.0 and not 0-100: crit rate, both shreds and Apothic's. */
    public static boolean isPercentAttribute(Attribute attr) {
        if (attr == null)
            return false;
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attr);
        if (id == null)
            return false;

        return switch (id.getPath()) {
            case "crit_rate", "crit_chance", "armor_shred", "magic_shred", "prot_shred", "life_steal",
                    "overheal", "current_hp_damage", "dodge_chance" -> true;
            default -> false;
        };
    }

    /** Finds an attribute by id, or Apothic's version if the mod is installed. */
    public static Attribute getAttribute(ResourceLocation id) {
        return id == null ? null : resolve(BuiltInRegistries.ATTRIBUTE.getOptional(id).orElse(null));
    }

    public static void init() {
        if (initialized)
            return;
        ATTRIBUTES.register();
        initialized = true;
    }
}
