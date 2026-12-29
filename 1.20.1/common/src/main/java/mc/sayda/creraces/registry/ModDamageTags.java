package mc.sayda.creraces.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

public class ModDamageTags {
    public static final TagKey<DamageType> IS_PHYSICAL = TagKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("creraces", "is_physical"));
    public static final TagKey<DamageType> IS_MAGIC = TagKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("creraces", "is_magic"));
    public static final TagKey<DamageType> IS_TRUE = TagKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("creraces", "is_true"));
    public static final TagKey<DamageType> NO_KNOCKBACK = TagKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("minecraft", "no_knockback"));
    public static final TagKey<DamageType> CANNOT_CRITICALLY_STRIKE =
            TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("creraces", "cannot_critically_strike"));
    /** Mobs killed by it drop cooked loot, as if burning. */
    public static final TagKey<DamageType> SMELTS_LOOT = TagKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("creraces", "smelts_loot"));
}
