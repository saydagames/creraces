package mc.sayda.creraces.registry;

import mc.sayda.creraces.CreRaces;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/**
 * Keys for the mod's enchantments, which are in data/creraces/enchantment/ since 1.21. They have no
 * effects of their own, see TaxingDrops and ResourceTicker (sun protection).
 */
public class ModEnchantments {

    public static final ResourceKey<Enchantment> SUN_PROTECTION = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "sun_protection"));

    public static final ResourceKey<Enchantment> TAXING = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "taxing"));

    /** Null if a datapack removed it. */
    public static Holder<Enchantment> get(Level level, ResourceKey<Enchantment> key) {
        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key).orElse(null);
    }

    /** 0 if the stack doesn't have it. */
    public static int levelOn(Level level, ResourceKey<Enchantment> key, ItemStack stack) {
        Holder<Enchantment> holder = get(level, key);
        return holder == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }
}
