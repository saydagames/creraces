package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;

public class ModPotions {

    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(CreRaces.MODID, Registries.POTION);

    public static final RegistrySupplier<Potion> REVEALING = POTIONS.register("revealing",
            () -> new Potion("creraces.revealing", new MobEffectInstance(ModMobEffects.REVEALING.get(), 1)));

    public static final RegistrySupplier<Potion> BANISHMENT = POTIONS.register("banishment",
            () -> new Potion("creraces.banishment", new MobEffectInstance(ModMobEffects.BANISHMENT.get(), 1)));

    public static final RegistrySupplier<Potion> SHRINKING = POTIONS.register("shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING.get(), 3600)));
    public static final RegistrySupplier<Potion> LONG_SHRINKING = POTIONS.register("long_shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING.get(), 9600)));
    public static final RegistrySupplier<Potion> STRONG_SHRINKING = POTIONS.register("strong_shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING.get(), 3600, 1)));
    public static final RegistrySupplier<Potion> LONG_STRONG_SHRINKING = POTIONS.register("long_strong_shrinking",
            () -> new Potion("creraces.shrinking", new MobEffectInstance(ModMobEffects.SHRINKING.get(), 9600, 1)));

    public static final RegistrySupplier<Potion> ENLARGEMENT = POTIONS.register("enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT.get(), 3600)));
    public static final RegistrySupplier<Potion> LONG_ENLARGEMENT = POTIONS.register("long_enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT.get(), 9600)));
    public static final RegistrySupplier<Potion> STRONG_ENLARGEMENT = POTIONS.register("strong_enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT.get(), 3600, 1)));
    public static final RegistrySupplier<Potion> LONG_STRONG_ENLARGEMENT = POTIONS.register("long_strong_enlargement",
            () -> new Potion("creraces.enlargement", new MobEffectInstance(ModMobEffects.ENLARGEMENT.get(), 9600, 1)));

    // Refill part of the mana or energy at once
    public static final RegistrySupplier<Potion> MANA = POTIONS.register("mana",
            () -> new Potion("creraces.mana", new MobEffectInstance(ModMobEffects.MANA_RESTORATION.get())));
    public static final RegistrySupplier<Potion> ENERGY = POTIONS.register("energy",
            () -> new Potion("creraces.energy", new MobEffectInstance(ModMobEffects.ENERGY_RESTORATION.get())));

    public static void register() {
        POTIONS.register();
    }
}
