package mc.sayda.creraces.config;

import java.util.List;
import java.util.function.Supplier;

/**
 * The mod's config, the same for all loaders. Starts with the default values,
 * {@link CreRacesConfigSpec#apply} replaces them once the files are loaded.
 */
public class CreRacesConfig {
    // Mini building
    public static Supplier<Boolean> MINI_BUILD_ENABLED = () -> true;
    /**
     * Otherwise everyone can use mini blocks, not only mini players (see RaceUtils.isMini) and
     * those with the mini_build ability.
     */
    public static Supplier<Boolean> MINI_BUILD_REQUIRES_LEARNED = () -> true;
    public static Supplier<List<String>> MINI_BUILD_DIMENSION_BLACKLIST = () -> List.of("creraces:fairy_realm");
    public static Supplier<List<String>> MINI_PLACE_BLACKLIST = List::of;
    public static Supplier<Double> MINI_CRAFTING_DISTANCE_SQR = () -> 64.0;
    public static Supplier<Integer> MINI_PLACEMENT_SPAM_THRESHOLD_MS = () -> 50;
    public static Supplier<Boolean> MINI_BLOCK_WATER_RESISTANT = () -> true;
    /** Otherwise they go to the player's inventory. */
    public static Supplier<Boolean> MINI_BREAK_DROPS_ITEMS = () -> true;
    /**
     * Use the block's hardness and blast resistance. Mini TNT gets a quarter of the power. If off,
     * explosions take whole mini blocks.
     */
    public static Supplier<Boolean> MINI_RESPECT_HARDNESS = () -> true;
    /**
     * Mining takes time, wears the tool and needs the right one for drops. If off, mini blocks
     * break on the first hit.
     */
    public static Supplier<Boolean> MINI_TIMED_MINING = () -> true;
    /** Compared to the normal block. */
    public static Supplier<Double> MINI_MINING_TIME_MULTIPLIER = () -> 1.0;
    /** Durability per mini block. 0.25 is a 25% chance to lose a point. */
    public static Supplier<Double> MINI_TOOL_WEAR = () -> 1.0;
    /** Mini blocks drop themselves. If off, they drop their normal loot. */
    public static Supplier<Boolean> MINI_SILK_TOUCH = () -> false;
    public static Supplier<Integer> MINI_BLOCK_LIGHT_PER_TORCH = () -> 5;
    public static Supplier<Integer> MINI_BLOCK_MAX_LIGHT = () -> 15;
    /**
     * In percent. At 100 light loses a level per slot, at 400 a mini torch reaches as far as a
     * normal one (see SlotLight). Synced to clients.
     */
    public static Supplier<Integer> MINI_LIGHT_STRENGTH = () -> 100;
    /** Off: slots take the real light around their mini block and none is worked out. Not synced. */
    public static Supplier<Boolean> MINI_LIGHT = () -> true;
    /** Client: shade faces like normal blocks. */
    public static Supplier<Boolean> MINI_FACE_SHADING = () -> true;
    /** Client: smooth lighting on mini blocks, if vanilla's is on too. */
    public static Supplier<Boolean> MINI_CORNER_SHADING = () -> true;

    // Large building
    /** See LargeBuild. */
    public static Supplier<Boolean> LARGE_BUILD_ENABLED = () -> true;
    /**
     * Otherwise everyone can use large blocks, not only large players (see RaceUtils.isLarge) and
     * those with the large_build ability.
     */
    public static Supplier<Boolean> LARGE_BUILD_REQUIRES_LEARNED = () -> true;
    public static Supplier<List<String>> LARGE_PLACE_BLACKLIST = List::of;
    public static Supplier<List<String>> LARGE_BUILD_DIMENSION_BLACKLIST = () -> List.of("creraces:fairy_realm");
    /** Use the block's hardness and blast resistance. If off, every explosion breaks large blocks. */
    public static Supplier<Boolean> LARGE_RESPECT_HARDNESS = () -> true;
    /** Mining takes time and needs the right tool for drops. If off, large blocks break on the first hit. */
    public static Supplier<Boolean> LARGE_TIMED_MINING = () -> true;
    /** Compared to the normal block. */
    public static Supplier<Double> LARGE_MINING_TIME_MULTIPLIER = () -> 1.0;
    /** Durability per large block, see MINI_TOOL_WEAR. */
    public static Supplier<Double> LARGE_TOOL_WEAR = () -> 1.0;
    /** Large blocks drop themselves. If off, they drop their normal loot. */
    public static Supplier<Boolean> LARGE_SILK_TOUCH = () -> false;
    /**
     * In percent. At 100 light loses a level every two blocks, so a large torch reaches twice as
     * far as a normal one, at 50 just as far (see LargeLight). Synced to clients.
     */
    public static Supplier<Integer> LARGE_LIGHT_STRENGTH = () -> 100;
    /** Client: shade faces like normal blocks. */
    public static Supplier<Boolean> LARGE_FACE_SHADING = () -> true;
    /** Client: smooth lighting on large blocks, if vanilla's is on too. */
    public static Supplier<Boolean> LARGE_CORNER_SHADING = () -> true;

