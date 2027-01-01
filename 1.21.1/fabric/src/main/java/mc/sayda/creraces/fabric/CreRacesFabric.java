package mc.sayda.creraces.fabric;

import dev.architectury.platform.Platform;
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeModConfigEvents;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfigSpec;
import mc.sayda.creraces.fabric.compat.TrinketsBeltCompat;
import mc.sayda.creraces.registry.ModPotions;
import mc.sayda.creraces.util.PlatformServices;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.neoforged.fml.config.ModConfig;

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
                ResourceKey.create(Registries.PLACED_FEATURE,
                        ResourceLocation.fromNamespaceAndPath("creraces", "essence_vortex")));
        FabricBrewingRecipeRegistryBuilder.BUILD.register(ModPotions::addMixes);
    }

    /**
     * Same config files as on NeoForge, using Forge Config API Port. Files load when they are
     * registered, so add the listeners first.
     */
    private static void registerConfigs() {
        NeoForgeModConfigEvents.loading(CreRaces.MODID)
                .register(config -> CreRacesConfigSpec.apply(config.getSpec()));
        NeoForgeModConfigEvents.reloading(CreRaces.MODID)
                .register(config -> CreRacesConfigSpec.apply(config.getSpec()));
        NeoForgeConfigRegistry registry = NeoForgeConfigRegistry.INSTANCE;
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
