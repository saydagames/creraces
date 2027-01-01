package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.item.Ammo;
import mc.sayda.creraces.item.AmmoMagazineItem;
import mc.sayda.creraces.item.BottledMoteItem;
import mc.sayda.creraces.item.ChalkItem;
import mc.sayda.creraces.item.CloningTemplateItem;
import mc.sayda.creraces.item.CommandingStaffItem;
import mc.sayda.creraces.item.CustomBoatItem;
import mc.sayda.creraces.item.DryadAppleItem;
import mc.sayda.creraces.item.EraserItem;
import mc.sayda.creraces.item.EssenceBeltItem;
import mc.sayda.creraces.item.EssenceBucketItem;
import mc.sayda.creraces.item.FairyBottleItem;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.item.InkAndQuillItem;
import mc.sayda.creraces.item.MirrorItem;
import mc.sayda.creraces.item.OmamoriItem;
import mc.sayda.creraces.item.QuestScrollItem;
import mc.sayda.creraces.item.RaceChangeItem;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SlingshotItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.item.SpellbookItem;
import mc.sayda.creraces.item.SpiritCompassItem;
import mc.sayda.creraces.item.TargetListItem;
import mc.sayda.creraces.item.ThermometerItem;
import mc.sayda.creraces.item.TowelItem;
import mc.sayda.creraces.item.TubItem;
import mc.sayda.creraces.item.TurretCrateItem;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.item.currency.DimeItem;
import mc.sayda.creraces.item.currency.PennyItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.block.Block;