    // Fairy realm
    public static Supplier<Integer> FAIRY_REALM_BORDER_SIZE = () -> 1000;
    public static Supplier<Boolean> VEILWOOD_FOREST_ENABLED = () -> true;
    /** Lets buckets pick up Fairy Source. */
    public static Supplier<Boolean> FAIRY_SOURCE_PICKUP_ENABLED = () -> false;
    /** Lets two Fairy Sources form a new one, like water. */
    public static Supplier<Boolean> FAIRY_SOURCE_CONVERSION_ENABLED = () -> false;

    // Essence
    public static Supplier<Boolean> ESSENCE_VORTEX_WORLDGEN_ENABLED = () -> true;
    /** Lets shards change a vortex to their essence. */
    public static Supplier<Boolean> ESSENCE_VORTEX_CONVERSION_ENABLED = () -> true;

    // Quests
    /** Otherwise items are taken as they're counted. */
    public static Supplier<Boolean> KEEP_QUEST_ITEMS = () -> false;

    // Tinkerer's Workshop
    public static Supplier<Boolean> SALVAGING_ENABLED = () -> true;
    /** Item ids and #tags. */
    public static Supplier<List<String>> SALVAGE_BLACKLIST = List::of;
    /** See Salvaging.partsFor. */
    public static Supplier<Integer> SALVAGE_RETURN_PERCENT = () -> 50;

    // Spellcrafting
    /** If off, players keep their starting pools. */
    public static Supplier<Boolean> SPELL_LEVELING_ENABLED = () -> true;
    public static Supplier<Integer> SPELL_MAX_LEVEL = () -> 100;
    /** Levels per extra area and function in a spell. */
    public static Supplier<Integer> SPELL_PRESTIGE_INTERVAL = () -> 10;
    /** Upper limit for the areas and for the functions in a spell. */
    public static Supplier<Integer> SPELL_MAX_COMPONENTS = () -> 4;
    /** XP for the first level. */
    public static Supplier<Double> SPELL_XP_BASE = () -> 100.0;
    /** XP multiplier per level. */
    public static Supplier<Double> SPELL_XP_GROWTH = () -> 1.15;
    public static Supplier<Double> SPELL_XP_PER_MANA = () -> 1.0;
    public static Supplier<Integer> SPELL_MAX_KNOWN = () -> 12;
    /** How far spoken incantations can be read, in blocks. -1 for everyone. */
    public static Supplier<Integer> SPELL_INCANTATION_RANGE = () -> 32;
    /** The composer has room for 6. */
    public static Supplier<Integer> SPELL_MAX_PARTICLES = () -> 3;
    /** The composer has room for 6. */
    public static Supplier<Integer> SPELL_MAX_SOUNDS = () -> 2;
    /** Chalk lines disappear when the block below any part is gone. */
    public static Supplier<Boolean> UNSTABLE_CHALK = () -> true;
    /** Starting points per pool */
    public static Supplier<Integer> SPELL_POOL_START_AREA = () -> 5;
    public static Supplier<Integer> SPELL_POOL_START_STRENGTH = () -> 5;
    public static Supplier<Integer> SPELL_POOL_START_DURATION = () -> 5;
    public static Supplier<Integer> SPELL_POOL_START_TIME = () -> 5;
    public static Supplier<Integer> SPELL_POOL_START_MANA = () -> 5;
    public static Supplier<Integer> SPELL_POOL_START_ORIGIN = () -> 5;
    /** Highest points per pool */
    public static Supplier<Integer> SPELL_POOL_MAX_AREA = () -> 50;
    public static Supplier<Integer> SPELL_POOL_MAX_STRENGTH = () -> 50;
    public static Supplier<Integer> SPELL_POOL_MAX_DURATION = () -> 50;
    public static Supplier<Integer> SPELL_POOL_MAX_TIME = () -> 50;
    public static Supplier<Integer> SPELL_POOL_MAX_MANA = () -> 50;
    public static Supplier<Integer> SPELL_POOL_MAX_ORIGIN = () -> 50;

