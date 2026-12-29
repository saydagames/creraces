package mc.sayda.creraces.enchantment;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModEnchantments;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Taxing turns each stack a mob would drop into a coin: a Dime with a 10% chance per level,
 * otherwise a Penny. Doesn't work on players and #creraces:untaxable (bosses).
 */
public final class TaxingDrops {
    private static final TagKey<EntityType<?>> UNTAXABLE = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "untaxable"));
    private static final float DIME_CHANCE_PER_LEVEL = 0.1f;

    // The Taxing level while a loot table is dropping, otherwise 0
    private static final ThreadLocal<Integer> ACTIVE_LEVEL = ThreadLocal.withInitial(() -> 0);

    private TaxingDrops() {
    }

    /** Called before the loot table drops. */
    public static void begin(LivingEntity victim, DamageSource source) {
        if (victim.level().isClientSide() || victim instanceof Player || victim.getType().is(UNTAXABLE)
                || !(source.getEntity() instanceof LivingEntity killer)) {
            return;
        }
        var taxing = ModEnchantments.get(killer.level(), ModEnchantments.TAXING);
        int level = taxing != null ? EnchantmentHelper.getEnchantmentLevel(taxing, killer) : 0;
        ACTIVE_LEVEL.set(level);
    }

    /** Called after the loot table dropped. */
    public static void end() {
        ACTIVE_LEVEL.set(0);
    }

    /** The stack itself, or a coin during a Taxing kill. */
    public static ItemStack taxed(LivingEntity victim, ItemStack stack) {
        int level = ACTIVE_LEVEL.get();
        if (level <= 0 || stack.isEmpty()) {
            return stack;
        }
        boolean dime = victim.getRandom().nextFloat() < DIME_CHANCE_PER_LEVEL * level;
        return new ItemStack(dime ? ModItems.DIME.get() : ModItems.PENNY.get());
    }
}
