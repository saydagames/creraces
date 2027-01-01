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
import mc.sayda.creraces.block.entity.VillageHarasserBlockEntity;
import mc.sayda.creraces.mixin.BlockEntityTypeAccessor;
import mc.sayda.creraces.world.tree.AutumnTreeGrower;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

@SuppressWarnings("null")
public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(CreRaces.MODID, Registries.BLOCK);

    /** Whether a flowering block has something to pick, like apples or berries. */
    public static final BooleanProperty FRUITING = BooleanProperty.create("fruiting");

    // Dryad Woods
    public static final RegistrySupplier<Block> DRYAD_LOG = registerBlock("dryad_log", RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> DRYAD_LOG_CORE = registerBlock("dryad_log_core",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> DRYAD_WOOD = registerBlock("dryad_wood", RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> DRYAD_PETRIFIED_WOOD = registerBlock("dryad_petrified_wood",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> DRYAD_PLANKS = registerBlock("dryad_planks", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f).sound(SoundType.WOOD));

    // Dryad Leaves
    public static final RegistrySupplier<Block> DRYAD_LEAVES = registerBlock("dryad_leaves", untintedLeaves(0xFF748B12),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.2f).randomTicks()
                    .sound(SoundType.GRASS).noOcclusion());
    public static final RegistrySupplier<Block> DRYAD_LEAVES_FLOWERING = registerBlock("dryad_leaves_flowering",
            DryadLeavesFloweringBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.2f).randomTicks()
                    .sound(SoundType.GRASS).noOcclusion());

    public static final RegistrySupplier<Block> STRIPPED_DRYAD_LOG = registerBlock("stripped_dryad_log",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> STRIPPED_DRYAD_WOOD = registerBlock("stripped_dryad_wood",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.0f).sound(SoundType.WOOD));

    // Dryad Signs
    public static final RegistrySupplier<Block> DRYAD_SIGN = registerBlock("dryad_sign",
            properties -> new StandingSignBlock(ModWoodTypes.DRYAD, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollision().strength(1.0f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> DRYAD_WALL_SIGN = registerBlock("dryad_wall_sign",
            properties -> new WallSignBlock(ModWoodTypes.DRYAD, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollision().strength(1.0f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> DRYAD_HANGING_SIGN = registerBlock("dryad_hanging_sign",
            properties -> new CeilingHangingSignBlock(ModWoodTypes.DRYAD, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollision().strength(1.0f)
                    .sound(SoundType.HANGING_SIGN));
    public static final RegistrySupplier<Block> DRYAD_WALL_HANGING_SIGN = registerBlock("dryad_wall_hanging_sign",
            properties -> new WallHangingSignBlock(ModWoodTypes.DRYAD, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollision().strength(1.0f)
                    .sound(SoundType.HANGING_SIGN));

    // Dryad Functional/Decorative
    public static final RegistrySupplier<Block> DRYAD_SAPLING = registerBlock("dryad_sapling",
            properties -> new SaplingBlock(
                    new TreeGrower("creraces_dryad",
                            Optional.empty(),
                            Optional.of(ResourceKey.create(
                                    Registries.CONFIGURED_FEATURE,
                                    Identifier.fromNamespaceAndPath(CreRaces.MODID, "dryad_tree"))),
                            Optional.empty()),
                    properties),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_GREEN));
    public static final RegistrySupplier<Block> DRYAD_ROOT = registerBlock("dryad_root", RootBlock::new,
            RootBlock::getDefaultProperties);
    public static final RegistrySupplier<Block> DRYAD_LANTERN = registerBlock("dryad_lantern", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(3.5f).sound(SoundType.WOOD)
                    .lightLevel(state -> 15));
    public static final RegistrySupplier<Block> DRYAD_EXPANSION_PANEL = registerBlock("dryad_expansion_panel",
            DryadExpansionPanelBlock::new, DryadExpansionPanelBlock::getDefaultProperties);

    // Dryad Furniture/Structural
    public static final RegistrySupplier<Block> DRYAD_STAIRS = registerBlock("dryad_stairs",
            properties -> new StairBlock(DRYAD_PLANKS.get().defaultBlockState(), properties),
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()));
    public static final RegistrySupplier<Block> DRYAD_SLAB = registerBlock("dryad_slab", SlabBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()));
    public static final RegistrySupplier<Block> DRYAD_FENCE = registerBlock("dryad_fence", FenceBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()));
    public static final RegistrySupplier<Block> DRYAD_FENCE_GATE = registerBlock("dryad_fence_gate",
            properties -> new FenceGateBlock(WoodType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()));
    public static final RegistrySupplier<Block> DRYAD_BUTTON = registerBlock("dryad_button",
            properties -> new ButtonBlock(BlockSetType.OAK, 30, properties),
            () -> BlockBehaviour.Properties.of().noCollision().strength(0.5f).pushReaction(PushReaction.DESTROY));
    public static final RegistrySupplier<Block> DRYAD_PRESSURE_PLATE = registerBlock("dryad_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()));
    public static final RegistrySupplier<Block> DRYAD_TRAPDOOR = registerBlock("dryad_trapdoor",
            properties -> new TrapDoorBlock(BlockSetType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()).noOcclusion());
    public static final RegistrySupplier<Block> DRYAD_DOOR = registerBlock("dryad_door",
            properties -> new DoorBlock(BlockSetType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(DRYAD_PLANKS.get()));

    // Fairy Orbs
    public static final RegistrySupplier<Block> SPRING_FAIRY_ORB = registerBlock("spring_fairy_orb", Block::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).lightLevel(state -> 10).noOcclusion());
    public static final RegistrySupplier<Block> SUMMER_FAIRY_ORB = registerBlock("summer_fairy_orb", Block::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).lightLevel(state -> 10).noOcclusion());
    public static final RegistrySupplier<Block> AUTUMN_FAIRY_ORB = registerBlock("autumn_fairy_orb", Block::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).lightLevel(state -> 10).noOcclusion());
    public static final RegistrySupplier<Block> WINTER_FAIRY_ORB = registerBlock("winter_fairy_orb", Block::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).lightLevel(state -> 10).noOcclusion());
    public static final RegistrySupplier<Block> DAY_FAIRY_ORB = registerBlock("day_fairy_orb", Block::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).lightLevel(state -> 10).noOcclusion());
    public static final RegistrySupplier<Block> NIGHT_FAIRY_ORB = registerBlock("night_fairy_orb", Block::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).lightLevel(state -> 10).noOcclusion());

    public static final RegistrySupplier<Block> TORII_BELL = registerBlock("torii_bell",
            properties -> new ToriiBellBlock(properties, false),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BELL).mapColor(MapColor.COLOR_RED));

    public static final RegistrySupplier<Block> WEATHERED_TORII_BELL = registerBlock("weathered_torii_bell",
            properties -> new ToriiBellBlock(properties, true),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BELL).mapColor(MapColor.COLOR_RED));

    public static final RegistrySupplier<Block> RED_STRIPPED_OAK_LOG = registerBlock("red_stripped_oak_log",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG).mapColor(MapColor.COLOR_RED));

    public static final RegistrySupplier<Block> WEATHERED_RED_STRIPPED_OAK_LOG = registerBlock(
            "weathered_red_stripped_oak_log",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG).mapColor(MapColor.COLOR_RED));

    // Nymph Nodes, with their ids from Classic to load in its worlds
    public static final RegistrySupplier<Block> AURAI_SCULPTURE = registerBlock("angelic_sculpture",
            NymphNodeBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.STONE).noOcclusion());
    public static final RegistrySupplier<Block> NAIAD_STATUE = registerBlock("oceanic_statue", NaiadStatueBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.STONE).noOcclusion());
    public static final RegistrySupplier<Block> OREAD_IDOL = registerBlock("volcanic_idol", NymphNodeBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(-1.0f, 3600000.0f)
                    .sound(SoundType.STONE).noOcclusion());

    // Oread
    public static final RegistrySupplier<Block> VOLCANIC_ROCK = registerBlock("volcanic_rock",
            VolcanicRockBlock::new, VolcanicRockBlock::getDefaultProperties);
    public static final RegistrySupplier<Block> VOLCANIC_ROCK_HARDENED = registerBlock("volcanic_rock_hardened",
            VolcanicRockHardenedBlock::new, VolcanicRockHardenedBlock::getDefaultProperties);

    // Spirit
    public static final RegistrySupplier<Block> VEIL_WILLOW_LOG = registerBlock("veil_willow_log",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> VEIL_WILLOW_LEAVES = registerBlock("veil_willow_leaves",
            properties -> new TintedParticleLeavesBlock(0.01f, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.2f).randomTicks()
                    .sound(SoundType.GRASS).noOcclusion().lightLevel(state -> 3));
    public static final RegistrySupplier<Block> VEIL_WILLOW_DRAPE = registerBlock("veil_willow_drape",
            VeilWillowDrapeBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.1f).sound(SoundType.GRASS)
                    .noCollision().noOcclusion().lightLevel(state -> 4));
    public static final RegistrySupplier<Block> VEIL_WILLOW_DRAPE_FLOWERING = registerBlock(
            "veil_willow_drape_flowering",
            VeilWillowDrapeFloweringBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.1f).sound(SoundType.GRASS)
                    .noCollision().noOcclusion().randomTicks().lightLevel(state -> state.getValue(FRUITING) ? 10 : 4));

    public static final RegistrySupplier<Block> VEIL_WILLOW_WOOD = registerBlock("veil_willow_wood",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> STRIPPED_VEIL_WILLOW_LOG = registerBlock("stripped_veil_willow_log",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> STRIPPED_VEIL_WILLOW_WOOD = registerBlock("stripped_veil_willow_wood",
            RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f).sound(SoundType.WOOD));

    // Veil Willow Signs
    public static final RegistrySupplier<Block> VEIL_WILLOW_SIGN = registerBlock("veil_willow_sign",
            properties -> new StandingSignBlock(ModWoodTypes.VEIL_WILLOW, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollision().strength(1.0f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> VEIL_WILLOW_WALL_SIGN = registerBlock("veil_willow_wall_sign",
            properties -> new WallSignBlock(ModWoodTypes.VEIL_WILLOW, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollision().strength(1.0f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> VEIL_WILLOW_HANGING_SIGN = registerBlock("veil_willow_hanging_sign",
            properties -> new CeilingHangingSignBlock(ModWoodTypes.VEIL_WILLOW, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollision().strength(1.0f)
                    .sound(SoundType.HANGING_SIGN));
    public static final RegistrySupplier<Block> VEIL_WILLOW_WALL_HANGING_SIGN = registerBlock(
            "veil_willow_wall_hanging_sign",
            properties -> new WallHangingSignBlock(ModWoodTypes.VEIL_WILLOW, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollision().strength(1.0f)
                    .sound(SoundType.HANGING_SIGN));

    public static final RegistrySupplier<Block> VEIL_WILLOW_PLANKS = registerBlock("veil_willow_planks", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f, 3.0f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> VEIL_WILLOW_STAIRS = registerBlock("veil_willow_stairs",
            properties -> new StairBlock(VEIL_WILLOW_PLANKS.get().defaultBlockState(), properties),
            () -> BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()));
    public static final RegistrySupplier<Block> VEIL_WILLOW_SLAB = registerBlock("veil_willow_slab", SlabBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()));
    public static final RegistrySupplier<Block> VEIL_WILLOW_FENCE = registerBlock("veil_willow_fence",
            FenceBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()));
    public static final RegistrySupplier<Block> VEIL_WILLOW_FENCE_GATE = registerBlock("veil_willow_fence_gate",
            properties -> new FenceGateBlock(WoodType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()));
    public static final RegistrySupplier<Block> VEIL_WILLOW_BUTTON = registerBlock("veil_willow_button",
            properties -> new ButtonBlock(BlockSetType.OAK, 30, properties),
            () -> BlockBehaviour.Properties.of().noCollision().strength(0.5f).sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> VEIL_WILLOW_PRESSURE_PLATE = registerBlock("veil_willow_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.OAK, properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).noCollision().strength(0.5f)
                    .sound(SoundType.WOOD));
    public static final RegistrySupplier<Block> VEIL_WILLOW_TRAPDOOR = registerBlock("veil_willow_trapdoor",
            properties -> new TrapDoorBlock(BlockSetType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()).noOcclusion());
    public static final RegistrySupplier<Block> VEIL_WILLOW_DOOR = registerBlock("veil_willow_door",
            properties -> new DoorBlock(BlockSetType.OAK, properties),
            () -> BlockBehaviour.Properties.ofFullCopy(VEIL_WILLOW_PLANKS.get()).noOcclusion());
    public static final RegistrySupplier<Block> VEIL_WILLOW_SAPLING = registerBlock("veil_willow_sapling",
            properties -> new VeilWillowSaplingBlock(
                    new TreeGrower("creraces_veil_willow",
                            Optional.empty(),
                            Optional.of(ResourceKey.create(
                                    Registries.CONFIGURED_FEATURE,
                                    Identifier.fromNamespaceAndPath(CreRaces.MODID, "veil_willow_tree"))),
                            Optional.empty()),
                    properties),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_CYAN));

    public static final RegistrySupplier<Block> VEIL_MUSHROOM = registerBlock("veil_mushroom", VeilMushroomBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollision().instabreak()
                    .sound(SoundType.GRASS).lightLevel(state -> 0).offsetType(BlockBehaviour.OffsetType.XZ));

    public static final RegistrySupplier<Block> VEIL_GRIT = registerBlock("veil_grit",
            properties -> new ColoredFallingBlock(new ColorRGBA(14406560), properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.SNARE)
                    .strength(0.5f).sound(SoundType.SAND));

    public static final RegistrySupplier<Block> VEIL_BLOOM = registerBlock("veil_bloom", ElysianVeilBloomBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION).randomTicks().noLootTable()
                    .lightLevel(state -> state.getValue(ElysianVeilBloomBlock.BLOOMING) ? 8 : 0));

    /** One for each dye colour, slow falling in suspicious stew. */
    public static final Map<DyeColor, RegistrySupplier<Block>> SUMMER_SNOWFLAKES = summerSnowflakes();

    // Ratkin
    /** From the Rat Tunnels ability. */
    public static final RegistrySupplier<Block> RAT_HOLE = registerBlock("rat_hole",
            RatHoleBlock::new, RatHoleBlock::getDefaultProperties);

    // Fairy Tree Gateways
    public static final RegistrySupplier<Block> CHERRY_TREE_GATEWAY = registerBlock("cherry_tree_gateway",
            TreeGatewayBlock::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).sound(SoundType.CHERRY_WOOD)
                    .lightLevel(state -> 7));
    public static final RegistrySupplier<Block> OAK_TREE_GATEWAY = registerBlock("oak_tree_gateway",
            TreeGatewayBlock::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).sound(SoundType.WOOD)
                    .lightLevel(state -> 7));
    public static final RegistrySupplier<Block> SPRUCE_TREE_GATEWAY = registerBlock("spruce_tree_gateway",
            TreeGatewayBlock::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).sound(SoundType.WOOD)
                    .lightLevel(state -> 7));

    // Autumn trees of the fairy realm. The textures are coloured, so there is no biome tint
    public static final RegistrySupplier<Block> AUTUMN_LEAVES_ORANGE = registerBlock("autumn_leaves_orange",
            untintedLeaves(0xFFB85E00),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_ORANGE));
    public static final RegistrySupplier<Block> AUTUMN_LEAVES_RED = registerBlock("autumn_leaves_red",
            untintedLeaves(0xFF9B391D),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_RED));
    public static final RegistrySupplier<Block> AUTUMN_LEAVES_YELLOW = registerBlock("autumn_leaves_yellow",
            untintedLeaves(0xFFB88C00),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_YELLOW));

    // Each grows a tree in its colour
    public static final RegistrySupplier<Block> AUTUMN_SAPLING_ORANGE = registerBlock("autumn_sapling_orange",
            properties -> new SaplingBlock(AutumnTreeGrower.of("orange"), properties),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_ORANGE));
    public static final RegistrySupplier<Block> AUTUMN_SAPLING_RED = registerBlock("autumn_sapling_red",
            properties -> new SaplingBlock(AutumnTreeGrower.of("red"), properties),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_RED));
    public static final RegistrySupplier<Block> AUTUMN_SAPLING_YELLOW = registerBlock("autumn_sapling_yellow",
            properties -> new SaplingBlock(AutumnTreeGrower.of("yellow"), properties),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_YELLOW));

    public static final RegistrySupplier<Block> FAIRY_SOURCE_BLOCK = registerBlock("fairy_source",
            properties -> new FairySourceBlock(ModFluids.FAIRY_SOURCE.get(), properties),
            () -> BlockBehaviour.Properties.of().noCollision().strength(100.0f).noLootTable().liquid().replaceable());

    // Classic's Holy Water ("blessed_water"), see LegacyBlockRemaps
    public static final RegistrySupplier<Block> ETERVEIL_BLOCK = registerBlock("eterveil",
            properties -> new EterveilBlock(ModFluids.ETERVEIL.get(), properties),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollision().strength(100.0f)
                    .noLootTable().liquid().replaceable().lightLevel(state -> 1));

    public static final RegistrySupplier<Block> SUMMONED_DIRT = registerBlock("summoned_dirt",
            SummonedDirtBlock::new, SummonedDirtBlock::getDefaultProperties);

    /** Placed by spells for a limited time. */
    public static final RegistrySupplier<Block> CONJURED_BLOCK = registerBlock("conjured_block", ConjuredBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.3f)
                    .sound(SoundType.AMETHYST).noOcclusion().noLootTable()
                    .lightLevel(state -> state.getValue(ConjuredBlock.POWERED) ? 9 : 6)
                    .isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false));

    /** Light from a spell, for a limited time. */
    public static final RegistrySupplier<Block> LIGHT_ORB = registerBlock("light_orb", LightOrbBlock::new,
            () -> BlockBehaviour.Properties.of().replaceable().instabreak().noCollision().noOcclusion().noLootTable()
                    .sound(SoundType.AMETHYST).pushReaction(PushReaction.DESTROY).lightLevel(state -> 15)
                    .emissiveRendering((state, level, pos) -> true));

    /** Replaces a block that a spell made intangible, until the spell ends. */
    public static final RegistrySupplier<Block> PHASED_BLOCK = registerBlock("phased_block", PhasedBlock::new,
            () -> BlockBehaviour.Properties.of().noCollision().noOcclusion().noLootTable()
                    .strength(-1.0f, 3600000.0f).pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false));

    public static final RegistrySupplier<Block> SPELLCRAFTING_TABLE = registerBlock("spellcrafting_table",
            SpellcraftingTableBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE));

    public static final RegistrySupplier<Block> SPELL_STONE = registerBlock("spell_stone", SpellStoneBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS));

    // Runic Altar and ritual circle. The altar and enhancers glow if their pillars have fuel
    public static final RegistrySupplier<Block> RUNIC_ALTAR = registerBlock("runic_altar", RunicAltarBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)
                    .lightLevel(state -> state.getValue(RunicAltarBlock.ACTIVE) ? 7 : 0));
    public static final RegistrySupplier<Block> RUNIC_PILLAR = registerBlock("runic_pillar", RunicPillarBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.MOSSY_COBBLESTONE).noOcclusion());
    public static final RegistrySupplier<Block> RUNIC_ENHANCER = registerBlock("runic_enhancer",
            RunicEnhancerBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)
                    .lightLevel(state -> state.getValue(RunicEnhancerBlock.ACTIVE) ? 5 : 0));
    public static final RegistrySupplier<Block> RUNIC_STEPPING_STONE = registerBlock("runic_stepping_stone",
            RunicSteppingStoneBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS));
    public static final RegistrySupplier<Block> RUNIC_CONTROL_PANEL = registerBlock("runic_control_panel",
            RunicControlPanelBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)
                    .lightLevel(state -> state.getValue(RunicControlPanelBlock.RUNNING) ? 9 : 0));

    // Glows while working
    public static final RegistrySupplier<Block> TINKERERS_WORKSHOP = registerBlock("tinkerers_workshop",
            TinkerersWorkshopBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SMITHING_TABLE)
                    .lightLevel(state -> state.getValue(TinkerersWorkshopBlock.LIT) ? 7 : 0));

    // From Classic, the block entity stores the planks
    public static final RegistrySupplier<Block> FAIRY_STAIRS = registerBlock("fairy_stairs", FairyStairsBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS).noOcclusion());

    // From Classic, hurt like a berry bush
    public static final RegistrySupplier<Block> SPIKES = registerBlock("spikes",
            properties -> new SpikesBlock(false, properties),
            () -> BlockBehaviour.Properties.of().strength(0.1f).noCollision().noOcclusion().sound(SoundType.METAL)
                    .pushReaction(PushReaction.DESTROY));
    public static final RegistrySupplier<Block> POISON_SPIKES = registerBlock("poison_spikes",
            properties -> new SpikesBlock(true, properties),
            () -> BlockBehaviour.Properties.of().strength(0.1f).noCollision().noOcclusion().sound(SoundType.METAL)
                    .pushReaction(PushReaction.DESTROY));
    // From Classic
    public static final RegistrySupplier<Block> VILLAGE_HARASSER = registerBlock("village_harasser",
            VillageHarasserBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).strength(1.5f, 6.0f)
                    .requiresCorrectToolForDrops().noOcclusion());

    // Opens a JSON shop. Set up by operators and unbreakable in survival
    public static final RegistrySupplier<Block> ITEM_SHOP = registerBlock("item_shop", ItemShopBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(-1.0f, 3600000.0f).noLootTable());

    // From Classic
    public static final RegistrySupplier<Block> JAR = registerBlock("jar", JarBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(1.0f, 3600000.0f).noOcclusion());

    public static final RegistrySupplier<Block> LEVITATION_STONE = registerBlock("levitation_stone",
            LevitationStoneBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE)
                    .lightLevel(state -> LevitationStoneBlock.lifts(state) ? 7 : 0));

    // Classic's "dryad_totem", see LegacyBlockRemaps
    public static final RegistrySupplier<Block> DRYAD_TOTEM = registerBlock("forest_totem", DryadTotemBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(5.0f, 6.0f)
                    .sound(SoundType.WOOD).noOcclusion());

    public static final RegistrySupplier<Block> RESEARCH_TABLE = registerBlock("research_table",
            ResearchTableBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD)
                    .noOcclusion());

    public static final RegistrySupplier<Block> DONATION_BOX = registerBlock("donation_box", DonationBoxBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.5f).sound(SoundType.WOOD)
                    .noOcclusion());

    public static final RegistrySupplier<Block> ESSENCE_CAULDRON = registerBlock("essence_cauldron",
            EssenceCauldronBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON));

    public static final RegistrySupplier<Block> QUEST_BOARD = registerBlock("quest_board", QuestBoardBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD)
                    .noOcclusion());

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
    public static RegistrySupplier<BlockEntityType<EssenceCauldronBlockEntity>> ESSENCE_CAULDRON_ENTITY;
    public static RegistrySupplier<BlockEntityType<EssenceVortexBlockEntity>> ESSENCE_VORTEX_ENTITY;

    /** Sets the block's registry key in its properties. */
    public static <T extends Block> RegistrySupplier<T> registerBlock(String name,
            Function<BlockBehaviour.Properties, T> factory, Supplier<BlockBehaviour.Properties> properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreRaces.id(name));
        return BLOCKS.register(name, () -> factory.apply(properties.get().setId(key)));
    }

    /**
     * Leaves with a coloured texture and no tint. {@code color} is for the falling leaves, about
     * the texture's average colour. They fall as often as oak's.
     */
    private static Function<BlockBehaviour.Properties, Block> untintedLeaves(int color) {
        return properties -> new UntintedParticleLeavesBlock(0.01f,
                ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, color), properties);
    }

    private static <T extends BlockEntity> BlockEntityType<T> blockEntityType(
            BlockEntityType.BlockEntitySupplier<? extends T> factory, Block... validBlocks) {
        return BlockEntityTypeAccessor.creraces$create(factory, Set.of(validBlocks));
    }

    public static void register() {
        EssenceRegistry.registerBlocks();
        BLOCKS.register();

        RESEARCH_TABLE_ENTITY = BLOCK_ENTITIES.register("research_table",
                () -> blockEntityType(ResearchTableBlockEntity::new, RESEARCH_TABLE.get()));

        DONATION_BOX_ENTITY = BLOCK_ENTITIES.register("donation_box",
                () -> blockEntityType(DonationBoxBlockEntity::new, DONATION_BOX.get()));

        SPELLCRAFTING_TABLE_ENTITY = BLOCK_ENTITIES.register("spellcrafting_table",
                () -> blockEntityType(SpellcraftingTableBlockEntity::new, SPELLCRAFTING_TABLE.get()));

        SPELL_STONE_ENTITY = BLOCK_ENTITIES.register("spell_stone",
                () -> blockEntityType(SpellStoneBlockEntity::new, SPELL_STONE.get()));

        LEVITATION_STONE_ENTITY = BLOCK_ENTITIES.register("levitation_stone",
                () -> blockEntityType(LevitationStoneBlockEntity::new, LEVITATION_STONE.get()));

        RUNIC_ALTAR_ENTITY = BLOCK_ENTITIES.register("runic_altar",
                () -> blockEntityType(RunicAltarBlockEntity::new, RUNIC_ALTAR.get()));

        RUNIC_PILLAR_ENTITY = BLOCK_ENTITIES.register("runic_pillar",
                () -> blockEntityType(RunicPillarBlockEntity::new, RUNIC_PILLAR.get()));

        RUNIC_ENHANCER_ENTITY = BLOCK_ENTITIES.register("runic_enhancer",
                () -> blockEntityType(RunicEnhancerBlockEntity::new, RUNIC_ENHANCER.get()));

        RUNIC_CONTROL_PANEL_ENTITY = BLOCK_ENTITIES.register("runic_control_panel",
                () -> blockEntityType(RunicControlPanelBlockEntity::new, RUNIC_CONTROL_PANEL.get()));

        TINKERERS_WORKSHOP_ENTITY = BLOCK_ENTITIES.register("tinkerers_workshop",
                () -> blockEntityType(TinkerersWorkshopBlockEntity::new, TINKERERS_WORKSHOP.get()));

        FAIRY_STAIRS_ENTITY = BLOCK_ENTITIES.register("fairy_stairs",
                () -> blockEntityType(FairyStairsBlockEntity::new, FAIRY_STAIRS.get()));

        VILLAGE_HARASSER_ENTITY = BLOCK_ENTITIES.register("village_harasser",
                () -> blockEntityType(VillageHarasserBlockEntity::new, VILLAGE_HARASSER.get()));

        ITEM_SHOP_ENTITY = BLOCK_ENTITIES.register("item_shop",
                () -> blockEntityType(ItemShopBlockEntity::new, ITEM_SHOP.get()));

        PHASED_BLOCK_ENTITY = BLOCK_ENTITIES.register("phased_block",
                () -> blockEntityType(PhasedBlockEntity::new, PHASED_BLOCK.get()));

        MINI_BLOCK = registerBlock("mini_block", MiniBlock::new, MiniBlock::getDefaultProperties);

        MINI_BLOCK_ENTITY = BLOCK_ENTITIES.register("mini_block",
                () -> blockEntityType(MiniBlockEntity::new, MINI_BLOCK.get()));

        LARGE_BLOCK = registerBlock("large_block", LargeBlock::new, LargeBlock::getDefaultProperties);

        LARGE_BLOCK_ENTITY = BLOCK_ENTITIES.register("large_block",
                () -> blockEntityType(LargeBlockEntity::new, LARGE_BLOCK.get()));

        RAT_HOLE_ENTITY = BLOCK_ENTITIES.register("rat_hole",
                () -> blockEntityType(RatHoleBlockEntity::new, RAT_HOLE.get()));

        ESSENCE_CAULDRON_ENTITY = BLOCK_ENTITIES.register("essence_cauldron",
                () -> blockEntityType(EssenceCauldronBlockEntity::new, ESSENCE_CAULDRON.get()));

        ESSENCE_VORTEX_ENTITY = BLOCK_ENTITIES.register("essence_vortex", () -> {
            Block[] validBlocks = EssenceRegistry.VORTEXES.values().stream()
                    .map(RegistrySupplier::get)
                    .toArray(Block[]::new);
            return blockEntityType(EssenceVortexBlockEntity::new, validBlocks);
        });

        TORII_BELL_ENTITY = BLOCK_ENTITIES.register("torii_bell", () -> {
            BlockEntityType.BlockEntitySupplier<BellBlockEntity> factory =
                    (pos, state) -> new ToriiBellBlockEntity(pos, state);
            return blockEntityType(factory, TORII_BELL.get(), WEATHERED_TORII_BELL.get());
        });

        BLOCK_ENTITIES.register();
    }

    private static Map<DyeColor, RegistrySupplier<Block>> summerSnowflakes() {
        Map<DyeColor, RegistrySupplier<Block>> flowers = new EnumMap<>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            flowers.put(dye, registerBlock("summer_snowflake_" + dye.getName(),
                    properties -> new FlowerBlock(MobEffects.SLOW_FALLING, 5, properties),
                    () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION).mapColor(dye)));
        }
        return flowers;
    }
}