    // Faith
    /** Extra prayer value per day of race age. Races use it as config:faith_age_multiplier. */
    public static Supplier<Double> FAITH_AGE_MULTIPLIER = () -> 0.1;
    /** Faith lost each sunrise while online. Races use it as config:faith_daily_decay. */
    public static Supplier<Double> FAITH_DAILY_DECAY = () -> 2.0;
    /** Fraction of faith lost on death. Races use it as config:faith_death_loss. */
    public static Supplier<Double> FAITH_DEATH_LOSS = () -> 0.1;
    /** How far away believers come to a donation box, in blocks. */
    public static Supplier<Integer> FAITH_SHRINE_RADIUS = () -> 32;
    /** Distance between a player's donation boxes, in blocks. */
    public static Supplier<Integer> FAITH_SHRINE_SPACING = () -> 64;
    /** Per day, -1 for no limit. */
    public static Supplier<Integer> FAITH_BELIEVERS_PER_SHRINE = () -> -1;
    /** Otherwise a prayer leaves a penny. */
    public static Supplier<Double> FAITH_PRAYER_DIME_CHANCE = () -> 0.1;
    /** For villagers without reputation towards the giver. */
    public static Supplier<Double> FAITH_CONVERSION_CHANCE = () -> 0.3;
    /** Added per point of reputation. */
    public static Supplier<Double> FAITH_CONVERSION_REPUTATION_FACTOR = () -> 0.01;
    /** Chance for a praying believer to convert a neighbour. */
    public static Supplier<Double> FAITH_SPREAD_CHANCE = () -> 0.05;
    /** Conditions needed to convert neighbours, 0 to 1. */
    public static Supplier<Double> FAITH_SPREAD_MIN_CONDITIONS = () -> 0.75;
    /** For babies with one believing parent. With two they always get one of their faiths. */
    public static Supplier<Double> FAITH_INHERIT_CHANCE = () -> 0.5;
    /** How much each point of opinion (villager gossip) changes a prayer. */
    public static Supplier<Double> FAITH_OPINION_FACTOR = () -> 0.005;
    /** Limits FAITH_OPINION_FACTOR. 0.5 means between half and one and a half. */
    public static Supplier<Double> FAITH_OPINION_RANGE = () -> 0.5;
    /** Believers with this opinion or lower give up their faith. */
    public static Supplier<Integer> FAITH_RENOUNCE_OPINION = () -> -100;
    /** With more believers than this within 2 blocks, conditions are halved. */
    public static Supplier<Integer> FAITH_CROWDING_LIMIT = () -> 2;
    /** Conditions for believers without home or job memories, like modded villagers. */
    public static Supplier<Double> FAITH_DEFAULT_CONDITIONS = () -> 0.5;
    /** In prayers per coin value (a penny is 1, a dime 10). */
    public static Supplier<Double> FAITH_DONATION_DEVOTION = () -> 0.5;
    /** Coins per player, box and day. */
    public static Supplier<Integer> FAITH_DONATION_DAILY_LIMIT = () -> 3;
    /** In prayers, once a day for free. */
    public static Supplier<Double> FAITH_VISITOR_PRAYER_DEVOTION = () -> 0.25;
    public static Supplier<List<String>> FAITH_BLESSING_EFFECTS = () -> List.of("minecraft:speed", "minecraft:haste",
            "minecraft:strength", "minecraft:fire_resistance", "minecraft:resistance", "minecraft:regeneration",
            "minecraft:night_vision", "minecraft:invisibility", "minecraft:water_breathing");
    /** Give or take a quarter. */
    public static Supplier<Integer> FAITH_BLESSING_PENNY_SECONDS = () -> 240;
    /** Give or take a quarter. */
    public static Supplier<Integer> FAITH_BLESSING_DIME_SECONDS = () -> 600;
    /** 1 is level II. Pennies always give level I. */
    public static Supplier<Integer> FAITH_BLESSING_DIME_AMPLIFIER = () -> 1;
    /** Players offline for longer aren't counted in the faith rank. */
    public static Supplier<Integer> FAITH_RANK_INACTIVE_DAYS = () -> 14;
    /** Share of the daily decay a shrine maiden saves. Races use it as config:faith_maiden_decay_reduction. */
    public static Supplier<Double> FAITH_MAIDEN_DECAY_REDUCTION = () -> 0.5;
    /** Extra devotion per maiden level, for prayers on days she worked. */
    public static Supplier<Double> FAITH_MAIDEN_PRAYER_BONUS = () -> 0.05;
    /** Blocks per maiden level added to the radius a box calls believers from. */
    public static Supplier<Integer> FAITH_MAIDEN_RADIUS_BONUS = () -> 4;
    /** Conversion attempts per maiden level and day. */
    public static Supplier<Integer> FAITH_MAIDEN_CONVERSIONS = () -> 1;
    /** Days a player maiden works for each level. */
    public static Supplier<Integer> FAITH_PLAYER_MAIDEN_DAYS_PER_LEVEL = () -> 5;

