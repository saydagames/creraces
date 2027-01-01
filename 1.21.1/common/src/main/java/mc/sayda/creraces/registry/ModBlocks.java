package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.block.ConjuredBlock;
import mc.sayda.creraces.block.DonationBoxBlock;
import mc.sayda.creraces.block.DryadExpansionPanelBlock;
import mc.sayda.creraces.block.DryadLeavesFloweringBlock;
import mc.sayda.creraces.block.DryadTotemBlock;
import mc.sayda.creraces.block.ElysianVeilBloomBlock;
import mc.sayda.creraces.block.EssenceCauldronBlock;
import mc.sayda.creraces.block.EterveilBlock;
import mc.sayda.creraces.block.FairySourceBlock;
import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.block.ItemShopBlock;
import mc.sayda.creraces.block.JarBlock;
import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.LevitationStoneBlock;
import mc.sayda.creraces.block.LightOrbBlock;
import mc.sayda.creraces.block.MiniBlock;
import mc.sayda.creraces.block.NaiadStatueBlock;
import mc.sayda.creraces.block.NymphNodeBlock;
import mc.sayda.creraces.block.PhasedBlock;
import mc.sayda.creraces.block.QuestBoardBlock;
import mc.sayda.creraces.block.RatHoleBlock;
import mc.sayda.creraces.block.ResearchTableBlock;
import mc.sayda.creraces.block.RootBlock;
import mc.sayda.creraces.block.RunicAltarBlock;
import mc.sayda.creraces.block.RunicControlPanelBlock;
import mc.sayda.creraces.block.RunicEnhancerBlock;
import mc.sayda.creraces.block.RunicPillarBlock;
import mc.sayda.creraces.block.RunicSteppingStoneBlock;
import mc.sayda.creraces.block.SpellStoneBlock;
import mc.sayda.creraces.block.SpellcraftingTableBlock;
import mc.sayda.creraces.block.SpikesBlock;
import mc.sayda.creraces.block.SummonedDirtBlock;
import mc.sayda.creraces.block.TinkerersWorkshopBlock;
import mc.sayda.creraces.block.ToriiBellBlock;
import mc.sayda.creraces.block.TreeGatewayBlock;
import mc.sayda.creraces.block.VeilMushroomBlock;
import mc.sayda.creraces.block.VeilWillowDrapeBlock;
import mc.sayda.creraces.block.VeilWillowDrapeFloweringBlock;
import mc.sayda.creraces.block.VeilWillowSaplingBlock;
import mc.sayda.creraces.block.VillageHarasserBlock;
import mc.sayda.creraces.block.VolcanicRockBlock;
import mc.sayda.creraces.block.VolcanicRockHardenedBlock;
import mc.sayda.creraces.block.entity.DonationBoxBlockEntity;
import mc.sayda.creraces.block.entity.ElysianVeilBloomBlockEntity;
import mc.sayda.creraces.block.entity.EssenceCauldronBlockEntity;
import mc.sayda.creraces.block.entity.EssenceVortexBlockEntity;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import mc.sayda.creraces.block.entity.ItemShopBlockEntity;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.entity.LevitationStoneBlockEntity;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.entity.PhasedBlockEntity;
import mc.sayda.creraces.block.entity.RatHoleBlockEntity;
import mc.sayda.creraces.block.entity.ResearchTableBlockEntity;
import mc.sayda.creraces.block.entity.RunicAltarBlockEntity;
import mc.sayda.creraces.block.entity.RunicControlPanelBlockEntity;
import mc.sayda.creraces.block.entity.RunicEnhancerBlockEntity;
import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import mc.sayda.creraces.block.entity.SpellStoneBlockEntity;
import mc.sayda.creraces.block.entity.SpellcraftingTableBlockEntity;
import mc.sayda.creraces.block.entity.TinkerersWorkshopBlockEntity;
import mc.sayda.creraces.block.entity.ToriiBellBlockEntity;
import mc.sayda.creraces.block.entity.VeilMushroomBlockEntity;
import mc.sayda.creraces.block.entity.VeilWillowSaplingBlockEntity;
import mc.sayda.creraces.block.entity.VillageHarasserBlockEntity;
import mc.sayda.creraces.world.tree.AutumnTreeGrower;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@SuppressWarnings("null")
public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(CreRaces.MODID, Registries.BLOCK);

    /** Whether a flowering block has something to pick, like apples or berries. */
    public static final BooleanProperty FRUITING = BooleanProperty.create("fruiting");

    // Dryad Woods
    public static final RegistrySupplier<Block> DRYAD_LOG = BLOCKS.register("dryad_log",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f)
                            .sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> DRYAD_LOG_CORE = BLOCKS.register("dryad_log_core",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f)
                            .sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> DRYAD_WOOD = BLOCKS.register("dryad_wood",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f)
                            .sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> DRYAD_PETRIFIED_WOOD = BLOCKS.register("dryad_petrified_wood",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                            .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> DRYAD_PLANKS = BLOCKS.register("dryad_planks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f)
                    .sound(SoundType.WOOD)));

    // Dryad Leaves
    public static final RegistrySupplier<Block> DRYAD_LEAVES = BLOCKS.register("dryad_leaves",
            () -> new LeavesBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.2f)
                            .randomTicks().sound(SoundType.GRASS).noOcclusion()));
    public static final RegistrySupplier<Block> DRYAD_LEAVES_FLOWERING = BLOCKS.register("dryad_leaves_flowering",
            () -> new DryadLeavesFloweringBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.2f)
                            .randomTicks().sound(SoundType.GRASS).noOcclusion()));

    public static final RegistrySupplier<Block> STRIPPED_DRYAD_LOG = BLOCKS.register("stripped_dryad_log",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f)
                            .sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> STRIPPED_DRYAD_WOOD = BLOCKS.register("stripped_dryad_wood",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f)
                            .sound(SoundType.WOOD)));

    // Dryad Signs
    public static final RegistrySupplier<Block> DRYAD_SIGN = BLOCKS.register("dryad_sign",
            () -> new StandingSignBlock(ModWoodTypes.DRYAD,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollission()
                            .strength(1.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> DRYAD_WALL_SIGN = BLOCKS.register("dryad_wall_sign",
            () -> new WallSignBlock(ModWoodTypes.DRYAD,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollission()
                            .strength(1.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> DRYAD_HANGING_SIGN = BLOCKS.register("dryad_hanging_sign",
            () -> new CeilingHangingSignBlock(ModWoodTypes.DRYAD,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollission()
                            .strength(1.0f).sound(SoundType.HANGING_SIGN)));
    public static final RegistrySupplier<Block> DRYAD_WALL_HANGING_SIGN = BLOCKS.register("dryad_wall_hanging_sign",
            () -> new WallHangingSignBlock(ModWoodTypes.DRYAD,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollission()
                            .strength(1.0f).sound(SoundType.HANGING_SIGN)));

    // Dryad Functional/Decorative
    public static final RegistrySupplier<Block> DRYAD_SAPLING = BLOCKS.register("dryad_sapling",
            () -> new SaplingBlock(
                    new TreeGrower("creraces_dryad",
                            Optional.empty(),
                            Optional.of(ResourceKey.create(
                                    Registries.CONFIGURED_FEATURE,
                                    ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "dryad_tree"))),
                            Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)
                            .mapColor(MapColor.COLOR_GREEN)));
    public static final RegistrySupplier<Block> DRYAD_ROOT = BLOCKS.register("dryad_root",
            () -> new RootBlock(
                    RootBlock.getDefaultProperties()));
    public static final RegistrySupplier<Block> DRYAD_LANTERN = BLOCKS.register("dryad_lantern",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(3.5f)
                    .sound(SoundType.WOOD).lightLevel(state -> 15)));
    public static final RegistrySupplier<Block> DRYAD_EXPANSION_PANEL = BLOCKS.register("dryad_expansion_panel",
            () -> new DryadExpansionPanelBlock());

    // Dryad Furniture/Structural
    public static final RegistrySupplier<Block> DRYAD_STAIRS = BLOCKS.register("dryad_stairs",
            () -> new StairBlock(DRYAD_PLANKS.get().defaultBlockState(),
                    BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get())));
    public static final RegistrySupplier<Block> DRYAD_SLAB = BLOCKS.register("dryad_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get())));
    public static final RegistrySupplier<Block> DRYAD_FENCE = BLOCKS.register("dryad_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get())));
    public static final RegistrySupplier<Block> DRYAD_FENCE_GATE = BLOCKS.register("dryad_fence_gate",
            () -> new FenceGateBlock(WoodType.OAK, BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get())));
    public static final RegistrySupplier<Block> DRYAD_BUTTON = BLOCKS.register("dryad_button",
            () -> new ButtonBlock(BlockSetType.OAK, 30,
                    BlockBehaviour.Properties.of().noCollission().strength(0.5f)
                            .pushReaction(PushReaction.DESTROY)));
    public static final RegistrySupplier<Block> DRYAD_PRESSURE_PLATE = BLOCKS.register("dryad_pressure_plate",
            () -> new PressurePlateBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get())));
    public static final RegistrySupplier<Block> DRYAD_TRAPDOOR = BLOCKS.register("dryad_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.OAK,
                    BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()).noOcclusion()));
    public static final RegistrySupplier<Block> DRYAD_DOOR = BLOCKS.register("dryad_door",
            () -> new DoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get())));

    // Fairy Orbs
    public static final RegistrySupplier<Block> SPRING_FAIRY_ORB = BLOCKS.register("spring_fairy_orb",
            () -> new Block(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .lightLevel(state -> 10).noOcclusion()));
    public static final RegistrySupplier<Block> SUMMER_FAIRY_ORB = BLOCKS.register("summer_fairy_orb",
            () -> new Block(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .lightLevel(state -> 10).noOcclusion()));
    public static final RegistrySupplier<Block> AUTUMN_FAIRY_ORB = BLOCKS.register("autumn_fairy_orb",
            () -> new Block(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .lightLevel(state -> 10).noOcclusion()));
    public static final RegistrySupplier<Block> WINTER_FAIRY_ORB = BLOCKS.register("winter_fairy_orb",
            () -> new Block(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .lightLevel(state -> 10).noOcclusion()));
    public static final RegistrySupplier<Block> DAY_FAIRY_ORB = BLOCKS.register("day_fairy_orb",
            () -> new Block(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .lightLevel(state -> 10).noOcclusion()));
    public static final RegistrySupplier<Block> NIGHT_FAIRY_ORB = BLOCKS.register("night_fairy_orb",
            () -> new Block(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .lightLevel(state -> 10).noOcclusion()));

    public static final RegistrySupplier<Block> TORII_BELL = BLOCKS.register("torii_bell",
            () -> new ToriiBellBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.BELL).mapColor(MapColor.COLOR_RED),
                    false));

    public static final RegistrySupplier<Block> WEATHERED_TORII_BELL = BLOCKS.register("weathered_torii_bell",
            () -> new ToriiBellBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.BELL).mapColor(MapColor.COLOR_RED),
                    true));

    public static final RegistrySupplier<Block> RED_STRIPPED_OAK_LOG = BLOCKS.register("red_stripped_oak_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG)
                    .mapColor(MapColor.COLOR_RED)));

    public static final RegistrySupplier<Block> WEATHERED_RED_STRIPPED_OAK_LOG = BLOCKS.register(
            "weathered_red_stripped_oak_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG)
                    .mapColor(MapColor.COLOR_RED)));

    // Nymph Nodes, with their ids from Classic to load in its worlds
    public static final RegistrySupplier<Block> AURAI_SCULPTURE = BLOCKS.register("angelic_sculpture",
            () -> new NymphNodeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.STONE).noOcclusion()));
    public static final RegistrySupplier<Block> NAIAD_STATUE = BLOCKS.register("oceanic_statue",
            () -> new NaiadStatueBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.STONE).noOcclusion()));
    public static final RegistrySupplier<Block> OREAD_IDOL = BLOCKS.register("volcanic_idol",
            () -> new NymphNodeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.STONE).noOcclusion()));

    // Oread
    public static final RegistrySupplier<Block> VOLCANIC_ROCK = BLOCKS.register("volcanic_rock",
            VolcanicRockBlock::new);
    public static final RegistrySupplier<Block> VOLCANIC_ROCK_HARDENED = BLOCKS.register(
            "volcanic_rock_hardened", VolcanicRockHardenedBlock::new);

    // Spirit
    public static final RegistrySupplier<Block> VEIL_WILLOW_LOG = BLOCKS.register("veil_willow_log",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f)
                            .sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_LEAVES = BLOCKS.register("veil_willow_leaves",
            () -> new LeavesBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.2f)
                            .randomTicks().sound(SoundType.GRASS).noOcclusion()
                            .lightLevel(state -> 3)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_DRAPE = BLOCKS.register("veil_willow_drape",
            () -> new VeilWillowDrapeBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.1f)
                            .sound(SoundType.GRASS).noCollission().noOcclusion()
                            .lightLevel(state -> 4)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_DRAPE_FLOWERING = BLOCKS.register(
            "veil_willow_drape_flowering",
            () -> new VeilWillowDrapeFloweringBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.1f)
                            .sound(SoundType.GRASS).noCollission().noOcclusion().randomTicks()
                            .lightLevel(state -> state.getValue(FRUITING) ? 10 : 4)));

    public static final RegistrySupplier<Block> VEIL_WILLOW_WOOD = BLOCKS.register("veil_willow_wood",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(2.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> STRIPPED_VEIL_WILLOW_LOG = BLOCKS.register("stripped_veil_willow_log",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f)
                            .sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> STRIPPED_VEIL_WILLOW_WOOD = BLOCKS.register("stripped_veil_willow_wood",
            () -> new RotatedPillarBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f)
                            .sound(SoundType.WOOD)));

    // Veil Willow Signs
    public static final RegistrySupplier<Block> VEIL_WILLOW_SIGN = BLOCKS.register("veil_willow_sign",
            () -> new StandingSignBlock(ModWoodTypes.VEIL_WILLOW,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollission()
                            .strength(1.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_WALL_SIGN = BLOCKS.register("veil_willow_wall_sign",
            () -> new WallSignBlock(ModWoodTypes.VEIL_WILLOW,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollission()
                            .strength(1.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_HANGING_SIGN = BLOCKS.register("veil_willow_hanging_sign",
            () -> new CeilingHangingSignBlock(ModWoodTypes.VEIL_WILLOW,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollission()
                            .strength(1.0f).sound(SoundType.HANGING_SIGN)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_WALL_HANGING_SIGN =
            BLOCKS.register("veil_willow_wall_hanging_sign",
            () -> new WallHangingSignBlock(ModWoodTypes.VEIL_WILLOW,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollission()
                            .strength(1.0f).sound(SoundType.HANGING_SIGN)));

    public static final RegistrySupplier<Block> VEIL_WILLOW_PLANKS = BLOCKS.register("veil_willow_planks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(2.0f, 3.0f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_STAIRS = BLOCKS.register("veil_willow_stairs",
            () -> new StairBlock(VEIL_WILLOW_PLANKS.get().defaultBlockState(),
                    BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get())));
    public static final RegistrySupplier<Block> VEIL_WILLOW_SLAB = BLOCKS.register("veil_willow_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get())));
    public static final RegistrySupplier<Block> VEIL_WILLOW_FENCE = BLOCKS.register("veil_willow_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get())));
    public static final RegistrySupplier<Block> VEIL_WILLOW_FENCE_GATE = BLOCKS.register("veil_willow_fence_gate",
            () -> new FenceGateBlock(WoodType.OAK, BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get())));
    public static final RegistrySupplier<Block> VEIL_WILLOW_BUTTON = BLOCKS.register("veil_willow_button",
            () -> new ButtonBlock(BlockSetType.OAK, 30,
                    BlockBehaviour.Properties.of().noCollission().strength(0.5f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_PRESSURE_PLATE = BLOCKS.register(
            "veil_willow_pressure_plate",
            () -> new PressurePlateBlock(BlockSetType.OAK,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .noCollission().strength(0.5f).sound(SoundType.WOOD)));
    public static final RegistrySupplier<Block> VEIL_WILLOW_TRAPDOOR = BLOCKS.register("veil_willow_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.OAK,
                    BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()).noOcclusion()));
    public static final RegistrySupplier<Block> VEIL_WILLOW_DOOR = BLOCKS.register("veil_willow_door",
            () -> new DoorBlock(BlockSetType.OAK,
                    BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()).noOcclusion()));
    public static final RegistrySupplier<Block> VEIL_WILLOW_SAPLING = BLOCKS.register("veil_willow_sapling",
            () -> new VeilWillowSaplingBlock(
                    new TreeGrower("creraces_veil_willow",
                            Optional.empty(),
                            Optional.of(ResourceKey.create(
                                    Registries.CONFIGURED_FEATURE,
                                    ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "veil_willow_tree"))),
                            Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)
                            .mapColor(MapColor.COLOR_CYAN)));

    public static final RegistrySupplier<Block> VEIL_MUSHROOM = BLOCKS.register("veil_mushroom",
            () -> new VeilMushroomBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                            .noCollission().instabreak()
                            .sound(SoundType.GRASS).lightLevel(state -> 0)
                            .offsetType(BlockBehaviour.OffsetType.XZ)));

    public static final RegistrySupplier<Block> VEIL_GRIT = BLOCKS.register("veil_grit",
            () -> new ColoredFallingBlock(new ColorRGBA(14406560), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.SNARE)
                    .strength(0.5f).sound(SoundType.SAND)));

    public static final RegistrySupplier<Block> VEIL_BLOOM = BLOCKS.register("veil_bloom",
            () -> new ElysianVeilBloomBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION).randomTicks().noLootTable()
                            .lightLevel(state -> state.getValue(
                                    ElysianVeilBloomBlock.BLOOMING) ? 8 : 0)));

    /** One for each dye colour, slow falling in suspicious stew. */
    public static final Map<DyeColor, RegistrySupplier<Block>> SUMMER_SNOWFLAKES = summerSnowflakes();

    // Ratkin
    /** From the Rat Tunnels ability. */
    public static final RegistrySupplier<Block> RAT_HOLE = BLOCKS.register("rat_hole",
            () -> new RatHoleBlock());

    // Fairy Tree Gateways
    public static final RegistrySupplier<Block> CHERRY_TREE_GATEWAY = BLOCKS.register("cherry_tree_gateway",
            () -> new TreeGatewayBlock(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .sound(SoundType.CHERRY_WOOD).lightLevel(state -> 7)));
    public static final RegistrySupplier<Block> OAK_TREE_GATEWAY = BLOCKS.register("oak_tree_gateway",
            () -> new TreeGatewayBlock(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .sound(SoundType.WOOD).lightLevel(state -> 7)));
    public static final RegistrySupplier<Block> SPRUCE_TREE_GATEWAY = BLOCKS.register("spruce_tree_gateway",
            () -> new TreeGatewayBlock(
                    BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f)
                            .sound(SoundType.WOOD).lightLevel(state -> 7)));

    // Autumn trees of the fairy realm. The textures are coloured, so there is no biome tint
    public static final RegistrySupplier<Block> AUTUMN_LEAVES_ORANGE = BLOCKS.register("autumn_leaves_orange",
            () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.COLOR_ORANGE)));
    public static final RegistrySupplier<Block> AUTUMN_LEAVES_RED = BLOCKS.register("autumn_leaves_red",
            () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.COLOR_RED)));
    public static final RegistrySupplier<Block> AUTUMN_LEAVES_YELLOW = BLOCKS.register("autumn_leaves_yellow",
            () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.COLOR_YELLOW)));

    // Each grows a tree in its colour
    public static final RegistrySupplier<Block> AUTUMN_SAPLING_ORANGE = BLOCKS.register("autumn_sapling_orange",
            () -> new SaplingBlock(AutumnTreeGrower.of("orange"),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_ORANGE)));
    public static final RegistrySupplier<Block> AUTUMN_SAPLING_RED = BLOCKS.register("autumn_sapling_red",
            () -> new SaplingBlock(AutumnTreeGrower.of("red"),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_RED)));
    public static final RegistrySupplier<Block> AUTUMN_SAPLING_YELLOW = BLOCKS.register("autumn_sapling_yellow",
            () -> new SaplingBlock(AutumnTreeGrower.of("yellow"),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_YELLOW)));

    public static final RegistrySupplier<Block> FAIRY_SOURCE_BLOCK = BLOCKS.register("fairy_source",
            () -> new FairySourceBlock(
                    ModFluids.FAIRY_SOURCE.get(),
                    BlockBehaviour.Properties.of()
                            .noCollission().strength(100.0f).noLootTable()
                            .liquid().replaceable()));

    // Classic's Holy Water ("blessed_water"), see LegacyBlockRemaps
    public static final RegistrySupplier<Block> ETERVEIL_BLOCK = BLOCKS.register("eterveil",
            () -> new EterveilBlock(
                    ModFluids.ETERVEIL.get(),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WATER).noCollission().strength(100.0f)
                            .noLootTable().liquid().replaceable()
                            .lightLevel(state -> 1)));

    public static final RegistrySupplier<Block> SUMMONED_DIRT = BLOCKS.register("summoned_dirt",
            SummonedDirtBlock::new);

    /** Placed by spells for a limited time. */
    public static final RegistrySupplier<Block> CONJURED_BLOCK = BLOCKS.register("conjured_block",
            () -> new ConjuredBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.3f).sound(SoundType.AMETHYST).noOcclusion().noLootTable()
                    .lightLevel(state -> state.getValue(ConjuredBlock.POWERED) ? 9 : 6)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    /** Light from a spell, for a limited time. */
    public static final RegistrySupplier<Block> LIGHT_ORB = BLOCKS.register("light_orb",
            () -> new LightOrbBlock(BlockBehaviour.Properties.of().replaceable().instabreak().noCollission()
                    .noOcclusion().noLootTable().sound(SoundType.AMETHYST).pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> 15)
                    .emissiveRendering((state, level, pos) -> true)));

    /** Replaces a block that a spell made intangible, until the spell ends. */
    public static final RegistrySupplier<Block> PHASED_BLOCK = BLOCKS.register("phased_block",
            () -> new PhasedBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable()
                    .strength(-1.0f, 3600000.0f).pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false)));

    public static final RegistrySupplier<Block> SPELLCRAFTING_TABLE = BLOCKS.register("spellcrafting_table",
            () -> new SpellcraftingTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE)));

    public static final RegistrySupplier<Block> SPELL_STONE = BLOCKS.register("spell_stone",
            () -> new SpellStoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));

    // Runic Altar and ritual circle. The altar and enhancers glow if their pillars have fuel
    public static final RegistrySupplier<Block> RUNIC_ALTAR = BLOCKS.register("runic_altar",
            () -> new RunicAltarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)
                    .lightLevel(state -> state.getValue(RunicAltarBlock.ACTIVE) ? 7 : 0)));
    public static final RegistrySupplier<Block> RUNIC_PILLAR = BLOCKS.register("runic_pillar",
            () -> new RunicPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MOSSY_COBBLESTONE).noOcclusion()));
    public static final RegistrySupplier<Block> RUNIC_ENHANCER = BLOCKS.register("runic_enhancer",
            () -> new RunicEnhancerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)
                    .lightLevel(state -> state.getValue(RunicEnhancerBlock.ACTIVE) ? 5 : 0)));
    public static final RegistrySupplier<Block> RUNIC_STEPPING_STONE = BLOCKS.register("runic_stepping_stone",
            () -> new RunicSteppingStoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));
    public static final RegistrySupplier<Block> RUNIC_CONTROL_PANEL = BLOCKS.register("runic_control_panel",
            () -> new RunicControlPanelBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)
                    .lightLevel(state -> state.getValue(RunicControlPanelBlock.RUNNING) ? 9 : 0)));

    // Glows while working
    public static final RegistrySupplier<Block> TINKERERS_WORKSHOP = BLOCKS.register("tinkerers_workshop",
            () -> new TinkerersWorkshopBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SMITHING_TABLE)
                    .lightLevel(state -> state.getValue(TinkerersWorkshopBlock.LIT) ? 7 : 0)));

    // From Classic, the block entity stores the planks
    public static final RegistrySupplier<Block> FAIRY_STAIRS = BLOCKS.register("fairy_stairs",
            () -> new FairyStairsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS).noOcclusion()));

    // From Classic, hurt like a berry bush
    public static final RegistrySupplier<Block> SPIKES = BLOCKS.register("spikes",
            () -> new SpikesBlock(false, BlockBehaviour.Properties.of().strength(0.1f).noCollission().noOcclusion()
                    .sound(SoundType.METAL).pushReaction(PushReaction.DESTROY)));
    public static final RegistrySupplier<Block> POISON_SPIKES = BLOCKS.register("poison_spikes",
            () -> new SpikesBlock(true, BlockBehaviour.Properties.of().strength(0.1f).noCollission()
                    .noOcclusion().sound(SoundType.METAL).pushReaction(PushReaction.DESTROY)));
    // From Classic
    public static final RegistrySupplier<Block> VILLAGE_HARASSER = BLOCKS.register("village_harasser",
            () -> new VillageHarasserBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
                    .strength(1.5f, 6.0f)
                    .requiresCorrectToolForDrops().noOcclusion()));

    // Opens a JSON shop. Set up by operators and unbreakable in survival
    public static final RegistrySupplier<Block> ITEM_SHOP = BLOCKS.register("item_shop",
            () -> new ItemShopBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .strength(-1.0f, 3600000.0f).noLootTable()));

    // From Classic
    public static final RegistrySupplier<Block> JAR = BLOCKS.register("jar",
            () -> new JarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(1.0f, 3600000.0f)
                    .noOcclusion()));

    public static final RegistrySupplier<Block> LEVITATION_STONE = BLOCKS.register("levitation_stone",
            () -> new LevitationStoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).lightLevel(
                    state -> LevitationStoneBlock.lifts(state) ? 7 : 0)));

    // Classic's "dryad_totem", see LegacyBlockRemaps
    public static final RegistrySupplier<Block> DRYAD_TOTEM = BLOCKS.register("forest_totem",
            () -> new DryadTotemBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                            .strength(5.0f, 6.0f).sound(SoundType.WOOD)
                            .noOcclusion()));

    public static final RegistrySupplier<Block> RESEARCH_TABLE = BLOCKS.register("research_table",
            () -> new ResearchTableBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f)
                            .sound(SoundType.WOOD).noOcclusion()));

    public static final RegistrySupplier<Block> DONATION_BOX = BLOCKS.register("donation_box",
            () -> new DonationBoxBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.5f)
                            .sound(SoundType.WOOD).noOcclusion()));

    public static final RegistrySupplier<Block> ESSENCE_CAULDRON = BLOCKS.register("essence_cauldron",
            () -> new EssenceCauldronBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON)));

    public static final RegistrySupplier<Block> QUEST_BOARD = BLOCKS.register("quest_board",
            () -> new QuestBoardBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f)
                            .sound(SoundType.WOOD).noOcclusion()));

    // Holds mini blocks. Registered even if mini build is off, since that's checked when placing them
    public static RegistrySupplier<Block> MINI_BLOCK;
    // The eight blocks of a large block (see LargeBuild)
    public static RegistrySupplier<Block> LARGE_BLOCK;

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister
            .create(CreRaces.MODID, Registries.BLOCK_ENTITY_TYPE);

    public static RegistrySupplier<BlockEntityType<ResearchTableBlockEntity>> RESEARCH_TABLE_ENTITY;
    public static RegistrySupplier<BlockEntityType<SpellcraftingTableBlockEntity>> SPELLCRAFTING_TABLE_ENTITY;
    public static RegistrySupplier<BlockEntityType<DonationBoxBlockEntity>> DONATION_BOX_ENTITY;
    public static RegistrySupplier<BlockEntityType<SpellStoneBlockEntity>> SPELL_STONE_ENTITY;
    public static RegistrySupplier<BlockEntityType<LevitationStoneBlockEntity>> LEVITATION_STONE_ENTITY;
    public static RegistrySupplier<BlockEntityType<RunicAltarBlockEntity>> RUNIC_ALTAR_ENTITY;
    public static RegistrySupplier<BlockEntityType<RunicPillarBlockEntity>> RUNIC_PILLAR_ENTITY;
    public static RegistrySupplier<BlockEntityType<RunicEnhancerBlockEntity>> RUNIC_ENHANCER_ENTITY;
    public static RegistrySupplier<BlockEntityType<RunicControlPanelBlockEntity>> RUNIC_CONTROL_PANEL_ENTITY;
    public static RegistrySupplier<BlockEntityType<TinkerersWorkshopBlockEntity>> TINKERERS_WORKSHOP_ENTITY;
    public static RegistrySupplier<BlockEntityType<FairyStairsBlockEntity>> FAIRY_STAIRS_ENTITY;
    public static RegistrySupplier<BlockEntityType<VillageHarasserBlockEntity>> VILLAGE_HARASSER_ENTITY;
    public static RegistrySupplier<BlockEntityType<ItemShopBlockEntity>> ITEM_SHOP_ENTITY;
    public static RegistrySupplier<BlockEntityType<PhasedBlockEntity>> PHASED_BLOCK_ENTITY;
    public static RegistrySupplier<BlockEntityType<MiniBlockEntity>> MINI_BLOCK_ENTITY;
    public static RegistrySupplier<BlockEntityType<LargeBlockEntity>> LARGE_BLOCK_ENTITY;
    public static RegistrySupplier<BlockEntityType<RatHoleBlockEntity>> RAT_HOLE_ENTITY;
    public static RegistrySupplier<BlockEntityType<BellBlockEntity>> TORII_BELL_ENTITY;
    public static RegistrySupplier<BlockEntityType<VeilMushroomBlockEntity>> VEIL_MUSHROOM_BE;
    public static RegistrySupplier<BlockEntityType<VeilWillowSaplingBlockEntity>> VEIL_WILLOW_SAPLING_BE;
    public static RegistrySupplier<BlockEntityType<ElysianVeilBloomBlockEntity>> VEIL_BLOOM_BE;
    public static RegistrySupplier<BlockEntityType<EssenceCauldronBlockEntity>> ESSENCE_CAULDRON_ENTITY;
    public static RegistrySupplier<BlockEntityType<EssenceVortexBlockEntity>> ESSENCE_VORTEX_ENTITY;

    public static void register() {
        EssenceRegistry.registerBlocks();
        BLOCKS.register();

        RESEARCH_TABLE_ENTITY = BLOCK_ENTITIES.register("research_table",
                () -> BlockEntityType.Builder
                        .of(ResearchTableBlockEntity::new,
                                RESEARCH_TABLE.get())
                        .build(null));

        DONATION_BOX_ENTITY = BLOCK_ENTITIES.register("donation_box",
                () -> BlockEntityType.Builder
                        .of(DonationBoxBlockEntity::new, DONATION_BOX.get())
                        .build(null));

        SPELLCRAFTING_TABLE_ENTITY = BLOCK_ENTITIES.register("spellcrafting_table",
                () -> BlockEntityType.Builder
                        .of(SpellcraftingTableBlockEntity::new, SPELLCRAFTING_TABLE.get())
                        .build(null));

        SPELL_STONE_ENTITY = BLOCK_ENTITIES.register("spell_stone",
                () -> BlockEntityType.Builder
                        .of(SpellStoneBlockEntity::new, SPELL_STONE.get())
                        .build(null));

        LEVITATION_STONE_ENTITY = BLOCK_ENTITIES.register("levitation_stone",
                () -> BlockEntityType.Builder
                        .of(LevitationStoneBlockEntity::new, LEVITATION_STONE.get())
                        .build(null));

        RUNIC_ALTAR_ENTITY = BLOCK_ENTITIES.register("runic_altar",
                () -> BlockEntityType.Builder
                        .of(RunicAltarBlockEntity::new, RUNIC_ALTAR.get())
                        .build(null));

        RUNIC_PILLAR_ENTITY = BLOCK_ENTITIES.register("runic_pillar",
                () -> BlockEntityType.Builder
                        .of(RunicPillarBlockEntity::new, RUNIC_PILLAR.get())
                        .build(null));

        RUNIC_ENHANCER_ENTITY = BLOCK_ENTITIES.register("runic_enhancer",
                () -> BlockEntityType.Builder
                        .of(RunicEnhancerBlockEntity::new, RUNIC_ENHANCER.get())
                        .build(null));

        RUNIC_CONTROL_PANEL_ENTITY = BLOCK_ENTITIES.register("runic_control_panel",
                () -> BlockEntityType.Builder
                        .of(RunicControlPanelBlockEntity::new, RUNIC_CONTROL_PANEL.get())
                        .build(null));

        TINKERERS_WORKSHOP_ENTITY = BLOCK_ENTITIES.register("tinkerers_workshop",
                () -> BlockEntityType.Builder
                        .of(TinkerersWorkshopBlockEntity::new, TINKERERS_WORKSHOP.get())
                        .build(null));

        FAIRY_STAIRS_ENTITY = BLOCK_ENTITIES.register("fairy_stairs",
                () -> BlockEntityType.Builder
                        .of(FairyStairsBlockEntity::new, FAIRY_STAIRS.get())
                        .build(null));

        VILLAGE_HARASSER_ENTITY = BLOCK_ENTITIES.register("village_harasser",
                () -> BlockEntityType.Builder
                        .of(VillageHarasserBlockEntity::new, VILLAGE_HARASSER.get())
                        .build(null));

        ITEM_SHOP_ENTITY = BLOCK_ENTITIES.register("item_shop",
                () -> BlockEntityType.Builder
                        .of(ItemShopBlockEntity::new, ITEM_SHOP.get())
                        .build(null));

        PHASED_BLOCK_ENTITY = BLOCK_ENTITIES.register("phased_block",
                () -> BlockEntityType.Builder
                        .of(PhasedBlockEntity::new, PHASED_BLOCK.get())
                        .build(null));

        MINI_BLOCK = BLOCKS.register("mini_block",
                () -> new MiniBlock(
                        MiniBlock.PROPERTIES));

        MINI_BLOCK_ENTITY = BLOCK_ENTITIES.register("mini_block",
                () -> BlockEntityType.Builder
                        .of(MiniBlockEntity::new,
                                MINI_BLOCK.get())
                        .build(null));

        LARGE_BLOCK = BLOCKS.register("large_block", () -> new LargeBlock(LargeBlock.PROPERTIES));

        LARGE_BLOCK_ENTITY = BLOCK_ENTITIES.register("large_block",
                () -> BlockEntityType.Builder.of(LargeBlockEntity::new, LARGE_BLOCK.get()).build(null));

        RAT_HOLE_ENTITY = BLOCK_ENTITIES.register("rat_hole",
                () -> BlockEntityType.Builder
                        .of(RatHoleBlockEntity::new,
                                RAT_HOLE.get())
                        .build(null));

        VEIL_MUSHROOM_BE = BLOCK_ENTITIES.register("veil_mushroom",
                () -> BlockEntityType.Builder
                        .of(VeilMushroomBlockEntity::new,
                                VEIL_MUSHROOM.get())
                        .build(null));

        VEIL_WILLOW_SAPLING_BE = BLOCK_ENTITIES.register("veil_willow_sapling",
                () -> BlockEntityType.Builder
                        .of(VeilWillowSaplingBlockEntity::new,
                                VEIL_WILLOW_SAPLING.get())
                        .build(null));

        VEIL_BLOOM_BE = BLOCK_ENTITIES.register("veil_bloom",
                () -> BlockEntityType.Builder
                        .of(ElysianVeilBloomBlockEntity::new,
                                VEIL_BLOOM.get())
                        .build(null));

        ESSENCE_CAULDRON_ENTITY = BLOCK_ENTITIES.register("essence_cauldron",
                () -> BlockEntityType.Builder
                        .of(EssenceCauldronBlockEntity::new,
                                ESSENCE_CAULDRON.get())
                        .build(null));

        ESSENCE_VORTEX_ENTITY = BLOCK_ENTITIES.register("essence_vortex", () -> {
            Block[] validBlocks = EssenceRegistry.VORTEXES.values().stream()
                    .map(RegistrySupplier::get)
                    .toArray(Block[]::new);
            return BlockEntityType.Builder
                    .of(EssenceVortexBlockEntity::new, validBlocks)
                    .build(null);
        });

        TORII_BELL_ENTITY = BLOCK_ENTITIES.register("torii_bell", () -> {
            BlockEntityType.BlockEntitySupplier<BellBlockEntity> factory =
                    (pos, state) -> new ToriiBellBlockEntity(pos, state);
            return BlockEntityType.Builder.of(factory, TORII_BELL.get(), WEATHERED_TORII_BELL.get()).build(null);
        });

        BLOCK_ENTITIES.register();
    }

    private static Map<DyeColor, RegistrySupplier<Block>> summerSnowflakes() {
        Map<DyeColor, RegistrySupplier<Block>> flowers = new EnumMap<>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            flowers.put(dye, BLOCKS.register("summer_snowflake_" + dye.getName(),
                    () -> new FlowerBlock(MobEffects.SLOW_FALLING, 5,
                            BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION).mapColor(dye))));
        }
        return flowers;
    }
}
