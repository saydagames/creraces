package mc.sayda.creraces.compat.origins;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The contents of Origins' own tags, which don't exist without Origins. */
final class OriginsTags {
    private static final List<String> MEAT = List.of("minecraft:beef", "minecraft:cooked_beef",
            "minecraft:porkchop", "minecraft:cooked_porkchop", "minecraft:chicken", "minecraft:cooked_chicken",
            "minecraft:mutton", "minecraft:cooked_mutton", "minecraft:rabbit", "minecraft:cooked_rabbit",
            "minecraft:rotten_flesh", "minecraft:cod", "minecraft:cooked_cod", "minecraft:salmon",
            "minecraft:cooked_salmon", "minecraft:tropical_fish", "minecraft:pufferfish", "minecraft:rabbit_stew",
            "minecraft:spider_eye");

    private static final Map<String, List<String>> ITEMS = Map.of(
            "#origins:shields", List.of("minecraft:shield"),
            "#origins:ranged_weapons", List.of("minecraft:bow", "minecraft:crossbow", "minecraft:trident"),
            "#origins:meat", MEAT,
            "#origins:pumpkin_like/equipment", List.of("minecraft:carved_pumpkin"),
            "#origins:pumpkin_like/food", List.of("minecraft:pumpkin_pie"));

    private static final Map<String, List<String>> BLOCKS = Map.of(
            "#origins:unphasable", List.of("minecraft:barrier", "minecraft:bedrock", "minecraft:crying_obsidian",
                    "minecraft:obsidian"),
            "#origins:cobwebs", List.of("minecraft:cobweb"),
            "#origins:natural_stone", List.of("#minecraft:base_stone_overworld", "#minecraft:base_stone_nether",
                    "minecraft:sandstone", "minecraft:smooth_sandstone", "minecraft:red_sandstone",
                    "minecraft:smooth_red_sandstone"));

    /** The biomes and tags in each apoli:category tag. */
    private static final Map<String, List<String>> BIOME_CATEGORIES = Map.ofEntries(
            Map.entry("beach", List.of("#minecraft:is_beach")),
            Map.entry("desert", List.of("minecraft:desert")),
            Map.entry("extreme_hills", List.of("#minecraft:is_hill")),
            Map.entry("forest", List.of("#minecraft:is_forest")),
            Map.entry("icy", List.of("minecraft:ice_spikes", "minecraft:snowy_plains")),
            Map.entry("jungle", List.of("#minecraft:is_jungle")),
            Map.entry("mesa", List.of("#minecraft:is_badlands")),
            Map.entry("mountain", List.of("#minecraft:is_mountain")),
            Map.entry("mushroom", List.of("minecraft:mushroom_fields")),
            Map.entry("none", List.of("minecraft:the_void")),
            Map.entry("ocean", List.of("#minecraft:is_ocean")),
            Map.entry("plains", List.of("minecraft:plains", "minecraft:sunflower_plains")),
            Map.entry("river", List.of("#minecraft:is_river")),
            Map.entry("savanna", List.of("#minecraft:is_savanna")),
            Map.entry("swamp", List.of("minecraft:swamp")),
            Map.entry("taiga", List.of("#minecraft:is_taiga")),
            Map.entry("the_end", List.of("#minecraft:is_end")),
            Map.entry("underground", List.of("minecraft:dripstone_caves", "minecraft:lush_caves")));

    private static final Map<String, List<String>> DAMAGE_TYPES = Map.of(
            "#origins:kinetic", List.of("#minecraft:is_fall", "minecraft:fly_into_wall"));

    /** Origins' meat tag as food keywords. It includes fish. */
    static final List<String> MEAT_FOODS = List.of("meat", "seafood", "minecraft:spider_eye", "minecraft:rabbit_stew");

    private OriginsTags() {
    }

    /** Resolves an Origins tag, anything else is returned as is. */
    static List<String> items(String idOrTag) {
        return ITEMS.getOrDefault(idOrTag, List.of(idOrTag));
    }

    static List<String> blocks(String idOrTag) {
        return BLOCKS.getOrDefault(idOrTag, List.of(idOrTag));
    }

    static List<String> damageTypes(String idOrTag) {
        return DAMAGE_TYPES.getOrDefault(idOrTag, List.of(idOrTag));
    }

    /** Empty for unknown categories. */
    static List<String> biomeCategory(String category) {
        return BIOME_CATEGORIES.getOrDefault(category.toLowerCase(Locale.ROOT), List.of());
    }

    static boolean isMeat(String idOrTag) {
        return idOrTag.equals("#origins:meat") || idOrTag.equals("#minecraft:meat");
    }
}
