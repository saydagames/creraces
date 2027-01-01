package mc.sayda.creraces.forge;

import dev.architectury.platform.Platform;
import dev.architectury.platform.forge.EventBuses;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.EterveilBlock;
import mc.sayda.creraces.block.FairySourceBlock;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.MiniFluids;
import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.config.CreRacesConfigSpec;
import mc.sayda.creraces.forge.compat.CuriosBeltCompat;
import mc.sayda.creraces.forge.migration.LegacyBlockRemaps;
import mc.sayda.creraces.forge.migration.LegacyMigrationHooks;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModPotions;
import mc.sayda.creraces.util.PlatformServices;
import mc.sayda.creraces.worldgen.VeilwoodBiomeInjector;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.crafting.StrictNBTIngredient;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mod(CreRaces.MODID)
public class CreRacesForge {

    /** Used by FairyFluidTypeMixin for Fluid.getFluidType(). */
    public static RegistryObject<FluidType> FAIRY_FLUID_TYPE;
    public static RegistryObject<FluidType> ETERVEIL_FLUID_TYPE;

    /**
     * Fluid types that count as water, for splashes, fall distance and fire (see
     * WaterEquivalentFluidMixin). Forge only checks for its own WATER_TYPE. Without Fairy Source,
     * since water makes fairy wings soggy.
     */
    public static final List<RegistryObject<FluidType>> WATER_EQUIVALENT_FLUID_TYPES = new ArrayList<>();

    public CreRacesForge() {
        // Before CreRaces.init(), to run its join handler before IncidentResolver
        LegacyMigrationHooks.init();
        LegacyBlockRemaps.init();
        CreRacesForgeVillagerTrades.init();
        MiniFluids.loaderFluids = new ForgeMiniFluids();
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
        CreRacesForgeVillageStructures.init();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        // Files update CreRacesConfig when they load or change
        modBus.addListener((ModConfigEvent.Loading event) -> CreRacesConfigSpec.apply(event.getConfig().getSpec()));
        modBus.addListener((ModConfigEvent.Reloading event) -> CreRacesConfigSpec.apply(event.getConfig().getSpec()));
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CreRacesConfigSpec.COMMON_SPEC,
                "creraces/creraces-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CreRacesConfigSpec.CLIENT_SPEC,
                "creraces/creraces-client.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CreRacesConfigSpec.ENTITIES_SPEC,
                "creraces/creraces-entities.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CreRacesConfigSpec.WORLDGEN_SPEC,
                "creraces/creraces-worldgen.toml");

        EventBuses.registerModEventBus(CreRaces.MODID, modBus);
        PlatformServices.fakePlayer = FakePlayerFactory::get;
        // Optional dependency, beltFinder returns nothing without it
        if (Platform.isModLoaded("curios")) {
            PlatformServices.beltFinder = CuriosBeltCompat::findBelt;
        }

        registerFluidTypes(modBus);

        // Runs before pickupBlock, and other mods could fill the bucket here. So cancel it first
        // for eterveil, and for Fairy Source unless fairy_source_pickup_enabled is on
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (FillBucketEvent event) -> {
            if (event.getTarget() instanceof BlockHitResult blockHit) {
                BlockState state = event.getLevel().getBlockState(blockHit.getBlockPos());
                boolean fairyLocked = state.getBlock() instanceof FairySourceBlock
                        && !CreRacesConfig.FAIRY_SOURCE_PICKUP_ENABLED.get();
                if (fairyLocked || state.getBlock() instanceof EterveilBlock) {
                    event.setCanceled(true);
                }
            }
        });

        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            VeilwoodBiomeInjector.init();
            if (VeilwoodBiomeInjector.isEnabled() && !Platform.isModLoaded("terrablender")) {
                CreRaces.LOGGER.warn(
                        "[CreRaces] Veilwood Forest requires TerraBlender on Forge. Install TerraBlender or set veilwood_forest_enabled=false in config.");
            }
            addMix(Potions.AWKWARD, ModItems.VEIL_BLOOM_ITEM.get(), ModPotions.REVEALING.get());
            addMix(Potions.AWKWARD, ModItems.VEIL_MUSHROOM_ITEM.get(), ModPotions.SHRINKING.get());
            addMix(ModPotions.SHRINKING.get(), Items.REDSTONE, ModPotions.LONG_SHRINKING.get());
            addMix(ModPotions.SHRINKING.get(), Items.GLOWSTONE_DUST, ModPotions.STRONG_SHRINKING.get());
            addMix(ModPotions.STRONG_SHRINKING.get(), Items.REDSTONE, ModPotions.LONG_STRONG_SHRINKING.get());
            addMix(ModPotions.LONG_SHRINKING.get(), Items.GLOWSTONE_DUST, ModPotions.LONG_STRONG_SHRINKING.get());
            addMix(Potions.AWKWARD, ModItems.VEIL_WILLOW_BERRIES.get(), ModPotions.ENLARGEMENT.get());
            addMix(ModPotions.ENLARGEMENT.get(), Items.REDSTONE, ModPotions.LONG_ENLARGEMENT.get());
            addMix(ModPotions.ENLARGEMENT.get(), Items.GLOWSTONE_DUST, ModPotions.STRONG_ENLARGEMENT.get());
            addMix(ModPotions.STRONG_ENLARGEMENT.get(), Items.REDSTONE, ModPotions.LONG_STRONG_ENLARGEMENT.get());
            addMix(ModPotions.LONG_ENLARGEMENT.get(), Items.GLOWSTONE_DUST, ModPotions.LONG_STRONG_ENLARGEMENT.get());
            addMix(Potions.AWKWARD, Items.LAPIS_LAZULI, ModPotions.MANA.get());
            addMix(Potions.AWKWARD, Items.GLOW_BERRIES, ModPotions.ENERGY.get());
        }));

        CreRaces.init();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> CreRacesClient::init);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CreRacesForgeClient.init(modBus));
    }

    /** One FluidType for both the source and flowing fluid. */
    private static void registerFluidTypes(IEventBus modBus) {
        DeferredRegister<FluidType> fluidTypes =
                DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, CreRaces.MODID);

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
                            new ResourceLocation("creraces", "block/fairy_source_still");
                    private static final ResourceLocation FLOW =
                            new ResourceLocation("creraces", "block/fairy_source_flow");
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
                            new ResourceLocation("creraces", "block/eterveil_still");
                    private static final ResourceLocation FLOW =
                            new ResourceLocation("creraces", "block/eterveil_flow");
                    @Override public ResourceLocation getStillTexture() { return STILL; }
                    @Override public ResourceLocation getFlowingTexture() { return FLOW; }
                });
            }
        });

        WATER_EQUIVALENT_FLUID_TYPES.add(ETERVEIL_FLUID_TYPE);
        fluidTypes.register(modBus);
    }

    /** Also checks the input's NBT, since all potions are the same item. */
    private static void addMix(Potion from, Item ingredient, Potion to) {
        BrewingRecipeRegistry.addRecipe(
                StrictNBTIngredient.of(PotionUtils.setPotion(new ItemStack(Items.POTION), from)),
                Ingredient.of(ingredient),
                PotionUtils.setPotion(new ItemStack(Items.POTION), to));
    }
}