import java.util.EnumMap;
import java.util.Map;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(CreRaces.MODID, Registries.ITEM);

    public static final RegistrySupplier<Item> ABILITY_SCROLL = ITEMS.register("ability_scroll",
            () -> new ScrollItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> QUEST_SCROLL = ITEMS.register("quest_scroll",
            () -> new QuestScrollItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> SPELL_PAGE = ITEMS.register("spell_page",
            () -> new SpellPageItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> SPELL_GLYPH = ITEMS.register("spell_glyph",
            () -> new SpellGlyphItem(new Item.Properties()));

    public static final RegistrySupplier<Item> CLONING_TEMPLATE = ITEMS.register("cloning_template",
            CloningTemplateItem::new);

    public static final RegistrySupplier<Item> SPELLBOOK = ITEMS.register("spellbook",
            () -> new SpellbookItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> CHALK = ITEMS.register("chalk_white",
            () -> new ChalkItem(new Item.Properties().durability(128)));
    /** White is the plain chalk. */
    public static final Map<DyeColor, RegistrySupplier<Item>> COLORED_CHALK = coloredChalk();
    public static final RegistrySupplier<Item> ERASER = ITEMS.register("eraser",
            () -> new EraserItem(new Item.Properties().durability(256)));

    public static final RegistrySupplier<Item> MIRROR = ITEMS.register("mirror",
            () -> new MirrorItem(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> RACE_CHANGE = ITEMS.register("race_change",
            () -> new RaceChangeItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistrySupplier<Item> HARPY_FEATHER = ITEMS.register("harpy_feather",
            () -> new Item(new Item.Properties()));

    public static final RegistrySupplier<Item> TOWEL = ITEMS.register("towel",
            () -> new TowelItem(new Item.Properties()));

    public static final RegistrySupplier<Item> OLD_BELL = ITEMS.register("old_bell",
            () -> new Item(new Item.Properties()));

    public static final RegistrySupplier<Item> DIME = ITEMS.register("dime",
            () -> new DimeItem(new Item.Properties()));

    public static final RegistrySupplier<Item> PENNY = ITEMS.register("penny",
            () -> new PennyItem(new Item.Properties()));

    public static final RegistrySupplier<Item> DRYAD_APPLE = ITEMS.register("dryad_apple",
            () -> new DryadAppleItem(
                    DryadAppleItem.Variant.DEFAULT,
                    new Item.Properties()));

    public static final RegistrySupplier<Item> GOLDEN_DRYAD_APPLE = ITEMS.register("golden_dryad_apple",
            () -> new DryadAppleItem(
                    DryadAppleItem.Variant.GOLDEN,
                    new Item.Properties()));

    public static final RegistrySupplier<Item> ENCHANTED_GOLDEN_DRYAD_APPLE = ITEMS.register(
            "enchanted_golden_dryad_apple",
            () -> new DryadAppleItem(
                    DryadAppleItem.Variant.ENCHANTED,
                    new Item.Properties()));

    public static final RegistrySupplier<Item> COMMANDING_STAFF = ITEMS.register("commanding_staff",
            () -> new CommandingStaffItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> OMAMORI = ITEMS.register("omamori",
            () -> new OmamoriItem(new Item.Properties()));

    public static final RegistrySupplier<Item> ESSENCE_BUCKET = ITEMS.register("essence_bucket",
            () -> new EssenceBucketItem(new Item.Properties().stacksTo(1)));

    // Boats
    public static final RegistrySupplier<Item> DRYAD_BOAT_ITEM = ITEMS.register("dryad_boat",
            () -> new CustomBoatItem(() -> ModEntities.DRYAD_BOAT.get(), new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> DRYAD_CHEST_BOAT_ITEM = ITEMS.register("dryad_chest_boat",
            () -> new CustomBoatItem(() -> ModEntities.DRYAD_CHEST_BOAT.get(), new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> VEIL_WILLOW_BOAT_ITEM = ITEMS.register("veil_willow_boat",
            () -> new CustomBoatItem(() -> ModEntities.VEIL_WILLOW_BOAT.get(), new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> VEIL_WILLOW_CHEST_BOAT_ITEM = ITEMS.register("veil_willow_chest_boat",
            () -> new CustomBoatItem(() -> ModEntities.VEIL_WILLOW_CHEST_BOAT.get(), new Item.Properties()
                    .stacksTo(1)));

    // Block Items
    public static final RegistrySupplier<Item> DRYAD_LOG_ITEM = registerBlockItem(ModBlocks.DRYAD_LOG);
    public static final RegistrySupplier<Item> DRYAD_LOG_CORE_ITEM = registerBlockItem(ModBlocks.DRYAD_LOG_CORE);
    public static final RegistrySupplier<Item> DRYAD_WOOD_ITEM = registerBlockItem(ModBlocks.DRYAD_WOOD);
    public static final RegistrySupplier<Item> DRYAD_PETRIFIED_WOOD_ITEM = registerBlockItem(
            ModBlocks.DRYAD_PETRIFIED_WOOD);
    public static final RegistrySupplier<Item> DRYAD_PLANKS_ITEM = registerBlockItem(ModBlocks.DRYAD_PLANKS);
    public static final RegistrySupplier<Item> DRYAD_LEAVES_ITEM = registerBlockItem(ModBlocks.DRYAD_LEAVES);
    public static final RegistrySupplier<Item> DRYAD_LEAVES_FLOWERING_ITEM = registerBlockItem(
            ModBlocks.DRYAD_LEAVES_FLOWERING);
    public static final RegistrySupplier<Item> DRYAD_SAPLING_ITEM = registerBlockItem(ModBlocks.DRYAD_SAPLING);
    public static final RegistrySupplier<Item> DRYAD_ROOT_ITEM = registerBlockItem(ModBlocks.DRYAD_ROOT);
    public static final RegistrySupplier<Item> DRYAD_TOTEM_ITEM = registerBlockItem(ModBlocks.DRYAD_TOTEM);
    public static final RegistrySupplier<Item> SUMMONED_DIRT_ITEM = registerBlockItem(ModBlocks.SUMMONED_DIRT);
    public static final RegistrySupplier<Item> AURAI_SCULPTURE_ITEM = registerBlockItem(ModBlocks.AURAI_SCULPTURE);
    public static final RegistrySupplier<Item> NAIAD_STATUE_ITEM = registerBlockItem(ModBlocks.NAIAD_STATUE);
    public static final RegistrySupplier<Item> OREAD_IDOL_ITEM = registerBlockItem(ModBlocks.OREAD_IDOL);
    public static final RegistrySupplier<Item> DRYAD_LANTERN_ITEM = registerBlockItem(ModBlocks.DRYAD_LANTERN);
    public static final RegistrySupplier<Item> DRYAD_EXPANSION_PANEL_ITEM = registerBlockItem(
            ModBlocks.DRYAD_EXPANSION_PANEL);
    public static final RegistrySupplier<Item> DRYAD_STAIRS_ITEM = registerBlockItem(ModBlocks.DRYAD_STAIRS);
    public static final RegistrySupplier<Item> DRYAD_SLAB_ITEM = registerBlockItem(ModBlocks.DRYAD_SLAB);
    public static final RegistrySupplier<Item> DRYAD_FENCE_ITEM = registerBlockItem(ModBlocks.DRYAD_FENCE);
    public static final RegistrySupplier<Item> DRYAD_FENCE_GATE_ITEM = registerBlockItem(
            ModBlocks.DRYAD_FENCE_GATE);
    public static final RegistrySupplier<Item> DRYAD_BUTTON_ITEM = registerBlockItem(ModBlocks.DRYAD_BUTTON);
    public static final RegistrySupplier<Item> DRYAD_PRESSURE_PLATE_ITEM = registerBlockItem(
            ModBlocks.DRYAD_PRESSURE_PLATE);
    public static final RegistrySupplier<Item> DRYAD_TRAPDOOR_ITEM = registerBlockItem(ModBlocks.DRYAD_TRAPDOOR);
    public static final RegistrySupplier<Item> DRYAD_DOOR_ITEM = registerBlockItem(ModBlocks.DRYAD_DOOR);

    public static final RegistrySupplier<Item> SPRING_FAIRY_ORB_ITEM = registerBlockItem(
            ModBlocks.SPRING_FAIRY_ORB);
    public static final RegistrySupplier<Item> SUMMER_FAIRY_ORB_ITEM = registerBlockItem(
            ModBlocks.SUMMER_FAIRY_ORB);
    public static final RegistrySupplier<Item> AUTUMN_FAIRY_ORB_ITEM = registerBlockItem(
            ModBlocks.AUTUMN_FAIRY_ORB);
    public static final RegistrySupplier<Item> WINTER_FAIRY_ORB_ITEM = registerBlockItem(
            ModBlocks.WINTER_FAIRY_ORB);
    public static final RegistrySupplier<Item> DAY_FAIRY_ORB_ITEM = registerBlockItem(ModBlocks.DAY_FAIRY_ORB);
    public static final RegistrySupplier<Item> NIGHT_FAIRY_ORB_ITEM = registerBlockItem(ModBlocks.NIGHT_FAIRY_ORB);
    public static final RegistrySupplier<Item> TORII_BELL_ITEM = registerBlockItem(ModBlocks.TORII_BELL);
    public static final RegistrySupplier<Item> WEATHERED_TORII_BELL_ITEM = registerBlockItem(
            ModBlocks.WEATHERED_TORII_BELL);
    public static final RegistrySupplier<Item> RED_STRIPPED_OAK_LOG_ITEM = registerBlockItem(
            ModBlocks.RED_STRIPPED_OAK_LOG);
    public static final RegistrySupplier<Item> WEATHERED_RED_STRIPPED_OAK_LOG_ITEM = registerBlockItem(
            ModBlocks.WEATHERED_RED_STRIPPED_OAK_LOG);
    public static final RegistrySupplier<Item> VOLCANIC_ROCK_ITEM = registerBlockItem(
            ModBlocks.VOLCANIC_ROCK);
    public static final RegistrySupplier<Item> VOLCANIC_ROCK_HARDENED_ITEM = registerBlockItem(
            ModBlocks.VOLCANIC_ROCK_HARDENED);
    public static final RegistrySupplier<Item> CHERRY_TREE_GATEWAY_ITEM = registerBlockItem(
            ModBlocks.CHERRY_TREE_GATEWAY);
    public static final RegistrySupplier<Item> OAK_TREE_GATEWAY_ITEM = registerBlockItem(
            ModBlocks.OAK_TREE_GATEWAY);
    public static final RegistrySupplier<Item> SPRUCE_TREE_GATEWAY_ITEM = registerBlockItem(
            ModBlocks.SPRUCE_TREE_GATEWAY);
    public static final RegistrySupplier<Item> VEIL_MUSHROOM_ITEM = registerBlockItem(ModBlocks.VEIL_MUSHROOM);
    public static final RegistrySupplier<Item> VEIL_GRIT_ITEM = registerBlockItem(ModBlocks.VEIL_GRIT);
    public static final RegistrySupplier<Item> VEIL_BLOOM_ITEM = registerBlockItem(
            ModBlocks.VEIL_BLOOM);
    public static final Map<DyeColor, RegistrySupplier<Item>> SUMMER_SNOWFLAKE_ITEMS = summerSnowflakeItems();
    public static final RegistrySupplier<Item> VEIL_WILLOW_LOG_ITEM = registerBlockItem(ModBlocks.VEIL_WILLOW_LOG);
    public static final RegistrySupplier<Item> VEIL_WILLOW_LEAVES_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_LEAVES);
    public static final RegistrySupplier<Item> AUTUMN_LEAVES_ORANGE_ITEM = registerBlockItem(
            ModBlocks.AUTUMN_LEAVES_ORANGE);
    public static final RegistrySupplier<Item> AUTUMN_LEAVES_RED_ITEM = registerBlockItem(ModBlocks.AUTUMN_LEAVES_RED);
    public static final RegistrySupplier<Item> AUTUMN_LEAVES_YELLOW_ITEM = registerBlockItem(
            ModBlocks.AUTUMN_LEAVES_YELLOW);
    public static final RegistrySupplier<Item> AUTUMN_SAPLING_ORANGE_ITEM = registerBlockItem(
            ModBlocks.AUTUMN_SAPLING_ORANGE);
    public static final RegistrySupplier<Item> AUTUMN_SAPLING_RED_ITEM = registerBlockItem(
            ModBlocks.AUTUMN_SAPLING_RED);
    public static final RegistrySupplier<Item> AUTUMN_SAPLING_YELLOW_ITEM = registerBlockItem(
            ModBlocks.AUTUMN_SAPLING_YELLOW);
    public static final RegistrySupplier<Item> VEIL_WILLOW_DRAPE_ITEM = registerBlockItem(ModBlocks.VEIL_WILLOW_DRAPE);
    public static final RegistrySupplier<Item> VEIL_WILLOW_DRAPE_FLOWERING_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING);
    /** From flowering veil-willow drapes. As much food as glow berries, used to brew Enlargement. */
    public static final RegistrySupplier<Item> VEIL_WILLOW_BERRIES = ITEMS.register("veil_willow_berries",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2)
                    .saturationModifier(0.1f).build())));
    public static final RegistrySupplier<Item> VEIL_WILLOW_WOOD_ITEM = registerBlockItem(ModBlocks.VEIL_WILLOW_WOOD);
    public static final RegistrySupplier<Item> VEIL_WILLOW_PLANKS_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_PLANKS);
    public static final RegistrySupplier<Item> VEIL_WILLOW_STAIRS_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_STAIRS);
    public static final RegistrySupplier<Item> VEIL_WILLOW_SLAB_ITEM = registerBlockItem(ModBlocks.VEIL_WILLOW_SLAB);
    public static final RegistrySupplier<Item> VEIL_WILLOW_FENCE_ITEM = registerBlockItem(ModBlocks.VEIL_WILLOW_FENCE);
    public static final RegistrySupplier<Item> VEIL_WILLOW_FENCE_GATE_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_FENCE_GATE);
    public static final RegistrySupplier<Item> VEIL_WILLOW_BUTTON_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_BUTTON);
    public static final RegistrySupplier<Item> VEIL_WILLOW_PRESSURE_PLATE_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_PRESSURE_PLATE);
    public static final RegistrySupplier<Item> VEIL_WILLOW_TRAPDOOR_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_TRAPDOOR);
    public static final RegistrySupplier<Item> VEIL_WILLOW_DOOR_ITEM = registerBlockItem(ModBlocks.VEIL_WILLOW_DOOR);
    public static final RegistrySupplier<Item> VEIL_WILLOW_SAPLING_ITEM =
            registerBlockItem(ModBlocks.VEIL_WILLOW_SAPLING);

    // Stripped Logs
    public static final RegistrySupplier<Item> STRIPPED_DRYAD_LOG_ITEM =
            registerBlockItem(ModBlocks.STRIPPED_DRYAD_LOG);
    public static final RegistrySupplier<Item> STRIPPED_DRYAD_WOOD_ITEM =
            registerBlockItem(ModBlocks.STRIPPED_DRYAD_WOOD);
    public static final RegistrySupplier<Item> STRIPPED_VEIL_WILLOW_LOG_ITEM =
            registerBlockItem(ModBlocks.STRIPPED_VEIL_WILLOW_LOG);
    public static final RegistrySupplier<Item> STRIPPED_VEIL_WILLOW_WOOD_ITEM =
            registerBlockItem(ModBlocks.STRIPPED_VEIL_WILLOW_WOOD);

    // Signs
    public static final RegistrySupplier<Item> DRYAD_SIGN_ITEM = ITEMS.register("dryad_sign",
            () -> new SignItem(new Item.Properties().stacksTo(16),
                    ModBlocks.DRYAD_SIGN.get(), ModBlocks.DRYAD_WALL_SIGN.get()));
    public static final RegistrySupplier<Item> VEIL_WILLOW_SIGN_ITEM = ITEMS.register("veil_willow_sign",
            () -> new SignItem(new Item.Properties().stacksTo(16),
                    ModBlocks.VEIL_WILLOW_SIGN.get(), ModBlocks.VEIL_WILLOW_WALL_SIGN.get()));

    // Hanging Signs
    public static final RegistrySupplier<Item> DRYAD_HANGING_SIGN_ITEM = ITEMS.register("dryad_hanging_sign",
            () -> new HangingSignItem(
                    ModBlocks.DRYAD_HANGING_SIGN.get(), ModBlocks.DRYAD_WALL_HANGING_SIGN.get(),
                    new Item.Properties().stacksTo(16)));
    public static final RegistrySupplier<Item> VEIL_WILLOW_HANGING_SIGN_ITEM =
            ITEMS.register("veil_willow_hanging_sign",
            () -> new HangingSignItem(
                    ModBlocks.VEIL_WILLOW_HANGING_SIGN.get(), ModBlocks.VEIL_WILLOW_WALL_HANGING_SIGN.get(),
                    new Item.Properties().stacksTo(16)));

    // Mermaid Armor - Blue
    public static final RegistrySupplier<Item> BLUE_MERMAID_HELMET = registerMermaidArmor("blue_mermaid_helmet",
            ModArmorMaterials.BLUE, ArmorItem.Type.HELMET, ModArmorMaterials.BLUE_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> BLUE_MERMAID_CHESTPLATE = registerMermaidArmor("blue_mermaid_chestplate",
            ModArmorMaterials.BLUE, ArmorItem.Type.CHESTPLATE, ModArmorMaterials.BLUE_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> BLUE_MERMAID_LEGGINGS = registerMermaidArmor("blue_mermaid_leggings",
            ModArmorMaterials.BLUE, ArmorItem.Type.LEGGINGS, ModArmorMaterials.BLUE_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> BLUE_MERMAID_BOOTS = registerMermaidArmor("blue_mermaid_boots",
            ModArmorMaterials.BLUE, ArmorItem.Type.BOOTS, ModArmorMaterials.BLUE_DURABILITY_MULTIPLIER);

    // Mermaid Armor - Green
    public static final RegistrySupplier<Item> GREEN_MERMAID_HELMET = registerMermaidArmor("green_mermaid_helmet",
            ModArmorMaterials.GREEN, ArmorItem.Type.HELMET, ModArmorMaterials.GREEN_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> GREEN_MERMAID_CHESTPLATE =
            registerMermaidArmor("green_mermaid_chestplate",
            ModArmorMaterials.GREEN, ArmorItem.Type.CHESTPLATE, ModArmorMaterials.GREEN_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> GREEN_MERMAID_LEGGINGS = registerMermaidArmor("green_mermaid_leggings",
            ModArmorMaterials.GREEN, ArmorItem.Type.LEGGINGS, ModArmorMaterials.GREEN_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> GREEN_MERMAID_BOOTS = registerMermaidArmor("green_mermaid_boots",
            ModArmorMaterials.GREEN, ArmorItem.Type.BOOTS, ModArmorMaterials.GREEN_DURABILITY_MULTIPLIER);

    // Mermaid Armor - Yellow
    public static final RegistrySupplier<Item> YELLOW_MERMAID_HELMET = registerMermaidArmor("yellow_mermaid_helmet",
            ModArmorMaterials.YELLOW, ArmorItem.Type.HELMET, ModArmorMaterials.YELLOW_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> YELLOW_MERMAID_CHESTPLATE =
            registerMermaidArmor("yellow_mermaid_chestplate",
            ModArmorMaterials.YELLOW, ArmorItem.Type.CHESTPLATE, ModArmorMaterials.YELLOW_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> YELLOW_MERMAID_LEGGINGS = registerMermaidArmor("yellow_mermaid_leggings",
            ModArmorMaterials.YELLOW, ArmorItem.Type.LEGGINGS, ModArmorMaterials.YELLOW_DURABILITY_MULTIPLIER);
    public static final RegistrySupplier<Item> YELLOW_MERMAID_BOOTS = registerMermaidArmor("yellow_mermaid_boots",
            ModArmorMaterials.YELLOW, ArmorItem.Type.BOOTS, ModArmorMaterials.YELLOW_DURABILITY_MULTIPLIER);

    // See TubItem
    public static final RegistrySupplier<Item> WATER_TUB = ITEMS.register("water_tub",
            () -> new TubItem(ModArmorMaterials.WATER_TUB, new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> EMPTY_TUB = ITEMS.register("empty_tub",
            () -> new TubItem(ModArmorMaterials.EMPTY_TUB, new Item.Properties().stacksTo(1)));

    // Music Discs
    public static final RegistrySupplier<Item> LOFI_WARCRIMES_DISC = ITEMS.register("lofi_warcrimes_disc",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                    .jukeboxPlayable(jukeboxSong("lofi_warcrimes"))));
    public static final RegistrySupplier<Item> VERMINWAVE_DISC = ITEMS.register("verminwave_disc",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                    .jukeboxPlayable(jukeboxSong("verminwave"))));
    public static final RegistrySupplier<Item> UNDERGROUND_CLUB_DISC = ITEMS.register("underground_club_disc",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                    .jukeboxPlayable(jukeboxSong("underground_club"))));
    public static final RegistrySupplier<Item> PLEASANT_BOPS_DISC = ITEMS.register("pleasant_bops_disc",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                    .jukeboxPlayable(jukeboxSong("pleasant_bops"))));

    // Gives ten seconds of Levitation and no food. For Fairies see the item interaction in fairy.json
    public static final RegistrySupplier<Item> FAIRY_DUST = ITEMS.register("fairy_dust",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(0).saturationModifier(0f)
                    .alwaysEdible().fast()
                    .effect(new MobEffectInstance(MobEffects.LEVITATION, 200, 0), 1.0f).build())));

    // Gives Fairies an hour of Sugar Rush and Fairy Dust (see fairy.json)
    public static final RegistrySupplier<Item> FAIRY_CONDUIT = ITEMS.register("fairy_conduit",
            () -> new Item(new Item.Properties()));

    public static final RegistrySupplier<Item> BOTTLED_MOTE = ITEMS.register("bottled_mote",
            () -> new BottledMoteItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    public static final RegistrySupplier<Item> FAIRY_BUCKET = ITEMS.register("fairy_bucket",
            () -> new BucketItem(
                    ModFluids.FAIRY_SOURCE.get(),
                    new Item.Properties()
                            .craftRemainder(Items.BUCKET)
                            .stacksTo(1)));

    // Classic's "blessed_water_bucket", see LegacyBlockRemaps
    public static final RegistrySupplier<Item> ETERVEIL_BUCKET = ITEMS.register("eterveil_bucket",
            () -> new BucketItem(
                    ModFluids.ETERVEIL.get(),
                    new Item.Properties()
                            .craftRemainder(Items.BUCKET)
                            .stacksTo(1)));

    public static final RegistrySupplier<Item> FAIRY_BOTTLE = ITEMS.register("fairy_bottle",
            () -> new FairyBottleItem(
                    new Item.Properties().stacksTo(16)));

    // Research Table
    public static final RegistrySupplier<Item> INK_AND_QUILL = ITEMS.register("ink_and_quill",
            () -> new InkAndQuillItem(new Item.Properties().durability(10)));
    public static final RegistrySupplier<Item> RESEARCH_TABLE_ITEM = registerBlockItem(ModBlocks.RESEARCH_TABLE);
    public static final RegistrySupplier<Item> DONATION_BOX_ITEM = registerBlockItem(ModBlocks.DONATION_BOX);

    // Runes do nothing on their own, races use them with creraces:item_interaction. Like in Classic
    // only clear runes stack, which are used for crafting
    public static final RegistrySupplier<Item> RUNE_CLEAR = ITEMS.register("rune_clear",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistrySupplier<Item> RUNE_FIRE = ITEMS.register("rune_fire",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> RUNE_WATER = ITEMS.register("rune_water",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> RUNE_EARTH = ITEMS.register("rune_earth",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> RUNE_AIR = ITEMS.register("rune_air",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> RUNIC_ALTAR_ITEM = registerBlockItem(ModBlocks.RUNIC_ALTAR);
    public static final RegistrySupplier<Item> RUNIC_PILLAR_ITEM = registerBlockItem(ModBlocks.RUNIC_PILLAR);
    public static final RegistrySupplier<Item> RUNIC_ENHANCER_ITEM = registerBlockItem(ModBlocks.RUNIC_ENHANCER);
    public static final RegistrySupplier<Item> RUNIC_STEPPING_STONE_ITEM =
            registerBlockItem(ModBlocks.RUNIC_STEPPING_STONE);
    public static final RegistrySupplier<Item> RUNIC_CONTROL_PANEL_ITEM =
            registerBlockItem(ModBlocks.RUNIC_CONTROL_PANEL);
    public static final RegistrySupplier<Item> TINKERERS_WORKSHOP_ITEM =
            registerBlockItem(ModBlocks.TINKERERS_WORKSHOP);

    public static final RegistrySupplier<Item> SPIRIT_COMPASS = ITEMS.register("spirit_compass",
            () -> new SpiritCompassItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> ESSENCE_BELT = ITEMS.register("essence_belt",
            () -> new EssenceBeltItem(new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> ESSENCE_CAULDRON_ITEM = registerBlockItem(ModBlocks.ESSENCE_CAULDRON);
    public static final RegistrySupplier<Item> QUEST_BOARD_ITEM = registerBlockItem(ModBlocks.QUEST_BOARD);
    public static final RegistrySupplier<Item> SPELLCRAFTING_TABLE_ITEM =
            registerBlockItem(ModBlocks.SPELLCRAFTING_TABLE);
    public static final RegistrySupplier<Item> SPELL_STONE_ITEM = registerBlockItem(ModBlocks.SPELL_STONE);
    public static final RegistrySupplier<Item> FAIRY_STAIRS = ITEMS.register("fairy_stairs",
            () -> new FairyStairsItem(ModBlocks.FAIRY_STAIRS.get(), new Item.Properties()));
    public static final RegistrySupplier<Item> JAR_ITEM = registerBlockItem(ModBlocks.JAR);
    public static final RegistrySupplier<Item> SPIKES_ITEM = registerBlockItem(ModBlocks.SPIKES);
    public static final RegistrySupplier<Item> POISON_SPIKES_ITEM = registerBlockItem(ModBlocks.POISON_SPIKES);
    public static final RegistrySupplier<Item> VILLAGE_HARASSER_ITEM = registerBlockItem(ModBlocks.VILLAGE_HARASSER);
    public static final RegistrySupplier<Item> ITEM_SHOP_ITEM = registerBlockItem(ModBlocks.ITEM_SHOP);
    public static final RegistrySupplier<Item> THERMOMETER = ITEMS.register("thermometer",
            () -> new ThermometerItem(new Item.Properties().stacksTo(1)));

    // Goblin turret, tools and ammunition
    public static final RegistrySupplier<Item> TURRET_CRATE = ITEMS.register("turret_crate",
            () -> new TurretCrateItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistrySupplier<Item> GOBLIN_HAMMER = ITEMS.register("goblin_hammer",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> MACHINE_UPGRADE = ITEMS.register("machine_upgrade",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistrySupplier<Item> BULLETS = ITEMS.register("bullets",
            () -> new Item(new Item.Properties()));
    public static final RegistrySupplier<Item> AMMO_MAGAZINE = ITEMS.register("ammo_magazine",
            () -> new AmmoMagazineItem(new Item.Properties().durability(Ammo.MAGAZINE_ROUNDS)));
    public static final RegistrySupplier<Item> TARGET_LIST = ITEMS.register("target_list",
            () -> new TargetListItem(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> SLINGSHOT = ITEMS.register("slingshot",
            () -> new SlingshotItem(new Item.Properties().durability(256)));
    // Protects from rain and sunlight while held. Can be dyed like leather armor
    public static final RegistrySupplier<Item> UMBRELLA = ITEMS.register("umbrella",
            () -> new UmbrellaItem(new Item.Properties().stacksTo(1)));
    public static final RegistrySupplier<Item> LEVITATION_STONE_ITEM = registerBlockItem(ModBlocks.LEVITATION_STONE);

    private static RegistrySupplier<Item> registerBlockItem(
            RegistrySupplier<? extends Block> blockSupplier) {
        return ITEMS.register(blockSupplier.getId().getPath(),
                () -> new BlockItem(blockSupplier.get(),
                        new Item.Properties()));
    }

    // ArmorMaterial has no durability in 1.21
    private static RegistrySupplier<Item> registerMermaidArmor(String name, RegistrySupplier<ArmorMaterial> material,
            ArmorItem.Type type, int durabilityMultiplier) {
        return ITEMS.register(name, () -> new ArmorItem(material, type,
                new Item.Properties().durability(ModArmorMaterials.durabilityFor(type, durabilityMultiplier))));
    }

    private static ResourceKey<JukeboxSong> jukeboxSong(String name) {
        return ResourceKey.create(Registries.JUKEBOX_SONG, ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, name));
    }

    public static void register() {
        EssenceRegistry.registerItems();
        ITEMS.register();
    }

    private static Map<DyeColor, RegistrySupplier<Item>> coloredChalk() {
        Map<DyeColor, RegistrySupplier<Item>> chalk = new EnumMap<>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            if (dye != DyeColor.WHITE) {
                chalk.put(dye, ITEMS.register("chalk_" + dye.getName(),
                        () -> new ChalkItem(new Item.Properties().durability(128), dye)));
            }
        }
        return chalk;
    }

    private static Map<DyeColor, RegistrySupplier<Item>> summerSnowflakeItems() {
        Map<DyeColor, RegistrySupplier<Item>> items = new EnumMap<>(DyeColor.class);
        ModBlocks.SUMMER_SNOWFLAKES.forEach((dye, flower) -> items.put(dye, registerBlockItem(flower)));
        return items;
    }
}
