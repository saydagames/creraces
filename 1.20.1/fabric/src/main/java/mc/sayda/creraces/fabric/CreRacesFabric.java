package mc.sayda.creraces.fabric;

import dev.architectury.platform.Platform;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import fuzs.forgeconfigapiport.api.config.v2.ModConfigEvents;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfigSpec;
import mc.sayda.creraces.fabric.compat.TrinketsBeltCompat;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModPotions;
import mc.sayda.creraces.util.PlatformServices;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraftforge.fml.config.ModConfig;

public class CreRacesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        registerConfigs();
        PlatformServices.fakePlayer = FakePlayer::get;
        // Optional dependency
        if (Platform.isModLoaded("trinkets")) {
            PlatformServices.beltFinder = TrinketsBeltCompat::findBelt;
        }
        CreRaces.init();
        CreRacesFabricVillagerTrades.init();
        CreRacesFabricVillageStructures.init();
        // VeilwoodBiomeInjector.init() is called in CreRacesFabricClient and CreRacesFabricServer.
        // It needs TerraBlender's config, which might not be loaded yet here
        BiomeModifications.addFeature(
                BiomeSelectors.all(),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation("creraces", "essence_vortex")));
        FabricBrewingRecipeRegistry.registerPotionRecipe(
                Potions.AWKWARD,
                Ingredient.of(ModItems.VEIL_BLOOM_ITEM.get()),
                ModPotions.REVEALING.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,
                Ingredient.of(ModItems.VEIL_MUSHROOM_ITEM.get()), ModPotions.SHRINKING.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.SHRINKING.get(),
                Ingredient.of(Items.REDSTONE), ModPotions.LONG_SHRINKING.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.SHRINKING.get(),
                Ingredient.of(Items.GLOWSTONE_DUST), ModPotions.STRONG_SHRINKING.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.STRONG_SHRINKING.get(),
                Ingredient.of(Items.REDSTONE), ModPotions.LONG_STRONG_SHRINKING.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.LONG_SHRINKING.get(),
                Ingredient.of(Items.GLOWSTONE_DUST), ModPotions.LONG_STRONG_SHRINKING.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,
                Ingredient.of(ModItems.VEIL_WILLOW_BERRIES.get()), ModPotions.ENLARGEMENT.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.ENLARGEMENT.get(),
                Ingredient.of(Items.REDSTONE), ModPotions.LONG_ENLARGEMENT.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.ENLARGEMENT.get(),
                Ingredient.of(Items.GLOWSTONE_DUST), ModPotions.STRONG_ENLARGEMENT.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.STRONG_ENLARGEMENT.get(),
                Ingredient.of(Items.REDSTONE), ModPotions.LONG_STRONG_ENLARGEMENT.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(ModPotions.LONG_ENLARGEMENT.get(),
                Ingredient.of(Items.GLOWSTONE_DUST), ModPotions.LONG_STRONG_ENLARGEMENT.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,
                Ingredient.of(Items.LAPIS_LAZULI), ModPotions.MANA.get());
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,
                Ingredient.of(Items.GLOW_BERRIES), ModPotions.ENERGY.get());
    }

    /**
     * Same config files as on Forge, using Forge Config API Port. Files load when they are
     * registered, so add the listeners first.
     */
    private static void registerConfigs() {
        ModConfigEvents.loading(CreRaces.MODID).register(config -> CreRacesConfigSpec.apply(config.getSpec()));
        ModConfigEvents.reloading(CreRaces.MODID).register(config -> CreRacesConfigSpec.apply(config.getSpec()));
        ForgeConfigRegistry registry = ForgeConfigRegistry.INSTANCE;
        registry.register(CreRaces.MODID, ModConfig.Type.COMMON, CreRacesConfigSpec.COMMON_SPEC,
                "creraces/creraces-common.toml");
        registry.register(CreRaces.MODID, ModConfig.Type.CLIENT, CreRacesConfigSpec.CLIENT_SPEC,
                "creraces/creraces-client.toml");
        registry.register(CreRaces.MODID, ModConfig.Type.COMMON, CreRacesConfigSpec.ENTITIES_SPEC,
                "creraces/creraces-entities.toml");
        registry.register(CreRaces.MODID, ModConfig.Type.COMMON, CreRacesConfigSpec.WORLDGEN_SPEC,
                "creraces/creraces-worldgen.toml");
    }
}