    // Pocket dimension
    public static Supplier<String> ACTION_DEFAULT_POCKET_DIM = () -> "creraces:pocket";
    public static Supplier<Double> POCKET_DIM_SPACING = () -> 1000.0;
    public static Supplier<Double> POCKET_DIM_Y = () -> 128.0;
    public static Supplier<Double> POCKET_BOUNDARY = () -> 450.0;
    public static Supplier<Integer> POCKET_INVITE_MAX = () -> -1;

    // Entities
    public static Supplier<Double> ENTITY_FEATHER_DAMAGE = () -> 2.0;
    public static Supplier<Double> ENTITY_FEATHER_GRAVITY = () -> 0.05;
    public static Supplier<Double> ENTITY_POISON_EMITTER_HEALTH = () -> 16.0;
    public static Supplier<Double> ENTITY_POISON_EMITTER_ARMOR = () -> 16.0;
    public static Supplier<Double> ENTITY_POISON_EMITTER_FOLLOW_RANGE = () -> 16.0;
    public static Supplier<Double> ENTITY_POISON_EMITTER_KNOCKBACK_RES = () -> 1.0;
    public static Supplier<Double> ENTITY_POISON_EMITTER_MOBILE_MAX_HEALTH = () -> 16.0;
    public static Supplier<Double> ENTITY_POISON_EMITTER_MOBILE_MOVEMENT_SPEED = () -> 0.35;
    public static Supplier<Double> ENTITY_POISON_EMITTER_RADIUS = () -> 5.5;
    public static Supplier<Integer> ENTITY_POISON_EMITTER_LIFETIME_TICKS = () -> 2400; // 2 minutes
    public static Supplier<Double> ENTITY_TORNADO_HEALTH = () -> 20.0;
    public static Supplier<Double> ENTITY_TORNADO_ARMOR = () -> 5.0;
    public static Supplier<Double> ENTITY_TORNADO_ATTACK_DAMAGE = () -> 3.0;
    public static Supplier<Double> ENTITY_TORNADO_FLYING_SPEED = () -> 0.1;
    public static Supplier<Double> ENTITY_TORNADO_MOVEMENT_SPEED = () -> 0.3;
    public static Supplier<Integer> ENTITY_TORNADO_LIFETIME_TICKS = () -> 2400;
    public static Supplier<Float> ENTITY_TORNADO_RADIUS = () -> 2.5f;
    public static Supplier<Integer> ENTITY_TORNADO_DIZZINESS_DURATION = () -> 60;
    public static Supplier<Double> ENTITY_TORNADO_PULL_FORCE = () -> 0.05;
    public static Supplier<Double> ENTITY_TORNADO_FOLLOW_RANGE = () -> 16.0;
    public static Supplier<Double> ENTITY_TROLL_PILLAR_MAX_HEALTH = () -> 40.0;
    public static Supplier<Double> ENTITY_TROLL_PILLAR_ARMOR = () -> 10.0;
    public static Supplier<Double> ENTITY_TROLL_PILLAR_FOLLOW_RANGE = () -> 16.0;
    public static Supplier<Double> ENTITY_TROLL_PILLAR_KNOCKBACK_RES = () -> 1.0;
    public static Supplier<Double> ENTITY_TROLL_PILLAR_CURSE_RADIUS = () -> 5.0;
    public static Supplier<Integer> ENTITY_TROLL_PILLAR_PULSE_INTERVAL = () -> 20;
    public static Supplier<Integer> ENTITY_TROLL_PILLAR_CURSE_DURATION = () -> 100;
    public static Supplier<Integer> ENTITY_TROLL_PILLAR_LIFETIME_TICKS = () -> 600;
    /** Per player. */
    public static Supplier<Integer> ENTITY_TURRET_LIMIT = () -> 3;
    /** Otherwise only the owner can. */
    public static Supplier<Boolean> ENTITY_TURRET_REFILL_BY_ANYONE = () -> true;
    public static Supplier<Double> REMAINS_HEALTH = () -> 10.0;
    public static Supplier<Integer> REMAINS_DECAY_TIME = () -> 1200;
    /** Races can set a lower limit with max_parts. */
    public static Supplier<Integer> MAX_BODIES = () -> 15;

