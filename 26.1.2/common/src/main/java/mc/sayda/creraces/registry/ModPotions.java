package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;

public class ModPotions {

    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(CreRaces.MODID, Registries.POTION);

    public static final RegistrySupplier<Potion> REVEALING = POTIONS.register("revealing",
            () -> new Potion("creraces.revealing", new MobEffectInstance(ModMobEffects.REVEALING, 1)));

    public static final RegistrySupplier<Potion> BANISHMENT = POTIONS.register("banishment",
            () -> new Potion("creraces.banishment", new MobEffectInstance(ModMobEffects.BANISHMENT, 1)));

    public static final RegistrySupplier<Potion> SHRINKING = POTIONS.register("shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING, 3600)));
    public static final RegistrySupplier<Potion> LONG_SHRINKING = POTIONS.register("long_shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING, 9600)));
    public static final RegistrySupplier<Potion> STRONG_SHRINKING = POTIONS.register("strong_shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING, 3600, 1)));
    public static final RegistrySupplier<Potion> LONG_STRONG_SHRINKING = POTIONS.register("long_strong_shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING, 9600, 1)));

    public static final RegistrySupplier<Potion> ENLARGEMENT = POTIONS.register("enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT, 3600)));
    public static final RegistrySupplier<Potion> LONG_ENLARGEMENT = POTIONS.register("long_enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT, 9600)));
    public static final RegistrySupplier<Potion> STRONG_ENLARGEMENT = POTIONS.register("strong_enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT, 3600, 1)));
    public static final RegistrySupplier<Potion> LONG_STRONG_ENLARGEMENT = POTIONS.register("long_strong_enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT, 9600, 1)));

    // Refill part of the mana or energy at once
    public static final RegistrySupplier<Potion> MANA = POTIONS.register("mana",
            () -> new Potion("creraces.mana", new MobEffectInstance(ModMobEffects.MANA_RESTORATION)));
    public static final RegistrySupplier<Potion> ENERGY = POTIONS.register("energy",
            () -> new Potion("creraces.energy", new MobEffectInstance(ModMobEffects.ENERGY_RESTORATION)));

    /**
     * Recipes for all potions here except Banishment. Uses the registry's own holders, a potion
     * with a RegistrySupplier can't be saved ("Unregistered holder").
     */
    public static void addMixes(PotionBrewing.Builder builder) {
        builder.addMix(Potions.AWKWARD, ModItems.VEIL_BLOOM_ITEM.get(), holder(REVEALING));
        builder.addMix(Potions.AWKWARD, ModItems.VEIL_MUSHROOM_ITEM.get(), holder(SHRINKING));
        builder.addMix(holder(SHRINKING), Items.REDSTONE, holder(LONG_SHRINKING));
        builder.addMix(holder(SHRINKING), Items.GLOWSTONE_DUST, holder(STRONG_SHRINKING));
        builder.addMix(holder(STRONG_SHRINKING), Items.REDSTONE, holder(LONG_STRONG_SHRINKING));
        builder.addMix(holder(LONG_SHRINKING), Items.GLOWSTONE_DUST, holder(LONG_STRONG_SHRINKING));
        builder.addMix(Potions.AWKWARD, ModItems.VEIL_WILLOW_BERRIES.get(), holder(ENLARGEMENT));
        builder.addMix(holder(ENLARGEMENT), Items.REDSTONE, holder(LONG_ENLARGEMENT));
        builder.addMix(holder(ENLARGEMENT), Items.GLOWSTONE_DUST, holder(STRONG_ENLARGEMENT));
        builder.addMix(holder(STRONG_ENLARGEMENT), Items.REDSTONE, holder(LONG_STRONG_ENLARGEMENT));
        builder.addMix(holder(LONG_ENLARGEMENT), Items.GLOWSTONE_DUST, holder(LONG_STRONG_ENLARGEMENT));
        builder.addMix(Potions.AWKWARD, Items.LAPIS_LAZULI, holder(MANA));
        builder.addMix(Potions.AWKWARD, Items.GLOW_BERRIES, holder(ENERGY));
    }

    private static Holder<Potion> holder(RegistrySupplier<Potion> potion) {
        return BuiltInRegistries.POTION.wrapAsHolder(potion.get());
    }

    public static void register() {
        POTIONS.register();
    }
}
