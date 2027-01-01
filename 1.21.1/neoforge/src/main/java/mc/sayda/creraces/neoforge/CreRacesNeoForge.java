package mc.sayda.creraces.neoforge;

import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.MiniFluids;
import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.config.CreRacesConfigSpec;
import mc.sayda.creraces.neoforge.compat.CuriosBeltCompat;
import mc.sayda.creraces.neoforge.migration.LegacyBlockRemaps;
import mc.sayda.creraces.neoforge.migration.LegacyMigrationHooks;
import mc.sayda.creraces.registry.ModPotions;
import mc.sayda.creraces.util.PlatformServices;
import mc.sayda.creraces.worldgen.VeilwoodBiomeInjector;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mod(CreRaces.MODID)
public class CreRacesNeoForge {

    /** Used by FairyFluidTypeMixin for Fluid.getFluidType(). */
    public static DeferredHolder<FluidType, FluidType> FAIRY_FLUID_TYPE;
    public static DeferredHolder<FluidType, FluidType> ETERVEIL_FLUID_TYPE;

    /**
     * Fluid types that count as water, for splashes, fall distance and fire (see
     * WaterEquivalentFluidMixin). NeoForge only checks for its own WATER_TYPE. Without Fairy
     * Source, since water makes fairy wings soggy.
     */
    public static final List<DeferredHolder<FluidType, FluidType>> WATER_EQUIVALENT_FLUID_TYPES = new ArrayList<>();

    public CreRacesNeoForge(IEventBus modBus, ModContainer container) {
        // Before CreRaces.init(), to run its join handler before IncidentResolver
        LegacyMigrationHooks.init();
        LegacyBlockRemaps.init();
        CreRacesNeoForgeVillagerTrades.init();
        MiniFluids.loaderFluids = new NeoForgeMiniFluids();
        MiniBlockEntity.loaderBlockEntities = new MiniBlockEntity.LoaderBlockEntities() {
            @Override
            public void loaded(BlockEntity entity) {
                entity.onLoad();
            }

            @Override
            public void chunkUnloaded(BlockEntity entity) {
                entity.onChunkUnloaded();
            }
        };
        CreRacesNeoForgeVillageStructures.init();

        PlatformServices.fakePlayer = FakePlayerFactory::get;
        // Optional dependency, beltFinder returns nothing without it
        if (Platform.isModLoaded("curios")) {
            PlatformServices.beltFinder = CuriosBeltCompat::findBelt;
        }

        // Files update CreRacesConfig when they load or change
        modBus.addListener((ModConfigEvent.Loading event) -> CreRacesConfigSpec.apply(event.getConfig().getSpec()));
        modBus.addListener((ModConfigEvent.Reloading event) -> CreRacesConfigSpec.apply(event.getConfig().getSpec()));
        container.registerConfig(ModConfig.Type.COMMON, CreRacesConfigSpec.COMMON_SPEC,
                "creraces/creraces-common.toml");
        container.registerConfig(ModConfig.Type.CLIENT, CreRacesConfigSpec.CLIENT_SPEC,
                "creraces/creraces-client.toml");
        container.registerConfig(ModConfig.Type.COMMON, CreRacesConfigSpec.ENTITIES_SPEC,
                "creraces/creraces-entities.toml");
        container.registerConfig(ModConfig.Type.COMMON, CreRacesConfigSpec.WORLDGEN_SPEC,
                "creraces/creraces-worldgen.toml");

        registerFluidTypes(modBus);

        // This event is on the game bus
        NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent event) -> ModPotions.addMixes(event.getBuilder()));

        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            VeilwoodBiomeInjector.init();
            if (VeilwoodBiomeInjector.isEnabled() && !Platform.isModLoaded("terrablender")) {
                CreRaces.LOGGER.warn(
                        "[CreRaces] Veilwood Forest requires TerraBlender on NeoForge. Install TerraBlender or set veilwood_forest_enabled=false in config.");
            }
        }));

        CreRaces.init();
        EnvExecutor.runInEnv(Env.CLIENT, () -> CreRacesClient::init);
    }

    /** One FluidType for both the source and flowing fluid. */
    private static void registerFluidTypes(IEventBus modBus) {
        DeferredRegister<FluidType> fluidTypes =
                DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreRaces.MODID);

        FluidType.Properties fairyProps = FluidType.Properties.create().density(1000).viscosity(1000).lightLevel(7)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
        FAIRY_FLUID_TYPE = fluidTypes.register("fairy_source", () -> new FluidType(fairyProps) {
            @Override
            public boolean canConvertToSource(FluidState state, LevelReader reader, BlockPos pos) {
                return CreRacesConfig.FAIRY_SOURCE_CONVERSION_ENABLED.get();
            }

            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    private static final ResourceLocation STILL =
                            ResourceLocation.fromNamespaceAndPath("creraces", "block/fairy_source_still");
                    private static final ResourceLocation FLOW =
                            ResourceLocation.fromNamespaceAndPath("creraces", "block/fairy_source_flow");
                    @Override public ResourceLocation getStillTexture() { return STILL; }
                    @Override public ResourceLocation getFlowingTexture() { return FLOW; }
                    /** 0xAA is about 67% opacity. */
                    @Override public int getTintColor() { return 0xAAFFFFFF; }
                });
            }
        });

        FluidType.Properties eterveilProps = FluidType.Properties.create().density(1000).viscosity(1000).lightLevel(1);
        ETERVEIL_FLUID_TYPE = fluidTypes.register("eterveil", () -> new FluidType(eterveilProps) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    private static final ResourceLocation STILL =
                            ResourceLocation.fromNamespaceAndPath("creraces", "block/eterveil_still");
                    private static final ResourceLocation FLOW =
                            ResourceLocation.fromNamespaceAndPath("creraces", "block/eterveil_flow");
                    @Override public ResourceLocation getStillTexture() { return STILL; }
                    @Override public ResourceLocation getFlowingTexture() { return FLOW; }
                });
            }
        });

        WATER_EQUIVALENT_FLUID_TYPES.add(ETERVEIL_FLUID_TYPE);
        fluidTypes.register(modBus);
    }
}
