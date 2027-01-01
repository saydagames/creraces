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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(CreRaces.MODID, Registries.ITEM);

    public static final RegistrySupplier<Item> ABILITY_SCROLL = registerItem("ability_scroll", ScrollItem::new,
            new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> QUEST_SCROLL = registerItem("quest_scroll", QuestScrollItem::new,
            new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> SPELL_PAGE = registerItem("spell_page", SpellPageItem::new,
            new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> SPELL_GLYPH = registerItem("spell_glyph", SpellGlyphItem::new);

    public static final RegistrySupplier<Item> CLONING_TEMPLATE = registerItem("cloning_template",
            CloningTemplateItem::new);

    public static final RegistrySupplier<Item> SPELLBOOK = registerItem("spellbook", SpellbookItem::new,
            new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> CHALK = registerItem("chalk_white", ChalkItem::new,
            new Item.Properties().durability(128));
    /** White is the plain chalk. */
    public static final Map<DyeColor, RegistrySupplier<Item>> COLORED_CHALK = coloredChalk();
    public static final RegistrySupplier<Item> ERASER = registerItem("eraser", EraserItem::new,
            new Item.Properties().durability(256));

    public static final RegistrySupplier<Item> MIRROR = registerItem("mirror", MirrorItem::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> RACE_CHANGE = registerItem("race_change", RaceChangeItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    public static final RegistrySupplier<Item> HARPY_FEATHER = registerItem("harpy_feather", Item::new);

    public static final RegistrySupplier<Item> TOWEL = registerItem("towel", TowelItem::new);

    public static final RegistrySupplier<Item> OLD_BELL = registerItem("old_bell", Item::new);

    public static final RegistrySupplier<Item> DIME = registerItem("dime", DimeItem::new);

    public static final RegistrySupplier<Item> PENNY = registerItem("penny", PennyItem::new);

    public static final RegistrySupplier<Item> DRYAD_APPLE = registerItem("dryad_apple",
            properties -> new DryadAppleItem(DryadAppleItem.Variant.DEFAULT, properties));

    public static final RegistrySupplier<Item> GOLDEN_DRYAD_APPLE = registerItem("golden_dryad_apple",
            properties -> new DryadAppleItem(DryadAppleItem.Variant.GOLDEN, properties));

    public static final RegistrySupplier<Item> ENCHANTED_GOLDEN_DRYAD_APPLE = registerItem(
            "enchanted_golden_dryad_apple",
            properties -> new DryadAppleItem(DryadAppleItem.Variant.ENCHANTED, properties));

    public static final RegistrySupplier<Item> COMMANDING_STAFF = registerItem("commanding_staff",
            CommandingStaffItem::new, new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> OMAMORI = registerItem("omamori", OmamoriItem::new);

    public static final RegistrySupplier<Item> ESSENCE_BUCKET = registerItem("essence_bucket", EssenceBucketItem::new,
            new Item.Properties().stacksTo(1));

    // Boats
    public static final RegistrySupplier<Item> DRYAD_BOAT_ITEM = registerItem("dryad_boat",
            properties -> new CustomBoatItem(() -> ModEntities.DRYAD_BOAT.get(), properties),
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> DRYAD_CHEST_BOAT_ITEM = registerItem("dryad_chest_boat",
            properties -> new CustomBoatItem(() -> ModEntities.DRYAD_CHEST_BOAT.get(), properties),
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> VEIL_WILLOW_BOAT_ITEM = registerItem("veil_willow_boat",
            properties -> new CustomBoatItem(() -> ModEntities.VEIL_WILLOW_BOAT.get(), properties),
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> VEIL_WILLOW_CHEST_BOAT_ITEM = registerItem("veil_willow_chest_boat",
            properties -> new CustomBoatItem(() -> ModEntities.VEIL_WILLOW_CHEST_BOAT.get(), properties),
            new Item.Properties().stacksTo(1));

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
    public static final RegistrySupplier<Item> VEIL_WILLOW_BERRIES = registerItem("veil_willow_berries", Item::new,
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).build()));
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
    public static final RegistrySupplier<Item> DRYAD_SIGN_ITEM = registerItem("dryad_sign",
            properties -> new SignItem(ModBlocks.DRYAD_SIGN.get(), ModBlocks.DRYAD_WALL_SIGN.get(), properties),
            new Item.Properties().stacksTo(16));
    public static final RegistrySupplier<Item> VEIL_WILLOW_SIGN_ITEM = registerItem("veil_willow_sign",
            properties -> new SignItem(ModBlocks.VEIL_WILLOW_SIGN.get(), ModBlocks.VEIL_WILLOW_WALL_SIGN.get(),
                    properties),
            new Item.Properties().stacksTo(16));

    // Hanging Signs
    public static final RegistrySupplier<Item> DRYAD_HANGING_SIGN_ITEM = registerItem("dryad_hanging_sign",
            properties -> new HangingSignItem(
                    ModBlocks.DRYAD_HANGING_SIGN.get(), ModBlocks.DRYAD_WALL_HANGING_SIGN.get(), properties),
            new Item.Properties().stacksTo(16));
    public static final RegistrySupplier<Item> VEIL_WILLOW_HANGING_SIGN_ITEM = registerItem("veil_willow_hanging_sign",
            properties -> new HangingSignItem(
                    ModBlocks.VEIL_WILLOW_HANGING_SIGN.get(), ModBlocks.VEIL_WILLOW_WALL_HANGING_SIGN.get(),
                    properties),
            new Item.Properties().stacksTo(16));

    // Mermaid Armor - Blue
    public static final RegistrySupplier<Item> BLUE_MERMAID_HELMET = registerMermaidArmor("blue_mermaid_helmet",
            ModArmorMaterials.BLUE, ArmorType.HELMET);
    public static final RegistrySupplier<Item> BLUE_MERMAID_CHESTPLATE = registerMermaidArmor("blue_mermaid_chestplate",
            ModArmorMaterials.BLUE, ArmorType.CHESTPLATE);
    public static final RegistrySupplier<Item> BLUE_MERMAID_LEGGINGS = registerMermaidArmor("blue_mermaid_leggings",
            ModArmorMaterials.BLUE, ArmorType.LEGGINGS);
    public static final RegistrySupplier<Item> BLUE_MERMAID_BOOTS = registerMermaidArmor("blue_mermaid_boots",
            ModArmorMaterials.BLUE, ArmorType.BOOTS);

    // Mermaid Armor - Green
    public static final RegistrySupplier<Item> GREEN_MERMAID_HELMET = registerMermaidArmor("green_mermaid_helmet",
            ModArmorMaterials.GREEN, ArmorType.HELMET);
    public static final RegistrySupplier<Item> GREEN_MERMAID_CHESTPLATE =
            registerMermaidArmor("green_mermaid_chestplate",
            ModArmorMaterials.GREEN, ArmorType.CHESTPLATE);
    public static final RegistrySupplier<Item> GREEN_MERMAID_LEGGINGS = registerMermaidArmor("green_mermaid_leggings",
            ModArmorMaterials.GREEN, ArmorType.LEGGINGS);
    public static final RegistrySupplier<Item> GREEN_MERMAID_BOOTS = registerMermaidArmor("green_mermaid_boots",
            ModArmorMaterials.GREEN, ArmorType.BOOTS);

    // Mermaid Armor - Yellow
    public static final RegistrySupplier<Item> YELLOW_MERMAID_HELMET = registerMermaidArmor("yellow_mermaid_helmet",
            ModArmorMaterials.YELLOW, ArmorType.HELMET);
    public static final RegistrySupplier<Item> YELLOW_MERMAID_CHESTPLATE =
            registerMermaidArmor("yellow_mermaid_chestplate",
            ModArmorMaterials.YELLOW, ArmorType.CHESTPLATE);
    public static final RegistrySupplier<Item> YELLOW_MERMAID_LEGGINGS = registerMermaidArmor("yellow_mermaid_leggings",
            ModArmorMaterials.YELLOW, ArmorType.LEGGINGS);
    public static final RegistrySupplier<Item> YELLOW_MERMAID_BOOTS = registerMermaidArmor("yellow_mermaid_boots",
            ModArmorMaterials.YELLOW, ArmorType.BOOTS);

    // See TubItem
    public static final RegistrySupplier<Item> WATER_TUB = registerItem("water_tub", TubItem::new,
            TubItem.worn("water_tub"));
    public static final RegistrySupplier<Item> EMPTY_TUB = registerItem("empty_tub", TubItem::new,
            TubItem.worn("empty_tub"));

    // Music Discs
    public static final RegistrySupplier<Item> LOFI_WARCRIMES_DISC = registerItem("lofi_warcrimes_disc", Item::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(jukeboxSong("lofi_warcrimes")));
    public static final RegistrySupplier<Item> VERMINWAVE_DISC = registerItem("verminwave_disc", Item::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(jukeboxSong("verminwave")));
    public static final RegistrySupplier<Item> UNDERGROUND_CLUB_DISC = registerItem("underground_club_disc", Item::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(jukeboxSong("underground_club")));
    public static final RegistrySupplier<Item> PLEASANT_BOPS_DISC = registerItem("pleasant_bops_disc", Item::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(jukeboxSong("pleasant_bops")));

    // Gives ten seconds of Levitation and no food. For Fairies see the item interaction in fairy.json
    public static final RegistrySupplier<Item> FAIRY_DUST = registerItem("fairy_dust", Item::new,
            new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(0).saturationModifier(0f).alwaysEdible().build(),
                    Consumables.defaultFood().consumeSeconds(0.8f)
                            .onConsume(new ApplyStatusEffectsConsumeEffect(
                                    new MobEffectInstance(MobEffects.LEVITATION, 200, 0)))
                            .build()));

    // Gives Fairies an hour of Sugar Rush and Fairy Dust (see fairy.json)
    public static final RegistrySupplier<Item> FAIRY_CONDUIT = registerItem("fairy_conduit", Item::new);

    public static final RegistrySupplier<Item> BOTTLED_MOTE = registerItem("bottled_mote", BottledMoteItem::new,
            new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE));

    public static final RegistrySupplier<Item> FAIRY_BUCKET = registerItem("fairy_bucket",
            properties -> new BucketItem(ModFluids.FAIRY_SOURCE.get(), properties),
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));

    // Classic's "blessed_water_bucket", see LegacyBlockRemaps
    public static final RegistrySupplier<Item> ETERVEIL_BUCKET = registerItem("eterveil_bucket",
            properties -> new BucketItem(ModFluids.ETERVEIL.get(), properties),
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));

    public static final RegistrySupplier<Item> FAIRY_BOTTLE = registerItem("fairy_bottle", FairyBottleItem::new,
            new Item.Properties().stacksTo(16));

    // Research Table
    public static final RegistrySupplier<Item> INK_AND_QUILL = registerItem("ink_and_quill", InkAndQuillItem::new,
            new Item.Properties().durability(10));
    public static final RegistrySupplier<Item> RESEARCH_TABLE_ITEM = registerBlockItem(ModBlocks.RESEARCH_TABLE);
    public static final RegistrySupplier<Item> DONATION_BOX_ITEM = registerBlockItem(ModBlocks.DONATION_BOX);

    // Runes do nothing on their own, races use them with creraces:item_interaction. Like in Classic
    // only clear runes stack, which are used for crafting
    public static final RegistrySupplier<Item> RUNE_CLEAR = registerItem("rune_clear", Item::new,
            new Item.Properties().stacksTo(16));
    public static final RegistrySupplier<Item> RUNE_FIRE = registerItem("rune_fire", Item::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> RUNE_WATER = registerItem("rune_water", Item::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> RUNE_EARTH = registerItem("rune_earth", Item::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> RUNE_AIR = registerItem("rune_air", Item::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> RUNIC_ALTAR_ITEM = registerBlockItem(ModBlocks.RUNIC_ALTAR);
    public static final RegistrySupplier<Item> RUNIC_PILLAR_ITEM = registerBlockItem(ModBlocks.RUNIC_PILLAR);
    public static final RegistrySupplier<Item> RUNIC_ENHANCER_ITEM = registerBlockItem(ModBlocks.RUNIC_ENHANCER);
    public static final RegistrySupplier<Item> RUNIC_STEPPING_STONE_ITEM =
            registerBlockItem(ModBlocks.RUNIC_STEPPING_STONE);
    public static final RegistrySupplier<Item> RUNIC_CONTROL_PANEL_ITEM =
            registerBlockItem(ModBlocks.RUNIC_CONTROL_PANEL);
    public static final RegistrySupplier<Item> TINKERERS_WORKSHOP_ITEM =
            registerBlockItem(ModBlocks.TINKERERS_WORKSHOP);

    public static final RegistrySupplier<Item> SPIRIT_COMPASS = registerItem("spirit_compass", SpiritCompassItem::new,
            new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> ESSENCE_BELT = registerItem("essence_belt", EssenceBeltItem::new,
            new Item.Properties().stacksTo(1));

    public static final RegistrySupplier<Item> ESSENCE_CAULDRON_ITEM = registerBlockItem(ModBlocks.ESSENCE_CAULDRON);
    public static final RegistrySupplier<Item> QUEST_BOARD_ITEM = registerBlockItem(ModBlocks.QUEST_BOARD);
    public static final RegistrySupplier<Item> SPELLCRAFTING_TABLE_ITEM =
            registerBlockItem(ModBlocks.SPELLCRAFTING_TABLE);
    public static final RegistrySupplier<Item> SPELL_STONE_ITEM = registerBlockItem(ModBlocks.SPELL_STONE);
    public static final RegistrySupplier<Item> FAIRY_STAIRS = registerItem("fairy_stairs",
            properties -> new FairyStairsItem(ModBlocks.FAIRY_STAIRS.get(), properties),
            new Item.Properties().useBlockDescriptionPrefix());
    public static final RegistrySupplier<Item> JAR_ITEM = registerBlockItem(ModBlocks.JAR);
    public static final RegistrySupplier<Item> SPIKES_ITEM = registerBlockItem(ModBlocks.SPIKES);
    public static final RegistrySupplier<Item> POISON_SPIKES_ITEM = registerBlockItem(ModBlocks.POISON_SPIKES);
    public static final RegistrySupplier<Item> VILLAGE_HARASSER_ITEM = registerBlockItem(ModBlocks.VILLAGE_HARASSER);
    public static final RegistrySupplier<Item> ITEM_SHOP_ITEM = registerBlockItem(ModBlocks.ITEM_SHOP);
    public static final RegistrySupplier<Item> THERMOMETER = registerItem("thermometer", ThermometerItem::new,
            new Item.Properties().stacksTo(1));

    // Goblin turret, tools and ammunition
    public static final RegistrySupplier<Item> TURRET_CRATE = registerItem("turret_crate", TurretCrateItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final RegistrySupplier<Item> GOBLIN_HAMMER = registerItem("goblin_hammer", Item::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> MACHINE_UPGRADE = registerItem("machine_upgrade", Item::new,
            new Item.Properties().stacksTo(16));
    public static final RegistrySupplier<Item> BULLETS = registerItem("bullets", Item::new);
    // Not enchantable or repairable, the damage is its ammunition
    public static final RegistrySupplier<Item> AMMO_MAGAZINE = registerItem("ammo_magazine", AmmoMagazineItem::new,
            new Item.Properties().durability(Ammo.MAGAZINE_ROUNDS));
    public static final RegistrySupplier<Item> TARGET_LIST = registerItem("target_list", TargetListItem::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> SLINGSHOT = registerItem("slingshot", SlingshotItem::new,
            new Item.Properties().durability(256));
    // Protects from rain and sunlight while held. Can be dyed like leather armor
    public static final RegistrySupplier<Item> UMBRELLA = registerItem("umbrella", UmbrellaItem::new,
            new Item.Properties().stacksTo(1));
    public static final RegistrySupplier<Item> LEVITATION_STONE_ITEM = registerBlockItem(ModBlocks.LEVITATION_STONE);

    /** Sets the item's registry key in its properties. */
    public static RegistrySupplier<Item> registerItem(String name, Function<Item.Properties, Item> factory,
            Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(CreRaces.MODID, name));
        return ITEMS.register(name, () -> factory.apply(properties.setId(key)));
    }

    public static RegistrySupplier<Item> registerItem(String name, Function<Item.Properties, Item> factory) {
        return registerItem(name, factory, new Item.Properties());
    }

    /** A block item with the block's name. */
    private static RegistrySupplier<Item> registerBlockItem(RegistrySupplier<? extends Block> blockSupplier) {
        return registerItem(blockSupplier.getId().getPath(),
                properties -> new BlockItem(blockSupplier.get(), properties),
                new Item.Properties().useBlockDescriptionPrefix());
    }

    /** Set while registering, since armor properties look up the repair items. */
    private static RegistrySupplier<Item> registerMermaidArmor(String name, ArmorMaterial material, ArmorType type) {
        return registerItem(name, properties -> new Item(properties.humanoidArmor(material, type)));
    }

    private static ResourceKey<JukeboxSong> jukeboxSong(String name) {
        return ResourceKey.create(Registries.JUKEBOX_SONG, Identifier.fromNamespaceAndPath(CreRaces.MODID, name));
    }

    public static void register() {
        EssenceRegistry.registerItems();
        ITEMS.register();
    }

    private static Map<DyeColor, RegistrySupplier<Item>> coloredChalk() {
        Map<DyeColor, RegistrySupplier<Item>> chalk = new EnumMap<>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            if (dye != DyeColor.WHITE) {
                chalk.put(dye, registerItem("chalk_" + dye.getName(),
                        properties -> new ChalkItem(properties, dye), new Item.Properties().durability(128)));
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