    // Potion effects
    public static Supplier<Double> RAT_VENOM_SCALING = () -> 0.05;
    public static Supplier<Double> BOILING_SCALING = () -> 5.0 / 300.0;
    public static Supplier<Double> BLEEDING_SCALING = () -> 3.0 / 300.0;
    /** Fraction of the maximum mana. */
    public static Supplier<Double> MANA_POTION_SHARE = () -> 0.25;
    /** Fraction of the maximum energy. */
    public static Supplier<Double> ENERGY_POTION_SHARE = () -> 0.5;

    // Gameplay and safety limits
    public static Supplier<Double> ABILITY_HASTE_CAP = () -> 40.0;
    public static Supplier<Integer> MAX_RAT_TUNNELS = () -> 1;
    public static Supplier<Integer> BREAK_BLOCKS_MAX_RADIUS = () -> -1;
    public static Supplier<Double> REMOVE_BLOCK_HARDNESS_LIMIT = () -> -1.0;
    public static Supplier<Integer> AOE_MAX_RADIUS = () -> -1;
    public static Supplier<Integer> BEAM_MAX_LENGTH = () -> -1;
    public static Supplier<Integer> GIVE_ITEM_MAX_COUNT = () -> -1;
    public static Supplier<Integer> MASS_SUMMON_MAX_COUNT = () -> -1;
    public static Supplier<Integer> DELAY_ACTION_MAX_TICKS = () -> -1;
    public static Supplier<Integer> ENTITY_DATA_KEY_MAX_LENGTH = () -> 64;
    public static Supplier<Boolean> FORCED_SELECTION = () -> true;
    public static Supplier<Integer> CUSTOMIZATION_VALUE_MAX_LENGTH = () -> 128;
    public static Supplier<Integer> NETWORK_TEAM_NAME_MAX_LEN = () -> 16;
    public static Supplier<Integer> TEAM_MAX_SIZE = () -> 16;
    public static Supplier<Integer> DOUBLE_JUMP_COOLDOWN_TICKS = () -> 10;
    public static Supplier<Double> RACIAL_AD_MULTIPLIER = () -> 0.002;
    public static Supplier<Integer> RESOURCE_DECAY_GRACE_PERIOD = () -> 400;
    public static Supplier<Integer> PASSIVE_EXECUTION_INTERVAL = () -> 20;
    public static Supplier<Integer> SUNLIGHT_BURN_SECONDS = () -> 5;
    public static Supplier<Integer> PASSIVE_DEFAULT_MAX_FOOD = () -> 20;
    public static Supplier<Double> PASSIVE_DEFAULT_MAX_SATURATION = () -> 20.0;
    public static Supplier<Double> RACE_SOCIAL_DEFENSE_RANGE = () -> 16.0;
    public static Supplier<String> DOC_CACHE_DIR = () -> "creraces/cache";
    public static Supplier<String> DOC_CACHE_FILENAME = () -> "wiki_docs.json";
    public static Supplier<Integer> DOC_FETCH_TIMEOUT_SECONDS = () -> 10;
    public static Supplier<Boolean> DISABLE_REMOTE_DOCS = () -> false;
    public static Supplier<String> WIKI_PAGE_PATH = () -> "wiki";
    public static Supplier<String> WIKI_ABILITY_NAMESPACE = () -> "Ability";
    public static Supplier<String> WIKI_BASE_URL = () -> "https://creraces.wiki.gg";
    public static Supplier<String> WIKI_API_BASE = () -> "https://creraces.wiki.gg";
    public static Supplier<Boolean> COIN_DROP_ENABLED = () -> true;
    /** Turning it off also ends current possessions. */
    public static Supplier<Boolean> POSSESSION_ENABLED = () -> true;
    /** Otherwise spirits can only possess mobs. */
    public static Supplier<Boolean> POSSESS_PLAYERS = () -> true;
    /** Whether the Runic Control Panel can change a player's race. */
    public static Supplier<Boolean> RITUAL_ENABLED = () -> true;
    public static Supplier<Boolean> SAG_WINGS = () -> true;
    public static Supplier<Boolean> GSTATE_ENABLED = () -> true;
    /** Read at startup and on data reload. */
    public static Supplier<Boolean> ORIGINS_BRIDGE_ENABLED = () -> true;
    /**
     * Offer Origins' own origins (Avian, Merling...) with any addon. If off, only the ones an addon
     * names. Read on data reload.
     */
    public static Supplier<Boolean> ORIGINS_BUILTINS_ALWAYS_SHOWN = () -> false;
    /** If off, only datapack races load. They can still have built-in races as parents. Read on data reload. */
    public static Supplier<Boolean> BUILTIN_RACES_ENABLED = () -> true;
    /** Races that don't load, from any source. They can still be parents. Read on data reload. */
    public static Supplier<List<String>> DISABLED_RACES = List::of;
    /** Body parts, added when picking a race. */
    public static Supplier<Boolean> RACE_ADDONS_ENABLED = () -> true;
    /** Also applies to their sub-races. */
    public static Supplier<List<String>> MIRROR_LOCKED_COLOR_RACES = () -> List.of("creraces:fairy");
    public static Supplier<Integer> VISUAL_SYNC_DISTANCE = () -> 64;
    public static Supplier<Boolean> RACE_OVERLAYS_ENABLED = () -> true;

    // HUD layout
    public static Supplier<Integer> HUD_ANCHOR_X = () -> -12;
    public static Supplier<Integer> HUD_ANCHOR_Y = () -> -9;
    public static Supplier<Integer> HUD_PORTRAIT_X = () -> 14;
    public static Supplier<Integer> HUD_PORTRAIT_Y = () -> 13;
    public static Supplier<Integer> HUD_ABILITIES_X = () -> 54;
    public static Supplier<Integer> HUD_ABILITIES_Y = () -> 17;
    public static Supplier<Integer> HUD_BARS_X = () -> 16;
    public static Supplier<Integer> HUD_BARS_Y = () -> 62;
    public static Supplier<String> BAR_LABEL_MODE = () -> "name_value";
    public static Supplier<Boolean> BAR_SHOW_SECONDS = () -> true;
    public static Supplier<Boolean> HUD_BARS_GROW_UP = () -> false;
    public static Supplier<Boolean> HUD_ABILITIES_VERTICAL = () -> false;
    public static Supplier<String> HUD_SLOT_LABEL_SIDE = () -> "below";
    public static Supplier<Double> HUD_SCALE = () -> 1.0;

    /** Saves the config, set by each platform. */
    public static Runnable HUD_CONFIG_SAVE = () -> {};

    public static void saveHudConfig() {
        HUD_CONFIG_SAVE.run();
    }

    // Resource defaults
    public static Supplier<Double> DEFAULT_MAX_MANA = () -> 500.0;
    public static Supplier<Double> DEFAULT_MAX_ENERGY = () -> 200.0;
    public static Supplier<Double> DEFAULT_MAX_RAGE = () -> 100.0;
    public static Supplier<Double> DEFAULT_MAX_GRIT = () -> 100.0;
    public static Supplier<Double> MAX_SOUL = () -> 9.0;
    /** A folder with race and ability JSON, for development. */
    public static Supplier<String> DEVELOPER_RESOURCE_PATH = () -> "";

    // Territory
    public static Supplier<Integer> TERRITORY_DEFAULT_CLAIM_RADIUS = () -> 1;
    public static Supplier<Integer> TERRITORY_MAX_NODES_PER_PLAYER = () -> -1;
    public static Supplier<Boolean> TERRITORY_INTER_RACE_BLOCKING = () -> true;
    /** In chunks, -1 for no limit. */
    public static Supplier<Integer> TERRITORY_MAP_CLAIM_MAX_DISTANCE = () -> 256;
    /** In coins, 0 is free. */
    public static Supplier<Integer> TERRITORY_CLAIM_COST_PER_CHUNK = () -> 200;
    public static Supplier<Boolean> TERRITORY_ENTRY_MESSAGES = () -> true;

    // Teams
    public static Supplier<Boolean> TEAM_REQUIRE_SAME_RACE = () -> false;
}
