package mc.sayda.creraces.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

/**
 * The config files behind {@link CreRacesConfig}, in config/creraces. Forge has its own support for
 * these, Fabric uses Forge Config API Port. Each loader calls {@link #apply} on load and reload.
 */
public class CreRacesConfigSpec {

    public static final Common COMMON;
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final Client CLIENT;
    public static final ForgeConfigSpec CLIENT_SPEC;

    public static final Entities ENTITIES;
    public static final ForgeConfigSpec ENTITIES_SPEC;

    public static final Worldgen WORLDGEN;
    public static final ForgeConfigSpec WORLDGEN_SPEC;

    static {
        final Pair<Common, ForgeConfigSpec> commonPair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = commonPair.getLeft();
        COMMON_SPEC = commonPair.getRight();

        final Pair<Client, ForgeConfigSpec> clientPair = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = clientPair.getLeft();
        CLIENT_SPEC = clientPair.getRight();

        final Pair<Entities, ForgeConfigSpec> entitiesPair = new ForgeConfigSpec.Builder()
                .configure(Entities::new);
        ENTITIES = entitiesPair.getLeft();
        ENTITIES_SPEC = entitiesPair.getRight();

        final Pair<Worldgen, ForgeConfigSpec> worldgenPair = new ForgeConfigSpec.Builder()
                .configure(Worldgen::new);
        WORLDGEN = worldgenPair.getLeft();
        WORLDGEN_SPEC = worldgenPair.getRight();
    }

    public static class Common {
        public final ForgeConfigSpec.ConfigValue<String> wiki_base_url;
        public final ForgeConfigSpec.ConfigValue<String> wiki_api_base;
        public final ForgeConfigSpec.ConfigValue<String> wiki_page_path;
        public final ForgeConfigSpec.ConfigValue<String> wiki_ability_namespace;
        public final ForgeConfigSpec.ConfigValue<Boolean> disable_remote_docs;
        public final ForgeConfigSpec.ConfigValue<Integer> doc_fetch_timeout_seconds;
        public final ForgeConfigSpec.ConfigValue<String> doc_cache_dir;
        public final ForgeConfigSpec.ConfigValue<String> doc_cache_filename;
        public final ForgeConfigSpec.ConfigValue<String> developer_resource_path;

        public final ForgeConfigSpec.ConfigValue<Boolean> forced_selection;
        public final ForgeConfigSpec.ConfigValue<Double> ability_haste_cap;
        public final ForgeConfigSpec.ConfigValue<Double> racial_ad_multiplier;
        public final ForgeConfigSpec.ConfigValue<Integer> resource_decay_grace_period;

        public final ForgeConfigSpec.ConfigValue<Boolean> coin_drop_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> possession_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> possess_players;
        public final ForgeConfigSpec.ConfigValue<Boolean> ritual_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> sag_wings;
        public final ForgeConfigSpec.ConfigValue<Boolean> gstate_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> origins_bridge_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> origins_builtins_always_shown;
        public final ForgeConfigSpec.ConfigValue<Boolean> builtin_races_enabled;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> disabled_races;

        // Limits, -1 for none
        public final ForgeConfigSpec.ConfigValue<Integer> aoe_max_radius;
        public final ForgeConfigSpec.ConfigValue<Integer> beam_max_length;
        public final ForgeConfigSpec.ConfigValue<Integer> break_blocks_max_radius;
        public final ForgeConfigSpec.ConfigValue<Double> remove_block_hardness_limit;
        public final ForgeConfigSpec.ConfigValue<Integer> customization_value_max_length;
        public final ForgeConfigSpec.ConfigValue<Integer> delay_action_max_ticks;
        public final ForgeConfigSpec.ConfigValue<Integer> entity_data_key_max_length;
        public final ForgeConfigSpec.ConfigValue<Integer> give_item_max_count;
        public final ForgeConfigSpec.ConfigValue<Integer> mass_summon_max_count;
        public final ForgeConfigSpec.ConfigValue<Integer> network_team_name_max_len;
        public final ForgeConfigSpec.ConfigValue<Integer> team_max_size;
        public final ForgeConfigSpec.ConfigValue<Integer> double_jump_cooldown_ticks;
        public final ForgeConfigSpec.ConfigValue<Integer> max_rat_tunnels;

        public final ForgeConfigSpec.ConfigValue<Boolean> mini_build_enabled;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> mini_place_blacklist;
        public final ForgeConfigSpec.ConfigValue<Double> social_defense_range;
        public final ForgeConfigSpec.ConfigValue<Integer> mini_block_light_per_torch;
        public final ForgeConfigSpec.ConfigValue<Integer> mini_block_max_light;
        public final ForgeConfigSpec.ConfigValue<Integer> mini_light_strength;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_light;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_build_requires_learned;
        public final ForgeConfigSpec.ConfigValue<Double> mini_crafting_distance_sqr;
        public final ForgeConfigSpec.ConfigValue<Integer> mini_placement_spam_threshold_ms;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_block_water_resistant;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_break_drops_items;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_respect_hardness;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_timed_mining;
        public final ForgeConfigSpec.ConfigValue<Double> mini_mining_time_multiplier;
        public final ForgeConfigSpec.ConfigValue<Double> mini_tool_wear;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_silk_touch;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> mini_build_dimension_blacklist;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_build_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_build_requires_learned;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> large_place_blacklist;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> large_build_dimension_blacklist;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_respect_hardness;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_timed_mining;
        public final ForgeConfigSpec.ConfigValue<Double> large_mining_time_multiplier;
        public final ForgeConfigSpec.ConfigValue<Double> large_tool_wear;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_silk_touch;
        public final ForgeConfigSpec.ConfigValue<Integer> large_light_strength;

        public final ForgeConfigSpec.ConfigValue<Integer> territory_default_claim_radius;
        public final ForgeConfigSpec.ConfigValue<Integer> territory_max_nodes_per_player;
        public final ForgeConfigSpec.ConfigValue<Boolean> territory_inter_race_blocking;
        public final ForgeConfigSpec.ConfigValue<Integer> territory_map_claim_max_distance;
        public final ForgeConfigSpec.ConfigValue<Integer> territory_claim_cost_per_chunk;
        public final ForgeConfigSpec.ConfigValue<Boolean> territory_entry_messages;

        public final ForgeConfigSpec.ConfigValue<Boolean> team_require_same_race;

        public final ForgeConfigSpec.ConfigValue<Double> default_max_mana;
        public final ForgeConfigSpec.ConfigValue<Double> default_max_energy;
        public final ForgeConfigSpec.ConfigValue<Double> default_max_rage;
        public final ForgeConfigSpec.ConfigValue<Double> default_max_grit;

        public final ForgeConfigSpec.ConfigValue<Boolean> fairy_source_pickup_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> fairy_source_conversion_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> essence_vortex_conversion_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> keep_quest_items;
        public final ForgeConfigSpec.ConfigValue<Boolean> salvaging_enabled;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> salvage_blacklist;
        public final ForgeConfigSpec.ConfigValue<Integer> salvage_return_percent;
        public final ForgeConfigSpec.ConfigValue<Boolean> spell_leveling_enabled;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_max_level;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_prestige_interval;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_max_components;
        public final ForgeConfigSpec.ConfigValue<Double> spell_xp_base;
        public final ForgeConfigSpec.ConfigValue<Double> spell_xp_growth;
        public final ForgeConfigSpec.ConfigValue<Double> spell_xp_per_mana;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_max_known;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_incantation_range;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_max_particles;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_max_sounds;
        public final ForgeConfigSpec.ConfigValue<Boolean> unstable_chalk;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_start_area;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_start_strength;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_start_duration;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_start_time;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_start_mana;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_start_origin;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_max_area;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_max_strength;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_max_duration;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_max_time;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_max_mana;
        public final ForgeConfigSpec.ConfigValue<Integer> spell_pool_max_origin;

        public final ForgeConfigSpec.ConfigValue<Double> faith_age_multiplier;
        public final ForgeConfigSpec.ConfigValue<Double> faith_daily_decay;
        public final ForgeConfigSpec.ConfigValue<Double> faith_death_loss;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_shrine_radius;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_shrine_spacing;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_believers_per_shrine;
        public final ForgeConfigSpec.ConfigValue<Double> faith_prayer_dime_chance;
        public final ForgeConfigSpec.ConfigValue<Double> faith_conversion_chance;
        public final ForgeConfigSpec.ConfigValue<Double> faith_conversion_reputation_factor;
        public final ForgeConfigSpec.ConfigValue<Double> faith_spread_chance;
        public final ForgeConfigSpec.ConfigValue<Double> faith_spread_min_conditions;
        public final ForgeConfigSpec.ConfigValue<Double> faith_inherit_chance;
        public final ForgeConfigSpec.ConfigValue<Double> faith_opinion_factor;
        public final ForgeConfigSpec.ConfigValue<Double> faith_opinion_range;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_renounce_opinion;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_crowding_limit;
        public final ForgeConfigSpec.ConfigValue<Double> faith_default_conditions;
        public final ForgeConfigSpec.ConfigValue<Double> faith_donation_devotion;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_donation_daily_limit;
        public final ForgeConfigSpec.ConfigValue<Double> faith_visitor_prayer_devotion;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> faith_blessing_effects;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_blessing_penny_seconds;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_blessing_dime_seconds;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_blessing_dime_amplifier;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_rank_inactive_days;
        public final ForgeConfigSpec.ConfigValue<Double> faith_maiden_decay_reduction;
        public final ForgeConfigSpec.ConfigValue<Double> faith_maiden_prayer_bonus;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_maiden_radius_bonus;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_maiden_conversions;
        public final ForgeConfigSpec.ConfigValue<Integer> faith_player_maiden_days_per_level;

        public final ForgeConfigSpec.ConfigValue<String> action_default_pocket_dim;
        public final ForgeConfigSpec.ConfigValue<Double> pocket_dim_spacing;
        public final ForgeConfigSpec.ConfigValue<Double> pocket_dim_y;
        public final ForgeConfigSpec.ConfigValue<Integer> pocket_invite_max;
        public final ForgeConfigSpec.ConfigValue<Double> pocket_boundary;

        // Internal
        public final ForgeConfigSpec.ConfigValue<Boolean> race_addons_enabled;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> mirror_locked_color_races;

        public final ForgeConfigSpec.ConfigValue<Integer> passive_execution_interval;
        public final ForgeConfigSpec.ConfigValue<Integer> sunlight_burn_seconds;
        public final ForgeConfigSpec.ConfigValue<Integer> passive_default_max_food;
        public final ForgeConfigSpec.ConfigValue<Double> passive_default_max_saturation;
        public final ForgeConfigSpec.ConfigValue<Double> max_soul;

        public final ForgeConfigSpec.ConfigValue<Double> rat_venom_scaling;
        public final ForgeConfigSpec.ConfigValue<Double> boiling_scaling;
        public final ForgeConfigSpec.ConfigValue<Double> bleeding_scaling;
        public final ForgeConfigSpec.ConfigValue<Double> mana_potion_share;
        public final ForgeConfigSpec.ConfigValue<Double> energy_potion_share;

        public Common(ForgeConfigSpec.Builder builder) {
            builder.push("Documentation");
            wiki_base_url = builder
                    .comment("The base URL for the wiki. Default: https://creraces.wiki.gg")
                    .define("wiki_base_url", CreRacesConfig.WIKI_BASE_URL.get());
            wiki_api_base = builder
                    .comment("The API base URL for the wiki. Default: https://creraces.wiki.gg")
                    .define("wiki_api_base", CreRacesConfig.WIKI_API_BASE.get());
            wiki_page_path = builder
                    .comment("The path part of the wiki URL. Default: wiki")
                    .define("wiki_page_path", CreRacesConfig.WIKI_PAGE_PATH.get());
            wiki_ability_namespace = builder
                    .comment("The prefix for ability pages. Default: Ability")
                    .define("wiki_ability_namespace", CreRacesConfig.WIKI_ABILITY_NAMESPACE.get());
            disable_remote_docs = builder
                    .comment("Don't fetch documentation from the wiki. Default: false")
                    .define("disable_remote_docs", CreRacesConfig.DISABLE_REMOTE_DOCS.get());
            doc_fetch_timeout_seconds = builder
                    .comment("Timeout in seconds for fetching remote documentation. Default: 10")
                    .defineInRange("doc_fetch_timeout_seconds", CreRacesConfig.DOC_FETCH_TIMEOUT_SECONDS.get(), 1, 60);
            doc_cache_dir = builder
                    .comment("Directory name for the documentation cache. Default: creraces/cache")
                    .define("doc_cache_dir", CreRacesConfig.DOC_CACHE_DIR.get());
            doc_cache_filename = builder
                    .comment("Filename for the documentation cache. Default: wiki_docs.json")
                    .define("doc_cache_filename", CreRacesConfig.DOC_CACHE_FILENAME.get());
            developer_resource_path = builder
                    .comment("Path to a data folder whose races, abilities and other engine JSON replace the packaged",
                            "ones on /reload, such as common/src/main/resources/data in a copy of the source.",
                            "Default: empty")
                    .define("developer_resource_path", CreRacesConfig.DEVELOPER_RESOURCE_PATH.get());
            builder.pop();

            builder.push("Gameplay");
            forced_selection = builder
                    .comment("Keep the selection screen open until a race is chosen. Players can't be hurt while",
                            "choosing. Default: true")
                    .define("forced_selection", CreRacesConfig.FORCED_SELECTION.get());
            ability_haste_cap = builder
                    .comment("The soft cap for Ability Haste. Max value is 100. Default: 40.0")
                    .defineInRange("ability_haste_cap", CreRacesConfig.ABILITY_HASTE_CAP.get(), 0.0, 100.0);
            racial_ad_multiplier = builder
                    .comment("Multiplier for Racial Attack Damage (AD). Default: 0.002 (0.2% per point)")
                    .defineInRange("racial_ad_multiplier", CreRacesConfig.RACIAL_AD_MULTIPLIER.get(), 0.0, 100.0);
            resource_decay_grace_period = builder
                    .comment("Grace period (ticks) before Rage/Grit begins to decay. Default: 400")
                    .defineInRange("resource_decay_grace_period",
                            CreRacesConfig.RESOURCE_DECAY_GRACE_PERIOD.get(), 0, 100000);
            coin_drop_enabled = builder
                    .comment("Enable loot-based coin drops. Default: true")
                    .define("coin_drop_enabled", CreRacesConfig.COIN_DROP_ENABLED.get());
            possession_enabled = builder
                    .comment("Let spirits possess mobs and players. Turning it off ends every possession under way.",
                            "Default: true")
                    .define("possession_enabled", CreRacesConfig.POSSESSION_ENABLED.get());
            possess_players = builder
                    .comment("Let spirits possess other players, not only mobs. Default: true")
                    .define("possess_players", CreRacesConfig.POSSESS_PLAYERS.get());
            ritual_enabled = builder
                    .comment("Let a ritual circle's Runic Control Panel turn players into another race. Default: true")
                    .define("ritual_enabled", CreRacesConfig.RITUAL_ENABLED.get());
            sag_wings = builder
                    .comment("Allow wings flight to sag during rain. Default: true")
                    .define("sag_wings", CreRacesConfig.SAG_WINGS.get());
            gstate_enabled = builder
                    .comment("Enable the gender system (affects some race visuals). Default: true")
                    .define("gstate_enabled", CreRacesConfig.GSTATE_ENABLED.get());
            origins_bridge_enabled = builder
                    .comment("Turn Origins addons into CreRaces races. Takes effect on the next world load.",
                            "Default: true")
                    .define("origins_bridge_enabled", CreRacesConfig.ORIGINS_BRIDGE_ENABLED.get());
            origins_builtins_always_shown = builder
                    .comment("Offer Origins' own origins (Avian, Merling...) whenever an Origins addon is installed.",
                            "If false, only the ones an addon's layer names are offered. Default: false")
                    .define("origins_builtins_always_shown", CreRacesConfig.ORIGINS_BUILTINS_ALWAYS_SHOWN.get());
            builtin_races_enabled = builder
                    .comment("Load the races CreRaces ships with. If false, only datapack races load, but they can",
                            "still list built-in ones in creraces:parent_races. Default: true")
                    .define("builtin_races_enabled", CreRacesConfig.BUILTIN_RACES_ENABLED.get());
            disabled_races = builder
                    .comment("Race ids that never load, such as creraces:fairy. Other races can still list them in",
                            "creraces:parent_races. Default: []")
                    .defineList("disabled_races", CreRacesConfig.DISABLED_RACES.get(), s -> s instanceof String);
            builder.pop();

            builder.push("Potion Effects");
            rat_venom_scaling = builder
                    .comment("Damage scaling factor for Rat Venom per stack. Default: 0.05")
                    .defineInRange("rat_venom_scaling", CreRacesConfig.RAT_VENOM_SCALING.get(), 0.0, 10.0);
            boiling_scaling = builder
                    .comment("Damage scaling factor for Boiling per point of AP. Default reaches Boiling 5 at 300 AP.")
                    .defineInRange("boiling_scaling", CreRacesConfig.BOILING_SCALING.get(), 0.0, 10.0);
            bleeding_scaling = builder
                    .comment("Damage scaling factor for Bleeding per point of AP. Default reaches Bleeding 3",
                            "at 300 AP.")
                    .defineInRange("bleeding_scaling", CreRacesConfig.BLEEDING_SCALING.get(), 0.0, 10.0);
            mana_potion_share = builder
                    .comment("Share of the drinker's maximum mana a Potion of Mana gives back. Default: 0.25")
                    .defineInRange("mana_potion_share", CreRacesConfig.MANA_POTION_SHARE.get(), 0.0, 1.0);
            energy_potion_share = builder
                    .comment("Share of the drinker's maximum energy a Potion of Energy gives back. Default: 0.5")
                    .defineInRange("energy_potion_share", CreRacesConfig.ENERGY_POTION_SHARE.get(), 0.0, 1.0);
            builder.pop();

            builder.push("Safety");
            aoe_max_radius = builder
                    .comment("Max radius for creraces:aoe / creraces:apply_effect AoE. -1 = no cap. Default: -1")
                    .defineInRange("aoe_max_radius", CreRacesConfig.AOE_MAX_RADIUS.get(), -1, 512);
            beam_max_length = builder
                    .comment("Max length for creraces:beam. -1 = no cap. Default: -1")
                    .defineInRange("beam_max_length", CreRacesConfig.BEAM_MAX_LENGTH.get(), -1, 512);
            break_blocks_max_radius = builder
                    .comment("Max radius for creraces:break_blocks. -1 = no cap. Default: -1")
                    .defineInRange("break_blocks_max_radius", CreRacesConfig.BREAK_BLOCKS_MAX_RADIUS.get(), -1, 256);
            remove_block_hardness_limit = builder
                    .comment("Max hardness creraces:break_blocks can break. -1.0 = no cap (unbreakable blocks still",
                            "need \"bypass\"). Default: -1.0")
                    .defineInRange("remove_block_hardness_limit",
                            CreRacesConfig.REMOVE_BLOCK_HARDNESS_LIMIT.get(), -1.0, 1000.0);
            customization_value_max_length = builder
                    .comment("Max length for customization values. -1 = no cap. Default: 128")
                    .defineInRange("customization_value_max_length",
                            CreRacesConfig.CUSTOMIZATION_VALUE_MAX_LENGTH.get(), -1, 2048);
            delay_action_max_ticks = builder
                    .comment("Max delay ticks for creraces:delay actions. -1 = no cap. Default: -1")
                    .defineInRange("delay_action_max_ticks", CreRacesConfig.DELAY_ACTION_MAX_TICKS.get(), -1, 72000);
            entity_data_key_max_length = builder
                    .comment("Max character length for creraces:modify_entity_data keys. -1 = no cap. Default: 64")
                    .defineInRange("entity_data_key_max_length",
                            CreRacesConfig.ENTITY_DATA_KEY_MAX_LENGTH.get(), -1, 1024);
            give_item_max_count = builder
                    .comment("Max item count for creraces:give_item. -1 = no cap. Default: -1")
                    .defineInRange("give_item_max_count", CreRacesConfig.GIVE_ITEM_MAX_COUNT.get(), -1, 6400);
            mass_summon_max_count = builder
                    .comment("Max entities one creraces:summon_entity action summons. -1 = no cap. Default: -1")
                    .defineInRange("mass_summon_max_count", CreRacesConfig.MASS_SUMMON_MAX_COUNT.get(), -1, 512);
            network_team_name_max_len = builder
                    .comment("Max length for team names. Default: 16")
                    .defineInRange("network_team_name_max_len", CreRacesConfig.NETWORK_TEAM_NAME_MAX_LEN.get(), 1, 256);
            team_max_size = builder
                    .comment("Max number of players allowed in a team. Default: 16")
                    .defineInRange("team_max_size", CreRacesConfig.TEAM_MAX_SIZE.get(), 1, 1000);
            double_jump_cooldown_ticks = builder
                    .comment("Server-side cooldown (ticks) between DoubleJump packets. Prevents spam. Default: 10")
                    .defineInRange("double_jump_cooldown_ticks",
                            CreRacesConfig.DOUBLE_JUMP_COOLDOWN_TICKS.get(), 1, 200);
            max_rat_tunnels = builder
                    .comment("Max number of active tunnel pairs a Ratkin can have. Default: 1")
                    .defineInRange("max_rat_tunnels", CreRacesConfig.MAX_RAT_TUNNELS.get(), 1, 10);
            builder.pop();

            builder.push("MiniBuild");
            mini_build_enabled = builder
                    .comment("Enable the Mini Build System. Default: true")
                    .define("mini_build_enabled", CreRacesConfig.MINI_BUILD_ENABLED.get());
            mini_place_blacklist = builder
                    .comment("Block ids that can't be placed as mini blocks. Default: []")
                    .defineList("mini_place_blacklist",
                            CreRacesConfig.MINI_PLACE_BLACKLIST.get(), s -> s instanceof String);
            mini_block_light_per_torch = builder
                    .comment("Light level added per torch in a mini-block. Default: 5")
                    .defineInRange("mini_block_light_per_torch",
                            CreRacesConfig.MINI_BLOCK_LIGHT_PER_TORCH.get(), 0, 15);
            mini_block_max_light = builder
                    .comment("Maximum light level for a mini-block. Default: 15")
                    .defineInRange("mini_block_max_light", CreRacesConfig.MINI_BLOCK_MAX_LIGHT.get(), 0, 15);
            mini_light_strength = builder
                    .comment("How far light carries in mini builds, in percent. At 100 it fades one level per slot, at",
                            "400 a mini torch reaches as far as a torch. Higher values cost performance. The server's",
                            "setting is used in multiplayer. Default: 100")
                    .defineInRange("mini_light_strength", CreRacesConfig.MINI_LIGHT_STRENGTH.get(), 100, 400);
            mini_light = builder
                    .comment("Work light out slot by slot in mini builds. Turned off, slots take the real light around",
                            "their mini block: try it if mini builds freeze or slow the game. Clients use their own",
                            "setting. Default: true")
                    .define("mini_light", CreRacesConfig.MINI_LIGHT.get());
            mini_build_requires_learned = builder
                    .comment("Only let players who are mini or have the Mini Build ability use and build mini builds.",
                            "Default: true")
                    .define("mini_build_requires_learned", CreRacesConfig.MINI_BUILD_REQUIRES_LEARNED.get());
            mini_crafting_distance_sqr = builder
                    .comment("Distance squared at which minibuilding works. Default: 64.0")
                    .defineInRange("mini_crafting_distance_sqr",
                            CreRacesConfig.MINI_CRAFTING_DISTANCE_SQR.get(), 1.0, 1024.0);
            mini_placement_spam_threshold_ms = builder
                    .comment("Minimum MS between mini block placements. Default: 50")
                    .defineInRange("mini_placement_spam_threshold_ms",
                            CreRacesConfig.MINI_PLACEMENT_SPAM_THRESHOLD_MS.get(), 0, 1000);
            mini_block_water_resistant = builder
                    .comment("Mini blocks can't be washed away by flowing water or lava. Default: true")
                    .define("mini_block_water_resistant", CreRacesConfig.MINI_BLOCK_WATER_RESISTANT.get());
            mini_break_drops_items = builder
                    .comment("Drop the items of a broken mini block. If false, they go to the inventory. Default: true")
                    .define("mini_break_drops_items", CreRacesConfig.MINI_BREAK_DROPS_ITEMS.get());
            mini_respect_hardness = builder
                    .comment("Mini blocks keep their hardness and blast resistance, and mini TNT has a quarter of the",
                            "power. If false, explosions take whole mini blocks. Default: true")
                    .define("mini_respect_hardness", CreRacesConfig.MINI_RESPECT_HARDNESS.get());
            mini_timed_mining = builder
                    .comment("Mining a mini block takes time, wears the tool and needs the right tool for drops. If",
                            "false, it breaks on the first hit. Default: true")
                    .define("mini_timed_mining", CreRacesConfig.MINI_TIMED_MINING.get());
            mini_mining_time_multiplier = builder
                    .comment("Multiplier for the time it takes to mine a mini block. Default: 1.0")
                    .defineInRange("mini_mining_time_multiplier",
                            CreRacesConfig.MINI_MINING_TIME_MULTIPLIER.get(), 0.01, 100.0);
            mini_tool_wear = builder
                    .comment("Durability a tool loses per mini block. 0.25 is one point every 4 blocks on average.",
                            "Default: 1.0")
                    .defineInRange("mini_tool_wear", CreRacesConfig.MINI_TOOL_WEAR.get(), 0.0, 64.0);
            mini_silk_touch = builder
                    .comment("Mini blocks mined in survival always drop themselves. If false, they drop their normal",
                            "loot. Default: false")
                    .define("mini_silk_touch", CreRacesConfig.MINI_SILK_TOUCH.get());
            mini_build_dimension_blacklist = builder
                    .comment("Dimensions where mini block placement is blocked. Default: [creraces:fairy_realm]")
                    .defineList("mini_build_dimension_blacklist",
                            CreRacesConfig.MINI_BUILD_DIMENSION_BLACKLIST.get(), s -> s instanceof String);
            builder.pop();

            builder.push("LargeBuild");
            large_build_enabled = builder
                    .comment("Enable placing large (2x2x2) blocks. Default: true")
                    .define("large_build_enabled", CreRacesConfig.LARGE_BUILD_ENABLED.get());
            large_build_requires_learned = builder
                    .comment("Only let players who are large or have the Large Build ability use and build large",
                            "blocks. Default: true")
                    .define("large_build_requires_learned", CreRacesConfig.LARGE_BUILD_REQUIRES_LEARNED.get());
            large_place_blacklist = builder
                    .comment("Block ids that can't be placed as large blocks. Default: []")
                    .defineList("large_place_blacklist",
                            CreRacesConfig.LARGE_PLACE_BLACKLIST.get(), s -> s instanceof String);
            large_build_dimension_blacklist = builder
                    .comment("Dimensions where large blocks can't be placed. Default: [creraces:fairy_realm]")
                    .defineList("large_build_dimension_blacklist",
                            CreRacesConfig.LARGE_BUILD_DIMENSION_BLACKLIST.get(), s -> s instanceof String);
            large_respect_hardness = builder
                    .comment("Large blocks keep their hardness and blast resistance. If false, any explosion breaks",
                            "them. Default: true")
                    .define("large_respect_hardness", CreRacesConfig.LARGE_RESPECT_HARDNESS.get());
            large_timed_mining = builder
                    .comment("Mining a large block takes time and needs the right tool for drops. If false, it breaks",
                            "on the first hit. Default: true")
                    .define("large_timed_mining", CreRacesConfig.LARGE_TIMED_MINING.get());
            large_mining_time_multiplier = builder
                    .comment("Multiplier for the time it takes to mine a large block. Default: 1.0")
                    .defineInRange("large_mining_time_multiplier",
                            CreRacesConfig.LARGE_MINING_TIME_MULTIPLIER.get(), 0.01, 100.0);
            large_tool_wear = builder
                    .comment("Durability a tool loses per large block. 0.25 is one point every 4 blocks on average.",
                            "Default: 1.0")
                    .defineInRange("large_tool_wear", CreRacesConfig.LARGE_TOOL_WEAR.get(), 0.0, 64.0);
            large_silk_touch = builder
                    .comment("Large blocks mined in survival always drop themselves. If false, they drop their normal",
                            "loot. Default: false")
                    .define("large_silk_touch", CreRacesConfig.LARGE_SILK_TOUCH.get());
            large_light_strength = builder
                    .comment("How far light from large blocks carries, in percent. At 50 a large torch reaches as far",
                            "as a torch, at 100 twice as far. Higher values cost performance. The server's setting is",
                            "used in multiplayer. Default: 100")
                    .defineInRange("large_light_strength", CreRacesConfig.LARGE_LIGHT_STRENGTH.get(), 50, 400);
            builder.pop();

            builder.push("Territory");
            territory_default_claim_radius = builder
                    .comment("Chunk radius for the initial faction claim grid (1 = 3x3). Default: 1")
                    .defineInRange("territory_default_claim_radius",
                            CreRacesConfig.TERRITORY_DEFAULT_CLAIM_RADIUS.get(), 0, 8);
            territory_max_nodes_per_player = builder
                    .comment("Max territory nodes a player can place. -1 = unlimited. Default: -1")
                    .defineInRange("territory_max_nodes_per_player",
                            CreRacesConfig.TERRITORY_MAX_NODES_PER_PLAYER.get(), -1, 1024);
            territory_inter_race_blocking = builder
                    .comment("Cross-race claims block each other. Default: true")
                    .define("territory_inter_race_blocking", CreRacesConfig.TERRITORY_INTER_RACE_BLOCKING.get());
            territory_map_claim_max_distance = builder
                    .comment("Max chunk-distance for territory map claims. -1 = unlimited. Default: 256")
                    .defineInRange("territory_map_claim_max_distance",
                            CreRacesConfig.TERRITORY_MAP_CLAIM_MAX_DISTANCE.get(), -1, 10000);
            territory_claim_cost_per_chunk = builder
                    .comment("Coins deducted per chunk when claiming territory. 0 = free. Default: 200")
                    .defineInRange("territory_claim_cost_per_chunk",
                            CreRacesConfig.TERRITORY_CLAIM_COST_PER_CHUNK.get(), 0, 100000);
            territory_entry_messages = builder
                    .comment("Show actionbar messages when entering or leaving claimed territory. Default: true")
                    .define("territory_entry_messages", CreRacesConfig.TERRITORY_ENTRY_MESSAGES.get());
            builder.pop();

            builder.push("Team");
            team_require_same_race = builder
                    .comment("If true, team invites are restricted to players of the same race. Default: false")
                    .define("team_require_same_race", CreRacesConfig.TEAM_REQUIRE_SAME_RACE.get());
            builder.pop();

            builder.push("FairyRealm");
            fairy_source_pickup_enabled = builder
                    .comment("Allow picking up Fairy Source with a bucket. Default: false")
                    .define("fairy_source_pickup_enabled", CreRacesConfig.FAIRY_SOURCE_PICKUP_ENABLED.get());
            fairy_source_conversion_enabled = builder
                    .comment("Let Fairy Source form a new source block between two sources, like water. Default: false")
                    .define("fairy_source_conversion_enabled", CreRacesConfig.FAIRY_SOURCE_CONVERSION_ENABLED.get());
            builder.pop();

            builder.push("Essence");
            essence_vortex_conversion_enabled = builder
                    .comment("Allow converting an essence vortex by right-clicking it with a shard. Default: true")
                    .define("essence_vortex_conversion_enabled",
                            CreRacesConfig.ESSENCE_VORTEX_CONVERSION_ENABLED.get());
            builder.pop();

            builder.push("Quest");
            keep_quest_items = builder
                    .comment("Let players keep the items they collect for a quest. Default: false")
                    .define("keep_quest_items", CreRacesConfig.KEEP_QUEST_ITEMS.get());
            builder.pop();

            builder.push("Workshop");
            salvaging_enabled = builder
                    .comment("Lets the Tinkerer's Workshop take crafted items apart. Default: true")
                    .define("salvaging_enabled", CreRacesConfig.SALVAGING_ENABLED.get());
            salvage_blacklist = builder
                    .comment("Item ids and #tags the Tinkerer's Workshop won't take apart. Default: []")
                    .defineList("salvage_blacklist", CreRacesConfig.SALVAGE_BLACKLIST.get(), s -> s instanceof String);
            salvage_return_percent = builder
                    .comment("Percent of an item's parts the Tinkerer's Workshop gives back, picked at random.",
                            "Fractions round by chance, so at 50 a single part comes back half the time. Default: 50")
                    .defineInRange("salvage_return_percent", CreRacesConfig.SALVAGE_RETURN_PERCENT.get(), 0, 100);
            builder.pop();

            builder.push("Spellcrafting");
            spell_leveling_enabled = builder
                    .comment("Let spellcasting level up. If false, players keep their starting pools. Default: true")
                    .define("spell_leveling_enabled", CreRacesConfig.SPELL_LEVELING_ENABLED.get());
            spell_max_level = builder
                    .comment("The highest spellcasting level. Default: 100")
                    .defineInRange("spell_max_level", CreRacesConfig.SPELL_MAX_LEVEL.get(), 1, 1000);
            spell_prestige_interval = builder
                    .comment("Every this many levels a spell may hold one more area and one more function. Default: 10")
                    .defineInRange("spell_prestige_interval", CreRacesConfig.SPELL_PRESTIGE_INTERVAL.get(), 1, 1000);
            spell_max_components = builder
                    .comment("The most areas, and the most functions, a single spell can ever hold. Default: 4")
                    .defineInRange("spell_max_components", CreRacesConfig.SPELL_MAX_COMPONENTS.get(), 1, 16);
            spell_xp_base = builder
                    .comment("Spellcasting XP needed for the first level-up. Default: 100")
                    .defineInRange("spell_xp_base", CreRacesConfig.SPELL_XP_BASE.get(), 1.0, 1000000.0);
            spell_xp_growth = builder
                    .comment("Each level needs this many times the XP of the one before. Default: 1.15")
                    .defineInRange("spell_xp_growth", CreRacesConfig.SPELL_XP_GROWTH.get(), 1.0, 10.0);
            spell_xp_per_mana = builder
                    .comment("Spellcasting XP gained per point of mana a cast spends. Default: 1")
                    .defineInRange("spell_xp_per_mana", CreRacesConfig.SPELL_XP_PER_MANA.get(), 0.0, 1000.0);
            spell_max_known = builder
                    .comment("How many spells a player can know at once. Default: 12")
                    .defineInRange("spell_max_known", CreRacesConfig.SPELL_MAX_KNOWN.get(), 1, 256);
            spell_incantation_range = builder
                    .comment("How far a spoken incantation carries in chat, in blocks. -1 reaches everyone.",
                            "Default: 32")
                    .defineInRange("spell_incantation_range", CreRacesConfig.SPELL_INCANTATION_RANGE.get(), -1, 100000);
            spell_max_particles = builder
                    .comment("The most particles a spell's design can list. The composer has room for 6. Default: 3")
                    .defineInRange("spell_max_particles", CreRacesConfig.SPELL_MAX_PARTICLES.get(), 0, 6);
            spell_max_sounds = builder
                    .comment("The most sounds a spell's design can list. The composer has room for 6. Default: 2")
                    .defineInRange("spell_max_sounds", CreRacesConfig.SPELL_MAX_SOUNDS.get(), 0, 6);
            unstable_chalk = builder
                    .comment("Rub out chalk lines when a block under them is removed. If false, they stay in the air.",
                            "Default: true")
                    .define("unstable_chalk", CreRacesConfig.UNSTABLE_CHALK.get());
            spell_pool_start_area = builder
                    .comment("Points a player starts with in the area size pool. Default: 5")
                    .defineInRange("spell_pool_start_area", CreRacesConfig.SPELL_POOL_START_AREA.get(), 0, 1000);
            spell_pool_start_strength = builder
                    .comment("Points a player starts with in the function strength pool. Default: 5")
                    .defineInRange("spell_pool_start_strength",
                            CreRacesConfig.SPELL_POOL_START_STRENGTH.get(), 0, 1000);
            spell_pool_start_duration = builder
                    .comment("Points a player starts with in the duration pool. Default: 5")
                    .defineInRange("spell_pool_start_duration",
                            CreRacesConfig.SPELL_POOL_START_DURATION.get(), 0, 1000);
            spell_pool_start_time = builder
                    .comment("Points a player starts with in the casting time pool. Default: 5")
                    .defineInRange("spell_pool_start_time", CreRacesConfig.SPELL_POOL_START_TIME.get(), 0, 1000);
            spell_pool_start_mana = builder
                    .comment("Points a player starts with in the mana cost pool. Default: 5")
                    .defineInRange("spell_pool_start_mana", CreRacesConfig.SPELL_POOL_START_MANA.get(), 0, 1000);
            spell_pool_start_origin = builder
                    .comment("Points a player starts with in the origin distance pool. Default: 5")
                    .defineInRange("spell_pool_start_origin", CreRacesConfig.SPELL_POOL_START_ORIGIN.get(), 0, 1000);
            spell_pool_max_area = builder
                    .comment("The most points the area size pool can hold. Default: 50")
                    .defineInRange("spell_pool_max_area", CreRacesConfig.SPELL_POOL_MAX_AREA.get(), 0, 1000);
            spell_pool_max_strength = builder
                    .comment("The most points the function strength pool can hold. Default: 50")
                    .defineInRange("spell_pool_max_strength", CreRacesConfig.SPELL_POOL_MAX_STRENGTH.get(), 0, 1000);
            spell_pool_max_duration = builder
                    .comment("The most points the duration pool can hold. Default: 50")
                    .defineInRange("spell_pool_max_duration", CreRacesConfig.SPELL_POOL_MAX_DURATION.get(), 0, 1000);
            spell_pool_max_time = builder
                    .comment("The most points the casting time pool can hold. Default: 50")
                    .defineInRange("spell_pool_max_time", CreRacesConfig.SPELL_POOL_MAX_TIME.get(), 0, 1000);
            spell_pool_max_mana = builder
                    .comment("The most points the mana cost pool can hold. Default: 50")
                    .defineInRange("spell_pool_max_mana", CreRacesConfig.SPELL_POOL_MAX_MANA.get(), 0, 1000);
            spell_pool_max_origin = builder
                    .comment("The most points the origin distance pool can hold. Default: 50")
                    .defineInRange("spell_pool_max_origin", CreRacesConfig.SPELL_POOL_MAX_ORIGIN.get(), 0, 1000);
            builder.pop();

            builder.push("Faith");
            faith_age_multiplier = builder
                    .comment("Extra prayer value per day of race age (config:faith_age_multiplier). Default: 0.1")
                    .defineInRange("faith_age_multiplier", CreRacesConfig.FAITH_AGE_MULTIPLIER.get(), 0.0, 1000.0);
            faith_daily_decay = builder
                    .comment("Faith lost at each sunrise the player is online for (config:faith_daily_decay).",
                            "Default: 2")
                    .defineInRange("faith_daily_decay", CreRacesConfig.FAITH_DAILY_DECAY.get(), 0.0, 1000000.0);
            faith_death_loss = builder
                    .comment("Share of faith lost on death, 0 to 1 (config:faith_death_loss). Default: 0.1")
                    .defineInRange("faith_death_loss", CreRacesConfig.FAITH_DEATH_LOSS.get(), 0.0, 1.0);
            faith_shrine_radius = builder
                    .comment("How far from a donation box its owner's believers are called to pray, in blocks.",
                            "Default: 32")
                    .defineInRange("faith_shrine_radius", CreRacesConfig.FAITH_SHRINE_RADIUS.get(), 1, 128);
            faith_shrine_spacing = builder
                    .comment("How far apart one player's donation boxes must be, in blocks. Default: 64")
                    .defineInRange("faith_shrine_spacing", CreRacesConfig.FAITH_SHRINE_SPACING.get(), 0, 100000);
            faith_believers_per_shrine = builder
                    .comment("The most prayers one donation box takes a day. -1 is no limit. Default: -1")
                    .defineInRange("faith_believers_per_shrine",
                            CreRacesConfig.FAITH_BELIEVERS_PER_SHRINE.get(), -1, 10000);
            faith_prayer_dime_chance = builder
                    .comment("Chance a prayer leaves a dime in the box instead of a penny. Default: 0.1")
                    .defineInRange("faith_prayer_dime_chance", CreRacesConfig.FAITH_PRAYER_DIME_CHANCE.get(), 0.0, 1.0);
            faith_conversion_chance = builder
                    .comment("Chance an Omamori converts a villager with no reputation toward the giver. Default: 0.3")
                    .defineInRange("faith_conversion_chance", CreRacesConfig.FAITH_CONVERSION_CHANCE.get(), 0.0, 1.0);
            faith_conversion_reputation_factor = builder
                    .comment("Added to the conversion chance per point of reputation with the villager. Default: 0.01")
                    .defineInRange("faith_conversion_reputation_factor",
                            CreRacesConfig.FAITH_CONVERSION_REPUTATION_FACTOR.get(), 0.0, 1.0);
            faith_spread_chance = builder
                    .comment("Chance a well-kept believer converts a neighbour when it prays. Default: 0.05")
                    .defineInRange("faith_spread_chance", CreRacesConfig.FAITH_SPREAD_CHANCE.get(), 0.0, 1.0);
            faith_spread_min_conditions = builder
                    .comment("Living conditions, 0 to 1, a believer needs before it can convert neighbours.",
                            "Default: 0.75")
                    .defineInRange("faith_spread_min_conditions",
                            CreRacesConfig.FAITH_SPREAD_MIN_CONDITIONS.get(), 0.0, 1.0);
            faith_inherit_chance = builder
                    .comment("Chance a baby shares the faith of its one believing parent. With two it always takes one",
                            "of theirs. Default: 0.5")
                    .defineInRange("faith_inherit_chance", CreRacesConfig.FAITH_INHERIT_CHANCE.get(), 0.0, 1.0);
            faith_opinion_factor = builder
                    .comment("Share of a prayer gained or lost per point of the believer's opinion of its owner.",
                            "Default: 0.005")
                    .defineInRange("faith_opinion_factor", CreRacesConfig.FAITH_OPINION_FACTOR.get(), 0.0, 1.0);
            faith_opinion_range = builder
                    .comment("How much opinion can add to or take from a prayer. 0.5 is up to half of it. Default: 0.5")
                    .defineInRange("faith_opinion_range", CreRacesConfig.FAITH_OPINION_RANGE.get(), 0.0, 1.0);
            faith_renounce_opinion = builder
                    .comment("Believers give up their faith when their opinion of its owner drops to this.",
                            "Default: -100")
                    .defineInRange("faith_renounce_opinion", CreRacesConfig.FAITH_RENOUNCE_OPINION.get(), -1000, 0);
            faith_crowding_limit = builder
                    .comment("Believers with more than this many others within 2 blocks have their conditions halved.",
                            "Default: 2")
                    .defineInRange("faith_crowding_limit", CreRacesConfig.FAITH_CROWDING_LIMIT.get(), 0, 100);
            faith_default_conditions = builder
                    .comment("Living conditions for believers without home or job memories, such as modded villagers.",
                            "Default: 0.5")
                    .defineInRange("faith_default_conditions", CreRacesConfig.FAITH_DEFAULT_CONDITIONS.get(), 0.0, 1.0);
            faith_donation_devotion = builder
                    .comment("Prayers' worth of faith per coin of value a player donates (a penny is 1, a dime 10).",
                            "Default: 0.5")
                    .defineInRange("faith_donation_devotion",
                            CreRacesConfig.FAITH_DONATION_DEVOTION.get(), 0.0, 1000.0);
            faith_donation_daily_limit = builder
                    .comment("Coins one player can give one donation box a day. Default: 3")
                    .defineInRange("faith_donation_daily_limit",
                            CreRacesConfig.FAITH_DONATION_DAILY_LIMIT.get(), 0, 1000);
            faith_visitor_prayer_devotion = builder
                    .comment("Prayers' worth of faith a visiting player's free daily prayer gives. Default: 0.25")
                    .defineInRange("faith_visitor_prayer_devotion",
                            CreRacesConfig.FAITH_VISITOR_PRAYER_DEVOTION.get(), 0.0, 1000.0);
            faith_blessing_effects = builder
                    .comment("Effects a blessing picks from.")
                    .defineList("faith_blessing_effects",
                            CreRacesConfig.FAITH_BLESSING_EFFECTS.get(), s -> s instanceof String);
            faith_blessing_penny_seconds = builder
                    .comment("How long a penny's blessing lasts, in seconds (give or take a quarter). Default: 240")
                    .defineInRange("faith_blessing_penny_seconds",
                            CreRacesConfig.FAITH_BLESSING_PENNY_SECONDS.get(), 1, 100000);
            faith_blessing_dime_seconds = builder
                    .comment("How long a dime's blessing lasts, in seconds (give or take a quarter). Default: 600")
                    .defineInRange("faith_blessing_dime_seconds",
                            CreRacesConfig.FAITH_BLESSING_DIME_SECONDS.get(), 1, 100000);
            faith_blessing_dime_amplifier = builder
                    .comment("The amplifier of a dime's blessing; 1 is level II. A penny's is always level I.",
                            "Default: 1")
                    .defineInRange("faith_blessing_dime_amplifier",
                            CreRacesConfig.FAITH_BLESSING_DIME_AMPLIFIER.get(), 0, 9);
            faith_rank_inactive_days = builder
                    .comment("Players not seen for this many days don't count toward the faith rank. Default: 14")
                    .defineInRange("faith_rank_inactive_days",
                            CreRacesConfig.FAITH_RANK_INACTIVE_DAYS.get(), 1, 100000);
            faith_maiden_decay_reduction = builder
                    .comment("Share of the daily decay saved when a shrine maiden worked that day or the day before",
                            "(config:faith_maiden_decay_reduction). Default: 0.5")
                    .defineInRange("faith_maiden_decay_reduction",
                            CreRacesConfig.FAITH_MAIDEN_DECAY_REDUCTION.get(), 0.0, 1.0);
            faith_maiden_prayer_bonus = builder
                    .comment("Extra devotion per shrine maiden level for prayers on days she worked. Default: 0.05")
                    .defineInRange("faith_maiden_prayer_bonus",
                            CreRacesConfig.FAITH_MAIDEN_PRAYER_BONUS.get(), 0.0, 100.0);
            faith_maiden_radius_bonus = builder
                    .comment("Blocks per shrine maiden level added to faith_shrine_radius on days she worked.",
                            "Default: 4")
                    .defineInRange("faith_maiden_radius_bonus",
                            CreRacesConfig.FAITH_MAIDEN_RADIUS_BONUS.get(), 0, 64);
            faith_maiden_conversions = builder
                    .comment("Villagers a shrine maiden tries to convert per level and day. Default: 1")
                    .defineInRange("faith_maiden_conversions",
                            CreRacesConfig.FAITH_MAIDEN_CONVERSIONS.get(), 0, 100);
            faith_player_maiden_days_per_level = builder
                    .comment("Days a player shrine maiden works for each level, up to level 5. Default: 5")
                    .defineInRange("faith_player_maiden_days_per_level",
                            CreRacesConfig.FAITH_PLAYER_MAIDEN_DAYS_PER_LEVEL.get(), 1, 1000);
            builder.pop();

            builder.push("Pockets");
            action_default_pocket_dim = builder
                    .comment("Default dimension ID for player pockets. Default: creraces:pocket")
                    .define("action_default_pocket_dim", CreRacesConfig.ACTION_DEFAULT_POCKET_DIM.get());
            pocket_dim_spacing = builder
                    .comment("Distance between player pockets. Don't lower it on an existing world, and keep it over",
                            "twice pocket_boundary. Default: 1000.0")
                    .defineInRange("pocket_dim_spacing", CreRacesConfig.POCKET_DIM_SPACING.get(), 100.0, 30000.0);
            pocket_dim_y = builder
                    .comment("Y coordinate for pocket floors. Default: 128.0")
                    .defineInRange("pocket_dim_y", CreRacesConfig.POCKET_DIM_Y.get(), 0.0, 255.0);
            pocket_invite_max = builder
                    .comment("Max number of pending invitations a player can have. -1 = no cap. Default: -1")
                    .defineInRange("pocket_invite_max", CreRacesConfig.POCKET_INVITE_MAX.get(), -1, 1024);
            pocket_boundary = builder
                    .comment("How far from the pocket's origin it can be expanded. Default: 450.0")
                    .defineInRange("pocket_boundary", CreRacesConfig.POCKET_BOUNDARY.get(), 10.0, 1000.0);
            builder.pop();

            builder.push("Internal");
            passive_execution_interval = builder
                    .comment("Interval in ticks between passive ability executions. Default: 20")
                    .defineInRange("passive_execution_interval",
                            CreRacesConfig.PASSIVE_EXECUTION_INTERVAL.get(), 1, 1200);
            sunlight_burn_seconds = builder
                    .comment("Duration of burn effect from sunlight in seconds. Default: 5")
                    .defineInRange("sunlight_burn_seconds", CreRacesConfig.SUNLIGHT_BURN_SECONDS.get(), 0, 3600);
            passive_default_max_food = builder
                    .comment("Default max food level override. Default: 20")
                    .defineInRange("passive_default_max_food", CreRacesConfig.PASSIVE_DEFAULT_MAX_FOOD.get(), 1, 100);
            passive_default_max_saturation = builder
                    .comment("Default max saturation level override. Default: 20.0")
                    .defineInRange("passive_default_max_saturation",
                            CreRacesConfig.PASSIVE_DEFAULT_MAX_SATURATION.get(), 0.0, 100.0);
            race_addons_enabled = builder
                    .comment("Enable racial visual body part addons. Default: true")
                    .define("race_addons_enabled", CreRacesConfig.RACE_ADDONS_ENABLED.get());
            mirror_locked_color_races = builder
                    .comment("Races that can't pick their own colors in the Mirror. Their sub-races are included.",
                            "Default: [creraces:fairy]")
                    .defineList("mirror_locked_color_races",
                            CreRacesConfig.MIRROR_LOCKED_COLOR_RACES.get(), s -> s instanceof String);
            max_soul = builder
                    .comment("Maximum soul value for soul-based races. Default: 9.0")
                    .defineInRange("max_soul", CreRacesConfig.MAX_SOUL.get(), 0.0, 100.0);
            builder.pop();

            builder.push("Social");
            social_defense_range = builder
                    .comment("Range (blocks) for social passive defense assistance. Default: 16.0")
                    .defineInRange("social_defense_range", CreRacesConfig.RACE_SOCIAL_DEFENSE_RANGE.get(), 0.0, 128.0);
            builder.pop();

            builder.push("Resources");
            default_max_mana = builder
                    .comment("Max mana before bonuses from races and gear. Default: 500.0")
                    .defineInRange("default_max_mana", CreRacesConfig.DEFAULT_MAX_MANA.get(), 0.0, 1000.0);
            default_max_energy = builder
                    .comment("Max energy before bonuses from races and gear. Default: 200.0")
                    .defineInRange("default_max_energy", CreRacesConfig.DEFAULT_MAX_ENERGY.get(), 0.0, 1000.0);
            default_max_rage = builder
                    .comment("Max rage before bonuses from races and gear. Default: 100.0")
                    .defineInRange("default_max_rage", CreRacesConfig.DEFAULT_MAX_RAGE.get(), 0.0, 1000.0);
            default_max_grit = builder
                    .comment("Max grit before bonuses from races and gear. Default: 100.0")
                    .defineInRange("default_max_grit", CreRacesConfig.DEFAULT_MAX_GRIT.get(), 0.0, 1000.0);
            builder.pop();
        }
    }

    public static class Client {
        public final ForgeConfigSpec.ConfigValue<Integer> visual_sync_distance;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_face_shading;
        public final ForgeConfigSpec.ConfigValue<Boolean> mini_corner_shading;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_face_shading;
        public final ForgeConfigSpec.ConfigValue<Boolean> large_corner_shading;
        public final ForgeConfigSpec.ConfigValue<Boolean> race_overlays_enabled;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_anchor_x;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_anchor_y;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_portrait_x;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_portrait_y;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_abilities_x;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_abilities_y;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_bars_x;
        public final ForgeConfigSpec.ConfigValue<Integer> hud_bars_y;
        public final ForgeConfigSpec.ConfigValue<String> bar_label_mode;
        public final ForgeConfigSpec.ConfigValue<Boolean> bar_show_seconds;
        public final ForgeConfigSpec.ConfigValue<Boolean> hud_bars_grow_up;
        public final ForgeConfigSpec.ConfigValue<Boolean> hud_abilities_vertical;
        public final ForgeConfigSpec.ConfigValue<String> hud_slot_label_side;
        public final ForgeConfigSpec.DoubleValue hud_scale;

        public Client(ForgeConfigSpec.Builder builder) {
            builder.push("Rendering");
            visual_sync_distance = builder
                    .comment("Distance (blocks) for visual sync (beams, tethers, animations). Default: 64")
                    .defineInRange("visual_sync_distance", CreRacesConfig.VISUAL_SYNC_DISTANCE.get(), 1, 512);
            mini_face_shading = builder
                    .comment("Shade the faces of mini blocks like normal blocks, with the tops brightest.",
                            "Default: true")
                    .define("mini_face_shading", CreRacesConfig.MINI_FACE_SHADING.get());
            mini_corner_shading = builder
                    .comment("Smooth lighting on mini blocks. Needs smooth lighting in the video settings.",
                            "Default: true")
                    .define("mini_corner_shading", CreRacesConfig.MINI_CORNER_SHADING.get());
            large_face_shading = builder
                    .comment("Shade the faces of large blocks like normal blocks, with the tops brightest.",
                            "Default: true")
                    .define("large_face_shading", CreRacesConfig.LARGE_FACE_SHADING.get());
            large_corner_shading = builder
                    .comment("Smooth lighting on large blocks. Needs smooth lighting in the video settings.",
                            "Default: true")
                    .define("large_corner_shading", CreRacesConfig.LARGE_CORNER_SHADING.get());
            builder.pop();

            builder.push("HUD");
            race_overlays_enabled = builder
                    .comment("Enable racial UI overlays. Default: true")
                    .define("race_overlays_enabled", CreRacesConfig.RACE_OVERLAYS_ENABLED.get());
            hud_anchor_x = builder
                    .comment("Global HUD anchor X offset. Default: -12")
                    .defineInRange("hud_anchor_x", CreRacesConfig.HUD_ANCHOR_X.get(), -2048, 2048);
            hud_anchor_y = builder
                    .comment("Global HUD anchor Y offset. Default: -9")
                    .defineInRange("hud_anchor_y", CreRacesConfig.HUD_ANCHOR_Y.get(), -2048, 2048);
            hud_portrait_x = builder
                    .comment("Portrait group X position. Default: 14")
                    .defineInRange("hud_portrait_x", CreRacesConfig.HUD_PORTRAIT_X.get(), -2048, 2048);
            hud_portrait_y = builder
                    .comment("Portrait group Y position. Default: 13")
                    .defineInRange("hud_portrait_y", CreRacesConfig.HUD_PORTRAIT_Y.get(), -2048, 2048);
            hud_abilities_x = builder
                    .comment("Ability slots group X position. Default: 54")
                    .defineInRange("hud_abilities_x", CreRacesConfig.HUD_ABILITIES_X.get(), -2048, 2048);
            hud_abilities_y = builder
                    .comment("Ability slots group Y position. Default: 17")
                    .defineInRange("hud_abilities_y", CreRacesConfig.HUD_ABILITIES_Y.get(), -2048, 2048);
            hud_bars_x = builder
                    .comment("Overlay bars group X position. Default: 16")
                    .defineInRange("hud_bars_x", CreRacesConfig.HUD_BARS_X.get(), -2048, 2048);
            hud_bars_y = builder
                    .comment("Overlay bars group Y position. Default: 62")
                    .defineInRange("hud_bars_y", CreRacesConfig.HUD_BARS_Y.get(), -2048, 2048);
            bar_label_mode = builder
                    .comment("Bar label display mode: name_value, name, value, hidden. Default: name_value")
                    .define("bar_label_mode", CreRacesConfig.BAR_LABEL_MODE.get());
            bar_show_seconds = builder
                    .comment("Show cooldown time as seconds (true) or raw ticks (false). Default: true")
                    .define("bar_show_seconds", CreRacesConfig.BAR_SHOW_SECONDS.get());
            hud_bars_grow_up = builder
                    .comment("Stack overlay bars upward from anchor instead of downward. Default: false")
                    .define("hud_bars_grow_up", CreRacesConfig.HUD_BARS_GROW_UP.get());
            hud_abilities_vertical = builder
                    .comment("Stack ability slots vertically instead of horizontally. Default: false")
                    .define("hud_abilities_vertical", CreRacesConfig.HUD_ABILITIES_VERTICAL.get());
            hud_slot_label_side = builder
                    .comment("Ability slot keybind label position: below, side, top, left, none. Default: below")
                    .define("hud_slot_label_side", CreRacesConfig.HUD_SLOT_LABEL_SIDE.get());
            hud_scale = builder
                    .comment("HUD scale multiplier (1.0 = 100%). Default: 1.0")
                    .defineInRange("hud_scale", CreRacesConfig.HUD_SCALE.get(), 0.1, 5.0);
            builder.pop();
        }
    }

    public static class Entities {

        public final ForgeConfigSpec.DoubleValue troll_pillar_health;
        public final ForgeConfigSpec.DoubleValue troll_pillar_armor;
        public final ForgeConfigSpec.DoubleValue troll_pillar_follow_range;
        public final ForgeConfigSpec.DoubleValue troll_pillar_knockback_res;
        public final ForgeConfigSpec.DoubleValue poison_emitter_health;
        public final ForgeConfigSpec.DoubleValue poison_emitter_armor;
        public final ForgeConfigSpec.DoubleValue poison_emitter_follow_range;
        public final ForgeConfigSpec.DoubleValue poison_emitter_knockback_res;
        public final ForgeConfigSpec.DoubleValue tornado_health;
        public final ForgeConfigSpec.DoubleValue tornado_follow_range;

        public final ForgeConfigSpec.IntValue remains_decay_time;
        public final ForgeConfigSpec.IntValue max_bodies;
        public final ForgeConfigSpec.DoubleValue remains_health;

        public final ForgeConfigSpec.IntValue troll_pillar_pulse_interval;
        public final ForgeConfigSpec.DoubleValue troll_pillar_curse_radius;
        public final ForgeConfigSpec.IntValue troll_pillar_curse_duration;
        public final ForgeConfigSpec.IntValue troll_pillar_lifetime_ticks;
        public final ForgeConfigSpec.IntValue turret_limit;
        public final ForgeConfigSpec.ConfigValue<Boolean> turret_refill_by_anyone;

        public final ForgeConfigSpec.DoubleValue tornado_armor;
        public final ForgeConfigSpec.DoubleValue tornado_attack_damage;
        public final ForgeConfigSpec.DoubleValue tornado_flying_speed;
        public final ForgeConfigSpec.DoubleValue tornado_movement_speed;
        public final ForgeConfigSpec.DoubleValue tornado_hurricane_radius;
        public final ForgeConfigSpec.IntValue tornado_dizziness_duration;
        public final ForgeConfigSpec.DoubleValue tornado_pull_force;
        public final ForgeConfigSpec.IntValue tornado_lifetime_ticks;

        public final ForgeConfigSpec.DoubleValue poison_emitter_mobile_max_health;
        public final ForgeConfigSpec.DoubleValue poison_emitter_mobile_movement_speed;
        public final ForgeConfigSpec.DoubleValue poison_emitter_radius;
        public final ForgeConfigSpec.IntValue poison_emitter_lifetime_ticks;

        public final ForgeConfigSpec.DoubleValue feather_damage;
        public final ForgeConfigSpec.DoubleValue feather_gravity;

        public Entities(ForgeConfigSpec.Builder builder) {
            builder.push("Entities");
            troll_pillar_health = builder
                    .comment("Max health for Troll Pillars. Default: 40.0")
                    .defineInRange("troll_pillar_health",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_MAX_HEALTH.get(), 1.0, 1000.0);
            troll_pillar_armor = builder
                    .comment("Armor for Troll Pillars. Default: 10.0")
                    .defineInRange("troll_pillar_armor", CreRacesConfig.ENTITY_TROLL_PILLAR_ARMOR.get(), 0.0, 100.0);
            troll_pillar_follow_range = builder
                    .comment("Follow range for Troll Pillars. Default: 16.0")
                    .defineInRange("troll_pillar_follow_range",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_FOLLOW_RANGE.get(), 1.0, 128.0);
            troll_pillar_knockback_res = builder
                    .comment("Knockback resistance for Troll Pillars. Default: 1.0")
                    .defineInRange("troll_pillar_knockback_res",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_KNOCKBACK_RES.get(), 0.0, 1.0);

            poison_emitter_health = builder
                    .comment("Max health for Poison Emitters. Default: 16.0")
                    .defineInRange("poison_emitter_health",
                            CreRacesConfig.ENTITY_POISON_EMITTER_HEALTH.get(), 1.0, 1000.0);
            poison_emitter_armor = builder
                    .comment("Armor for Poison Emitters. Default: 16.0")
                    .defineInRange("poison_emitter_armor",
                            CreRacesConfig.ENTITY_POISON_EMITTER_ARMOR.get(), 0.0, 100.0);
            poison_emitter_follow_range = builder
                    .comment("Follow range for Poison Emitters. Default: 16.0")
                    .defineInRange("poison_emitter_follow_range",
                            CreRacesConfig.ENTITY_POISON_EMITTER_FOLLOW_RANGE.get(), 1.0, 128.0);
            poison_emitter_knockback_res = builder
                    .comment("Knockback resistance for Poison Emitters. Default: 1.0")
                    .defineInRange("poison_emitter_knockback_res",
                            CreRacesConfig.ENTITY_POISON_EMITTER_KNOCKBACK_RES.get(), 0.0, 1.0);

            poison_emitter_radius = builder
                    .comment("Radius (blocks) for Poison Emitters. Default: 5.5")
                    .defineInRange("poison_emitter_radius",
                            CreRacesConfig.ENTITY_POISON_EMITTER_RADIUS.get(), 1.0, 64.0);
            feather_damage = builder
                    .comment("Base damage for Harpy Feathers. Default: 2.0")
                    .defineInRange("feather_damage", CreRacesConfig.ENTITY_FEATHER_DAMAGE.get(), 0.0, 100.0);
            feather_gravity = builder
                    .comment("Gravity scale for Harpy Feathers. Default: 0.05")
                    .defineInRange("feather_gravity", CreRacesConfig.ENTITY_FEATHER_GRAVITY.get(), 0.0, 1.0);
            tornado_health = builder
                    .comment("Health for Tornado entities. Default: 20.0")
                    .defineInRange("tornado_health", CreRacesConfig.ENTITY_TORNADO_HEALTH.get(), 1.0, 10000.0);
            tornado_armor = builder
                    .comment("Armor for Tornado entities. Default: 5.0")
                    .defineInRange("tornado_armor", CreRacesConfig.ENTITY_TORNADO_ARMOR.get(), 0.0, 100.0);
            tornado_attack_damage = builder
                    .comment("Attack damage for Tornado entities. Default: 3.0")
                    .defineInRange("tornado_attack_damage",
                            CreRacesConfig.ENTITY_TORNADO_ATTACK_DAMAGE.get(), 0.0, 100.0);
            tornado_follow_range = builder
                    .comment("Follow range for Tornado entities. Default: 16.0")
                    .defineInRange("tornado_follow_range",
                            CreRacesConfig.ENTITY_TORNADO_FOLLOW_RANGE.get(), 1.0, 128.0);
            builder.pop();

            builder.push("Mechanics");
            troll_pillar_pulse_interval = builder
                    .comment("Interval (ticks) between Troll Pillar pulses. Default: 20")
                    .defineInRange("troll_pillar_pulse_interval",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_PULSE_INTERVAL.get(), 1, 1200);
            troll_pillar_curse_radius = builder
                    .comment("Radius (blocks) for Troll Pillar curse. Default: 5.0")
                    .defineInRange("troll_pillar_curse_radius",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_CURSE_RADIUS.get(), 1.0, 64.0);
            troll_pillar_curse_duration = builder
                    .comment("Duration (ticks) for Troll Pillar curse. Default: 100")
                    .defineInRange("troll_pillar_curse_duration",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_CURSE_DURATION.get(), 1, 1200);
            troll_pillar_lifetime_ticks = builder
                    .comment("Lifetime (ticks) for Troll Pillar entities. Default: 600")
                    .defineInRange("troll_pillar_lifetime_ticks",
                            CreRacesConfig.ENTITY_TROLL_PILLAR_LIFETIME_TICKS.get(), 1, 10000);
            turret_limit = builder
                    .comment("How many turrets one player may have standing at once. Default: 3")
                    .defineInRange("turret_limit", CreRacesConfig.ENTITY_TURRET_LIMIT.get(), 0, 100);
            turret_refill_by_anyone = builder
                    .comment("Let any player load a turret with ammo, not just its owner. Default: true")
                    .define("turret_refill_by_anyone", CreRacesConfig.ENTITY_TURRET_REFILL_BY_ANYONE.get());

            tornado_flying_speed = builder
                    .comment("Flying speed for Tornado entities. Default: 0.1")
                    .defineInRange("tornado_flying_speed", CreRacesConfig.ENTITY_TORNADO_FLYING_SPEED.get(), 0.0, 1.0);
            tornado_movement_speed = builder
                    .comment("Movement speed for Tornado entities. Default: 0.3")
                    .defineInRange("tornado_movement_speed",
                            CreRacesConfig.ENTITY_TORNADO_MOVEMENT_SPEED.get(), 0.0, 1.0);
            tornado_hurricane_radius = builder
                    .comment("Radius (blocks) for Tornado hurricane effect. Default: 2.5")
                    .defineInRange("tornado_hurricane_radius",
                            (double) CreRacesConfig.ENTITY_TORNADO_RADIUS.get(), 1.0, 64.0);
            tornado_dizziness_duration = builder
                    .comment("Duration (ticks) for Tornado dizziness effect. Default: 60")
                    .defineInRange("tornado_dizziness_duration",
                            CreRacesConfig.ENTITY_TORNADO_DIZZINESS_DURATION.get(), 1, 1200);
            tornado_pull_force = builder
                    .comment("Force applied to pull entities towards Tornado. Default: 0.05")
                    .defineInRange("tornado_pull_force", CreRacesConfig.ENTITY_TORNADO_PULL_FORCE.get(), 0.0, 1.0);

            poison_emitter_mobile_max_health = builder
                    .comment("Max health for mobile Poison Emitters. Default: 16.0")
                    .defineInRange("poison_emitter_mobile_max_health",
                            CreRacesConfig.ENTITY_POISON_EMITTER_MOBILE_MAX_HEALTH.get(), 1.0, 1000.0);
            poison_emitter_mobile_movement_speed = builder
                    .comment("Movement speed for mobile Poison Emitters. Default: 0.35")
                    .defineInRange("poison_emitter_mobile_movement_speed",
                            CreRacesConfig.ENTITY_POISON_EMITTER_MOBILE_MOVEMENT_SPEED.get(), 0.0, 1.0);
            poison_emitter_lifetime_ticks = builder
                    .comment("Lifetime (ticks) for Poison Emitters. Default: 2400")
                    .defineInRange("poison_emitter_lifetime_ticks",
                            CreRacesConfig.ENTITY_POISON_EMITTER_LIFETIME_TICKS.get(), 1, 10000);
            tornado_lifetime_ticks = builder
                    .comment("Lifetime (ticks) for Tornado entities. Default: 2400")
                    .defineInRange("tornado_lifetime_ticks",
                            CreRacesConfig.ENTITY_TORNADO_LIFETIME_TICKS.get(), 1, 10000);
            builder.pop();

            builder.push("Specialized");
            remains_decay_time = builder
                    .comment("Time in ticks before remains decay. Default: 1200")
                    .defineInRange("remains_decay_time", CreRacesConfig.REMAINS_DECAY_TIME.get(), 0, 100000);
            remains_health = builder
                    .comment("Max health for remains entities. Default: 10.0")
                    .defineInRange("remains_health", CreRacesConfig.REMAINS_HEALTH.get(), 1.0, 1000.0);
            max_bodies = builder
                    .comment("Most bodies a player can split off at once, such as a Slime's. A race can set a lower",
                            "limit. Default: 15")
                    .defineInRange("max_bodies", CreRacesConfig.MAX_BODIES.get(), 0, 64);
            builder.pop();
        }
    }

    /** What generates in the world, in creraces-worldgen.toml. */
    public static class Worldgen {

        public final ForgeConfigSpec.ConfigValue<Integer> fairy_realm_border_size;
        public final ForgeConfigSpec.ConfigValue<Boolean> veilwood_forest_enabled;
        public final ForgeConfigSpec.ConfigValue<Boolean> essence_vortex_worldgen_enabled;

        public Worldgen(ForgeConfigSpec.Builder builder) {
            builder.push("FairyRealm");
            fairy_realm_border_size = builder
                    .comment("World border diameter for the fairy_realm dimension. Default: 1000")
                    .defineInRange("fairy_realm_border_size",
                            CreRacesConfig.FAIRY_REALM_BORDER_SIZE.get(), 100, 60000000);
            builder.pop();

            builder.push("Biomes");
            veilwood_forest_enabled = builder
                    .comment("Enable Veilwood Forest overworld biome generation. Requires TerraBlender. Default: true")
                    .define("veilwood_forest_enabled", CreRacesConfig.VEILWOOD_FOREST_ENABLED.get());
            builder.pop();

            builder.push("Features");
            essence_vortex_worldgen_enabled = builder
                    .comment("Allow essence vortex structures to generate in the world. Default: true")
                    .define("essence_vortex_worldgen_enabled", CreRacesConfig.ESSENCE_VORTEX_WORLDGEN_ENABLED.get());
            builder.pop();
        }
    }

    public static void saveClientHudConfig() {
        CLIENT.hud_anchor_x.set(CreRacesConfig.HUD_ANCHOR_X.get());
        CLIENT.hud_anchor_y.set(CreRacesConfig.HUD_ANCHOR_Y.get());
        CLIENT.hud_portrait_x.set(CreRacesConfig.HUD_PORTRAIT_X.get());
        CLIENT.hud_portrait_y.set(CreRacesConfig.HUD_PORTRAIT_Y.get());
        CLIENT.hud_abilities_x.set(CreRacesConfig.HUD_ABILITIES_X.get());
        CLIENT.hud_abilities_y.set(CreRacesConfig.HUD_ABILITIES_Y.get());
        CLIENT.hud_bars_x.set(CreRacesConfig.HUD_BARS_X.get());
        CLIENT.hud_bars_y.set(CreRacesConfig.HUD_BARS_Y.get());
        CLIENT.bar_label_mode.set(CreRacesConfig.BAR_LABEL_MODE.get());
        CLIENT.bar_show_seconds.set(CreRacesConfig.BAR_SHOW_SECONDS.get());
        CLIENT.hud_bars_grow_up.set(CreRacesConfig.HUD_BARS_GROW_UP.get());
        CLIENT.hud_abilities_vertical.set(CreRacesConfig.HUD_ABILITIES_VERTICAL.get());
        CLIENT.hud_slot_label_side.set(CreRacesConfig.HUD_SLOT_LABEL_SIDE.get());
        CLIENT.hud_scale.set(CreRacesConfig.HUD_SCALE.get());
        CLIENT_SPEC.save();
    }

    /** Makes CreRacesConfig use the loaded values. */
    public static void apply(Object spec) {
        if (spec == COMMON_SPEC) {
            CreRacesConfig.WIKI_BASE_URL = () -> COMMON.wiki_base_url.get();
            CreRacesConfig.WIKI_API_BASE = () -> COMMON.wiki_api_base.get();
            CreRacesConfig.WIKI_PAGE_PATH = () -> COMMON.wiki_page_path.get();
            CreRacesConfig.WIKI_ABILITY_NAMESPACE = () -> COMMON.wiki_ability_namespace.get();
            CreRacesConfig.DISABLE_REMOTE_DOCS = () -> COMMON.disable_remote_docs.get();
            CreRacesConfig.DOC_FETCH_TIMEOUT_SECONDS = () -> COMMON.doc_fetch_timeout_seconds.get();
            CreRacesConfig.DOC_CACHE_DIR = () -> COMMON.doc_cache_dir.get();
            CreRacesConfig.DOC_CACHE_FILENAME = () -> COMMON.doc_cache_filename.get();
            CreRacesConfig.DEVELOPER_RESOURCE_PATH = () -> COMMON.developer_resource_path.get();

            CreRacesConfig.FORCED_SELECTION = () -> COMMON.forced_selection.get();
            CreRacesConfig.ABILITY_HASTE_CAP = () -> COMMON.ability_haste_cap.get();
            CreRacesConfig.RACIAL_AD_MULTIPLIER = () -> COMMON.racial_ad_multiplier.get();
            CreRacesConfig.RESOURCE_DECAY_GRACE_PERIOD = () -> COMMON.resource_decay_grace_period.get();
            CreRacesConfig.BREAK_BLOCKS_MAX_RADIUS = () -> COMMON.break_blocks_max_radius.get();
            CreRacesConfig.REMOVE_BLOCK_HARDNESS_LIMIT = () -> COMMON.remove_block_hardness_limit.get();
            CreRacesConfig.AOE_MAX_RADIUS = () -> COMMON.aoe_max_radius.get();
            CreRacesConfig.BEAM_MAX_LENGTH = () -> COMMON.beam_max_length.get();
            CreRacesConfig.CUSTOMIZATION_VALUE_MAX_LENGTH = () -> COMMON.customization_value_max_length.get();
            CreRacesConfig.DELAY_ACTION_MAX_TICKS = () -> COMMON.delay_action_max_ticks.get();
            CreRacesConfig.ENTITY_DATA_KEY_MAX_LENGTH = () -> COMMON.entity_data_key_max_length.get();
            CreRacesConfig.GIVE_ITEM_MAX_COUNT = () -> COMMON.give_item_max_count.get();
            CreRacesConfig.MASS_SUMMON_MAX_COUNT = () -> COMMON.mass_summon_max_count.get();
            CreRacesConfig.NETWORK_TEAM_NAME_MAX_LEN = () -> COMMON.network_team_name_max_len.get();
            CreRacesConfig.TEAM_MAX_SIZE = () -> COMMON.team_max_size.get();
            CreRacesConfig.DOUBLE_JUMP_COOLDOWN_TICKS = () -> COMMON.double_jump_cooldown_ticks.get();
            CreRacesConfig.MAX_RAT_TUNNELS = () -> COMMON.max_rat_tunnels.get();

            CreRacesConfig.MINI_BUILD_ENABLED = () -> COMMON.mini_build_enabled.get();
            CreRacesConfig.MINI_PLACE_BLACKLIST = () -> (List<String>) (List<?>) COMMON.mini_place_blacklist.get();
            CreRacesConfig.RACE_SOCIAL_DEFENSE_RANGE = () -> COMMON.social_defense_range.get();
            CreRacesConfig.MINI_BLOCK_LIGHT_PER_TORCH = () -> COMMON.mini_block_light_per_torch.get();
            CreRacesConfig.MINI_BLOCK_MAX_LIGHT = () -> COMMON.mini_block_max_light.get();
            CreRacesConfig.MINI_LIGHT_STRENGTH = () -> COMMON.mini_light_strength.get();
            CreRacesConfig.MINI_LIGHT = () -> COMMON.mini_light.get();
            CreRacesConfig.MINI_BUILD_REQUIRES_LEARNED = () -> COMMON.mini_build_requires_learned.get();
            CreRacesConfig.MINI_CRAFTING_DISTANCE_SQR = () -> COMMON.mini_crafting_distance_sqr.get();
            CreRacesConfig.MINI_PLACEMENT_SPAM_THRESHOLD_MS = () -> COMMON.mini_placement_spam_threshold_ms.get();
            CreRacesConfig.MINI_BLOCK_WATER_RESISTANT = () -> COMMON.mini_block_water_resistant.get();
            CreRacesConfig.MINI_BREAK_DROPS_ITEMS = () -> COMMON.mini_break_drops_items.get();
            CreRacesConfig.MINI_RESPECT_HARDNESS = () -> COMMON.mini_respect_hardness.get();
            CreRacesConfig.MINI_TIMED_MINING = () -> COMMON.mini_timed_mining.get();
            CreRacesConfig.MINI_MINING_TIME_MULTIPLIER = () -> COMMON.mini_mining_time_multiplier.get();
            CreRacesConfig.MINI_TOOL_WEAR = () -> COMMON.mini_tool_wear.get();
            CreRacesConfig.MINI_SILK_TOUCH = () -> COMMON.mini_silk_touch.get();
            CreRacesConfig.MINI_BUILD_DIMENSION_BLACKLIST = () ->
                    (List<String>) (List<?>) COMMON.mini_build_dimension_blacklist
                    .get();

            CreRacesConfig.LARGE_BUILD_ENABLED = () -> COMMON.large_build_enabled.get();
            CreRacesConfig.LARGE_BUILD_REQUIRES_LEARNED = () -> COMMON.large_build_requires_learned.get();
            CreRacesConfig.LARGE_PLACE_BLACKLIST = () -> (List<String>) (List<?>) COMMON.large_place_blacklist.get();
            CreRacesConfig.LARGE_BUILD_DIMENSION_BLACKLIST =
                    () -> (List<String>) (List<?>) COMMON.large_build_dimension_blacklist.get();
            CreRacesConfig.LARGE_RESPECT_HARDNESS = () -> COMMON.large_respect_hardness.get();
            CreRacesConfig.LARGE_TIMED_MINING = () -> COMMON.large_timed_mining.get();
            CreRacesConfig.LARGE_MINING_TIME_MULTIPLIER = () -> COMMON.large_mining_time_multiplier.get();
            CreRacesConfig.LARGE_TOOL_WEAR = () -> COMMON.large_tool_wear.get();
            CreRacesConfig.LARGE_SILK_TOUCH = () -> COMMON.large_silk_touch.get();
            CreRacesConfig.LARGE_LIGHT_STRENGTH = () -> COMMON.large_light_strength.get();

            CreRacesConfig.TERRITORY_DEFAULT_CLAIM_RADIUS = () -> COMMON.territory_default_claim_radius.get();
            CreRacesConfig.TERRITORY_MAX_NODES_PER_PLAYER = () -> COMMON.territory_max_nodes_per_player.get();
            CreRacesConfig.TERRITORY_INTER_RACE_BLOCKING = () -> COMMON.territory_inter_race_blocking.get();
            CreRacesConfig.TERRITORY_MAP_CLAIM_MAX_DISTANCE = () -> COMMON.territory_map_claim_max_distance.get();
            CreRacesConfig.TERRITORY_CLAIM_COST_PER_CHUNK = () -> COMMON.territory_claim_cost_per_chunk.get();
            CreRacesConfig.TERRITORY_ENTRY_MESSAGES = () -> COMMON.territory_entry_messages.get();

            CreRacesConfig.TEAM_REQUIRE_SAME_RACE = () -> COMMON.team_require_same_race.get();

            CreRacesConfig.ESSENCE_VORTEX_CONVERSION_ENABLED = () -> COMMON.essence_vortex_conversion_enabled.get();
            CreRacesConfig.KEEP_QUEST_ITEMS = () -> COMMON.keep_quest_items.get();
            CreRacesConfig.SALVAGING_ENABLED = () -> COMMON.salvaging_enabled.get();
            CreRacesConfig.SALVAGE_BLACKLIST = () -> (List<String>) (List<?>) COMMON.salvage_blacklist.get();
            CreRacesConfig.SALVAGE_RETURN_PERCENT = () -> COMMON.salvage_return_percent.get();
            CreRacesConfig.SPELL_LEVELING_ENABLED = () -> COMMON.spell_leveling_enabled.get();
            CreRacesConfig.SPELL_MAX_LEVEL = () -> COMMON.spell_max_level.get();
            CreRacesConfig.SPELL_PRESTIGE_INTERVAL = () -> COMMON.spell_prestige_interval.get();
            CreRacesConfig.SPELL_MAX_COMPONENTS = () -> COMMON.spell_max_components.get();
            CreRacesConfig.SPELL_XP_BASE = () -> COMMON.spell_xp_base.get();
            CreRacesConfig.SPELL_XP_GROWTH = () -> COMMON.spell_xp_growth.get();
            CreRacesConfig.SPELL_XP_PER_MANA = () -> COMMON.spell_xp_per_mana.get();
            CreRacesConfig.SPELL_MAX_KNOWN = () -> COMMON.spell_max_known.get();
            CreRacesConfig.SPELL_INCANTATION_RANGE = () -> COMMON.spell_incantation_range.get();
            CreRacesConfig.SPELL_MAX_PARTICLES = () -> COMMON.spell_max_particles.get();
            CreRacesConfig.SPELL_MAX_SOUNDS = () -> COMMON.spell_max_sounds.get();
            CreRacesConfig.UNSTABLE_CHALK = () -> COMMON.unstable_chalk.get();
            CreRacesConfig.SPELL_POOL_START_AREA = () -> COMMON.spell_pool_start_area.get();
            CreRacesConfig.SPELL_POOL_START_STRENGTH = () -> COMMON.spell_pool_start_strength.get();
            CreRacesConfig.SPELL_POOL_START_DURATION = () -> COMMON.spell_pool_start_duration.get();
            CreRacesConfig.SPELL_POOL_START_TIME = () -> COMMON.spell_pool_start_time.get();
            CreRacesConfig.SPELL_POOL_START_MANA = () -> COMMON.spell_pool_start_mana.get();
            CreRacesConfig.SPELL_POOL_START_ORIGIN = () -> COMMON.spell_pool_start_origin.get();
            CreRacesConfig.SPELL_POOL_MAX_AREA = () -> COMMON.spell_pool_max_area.get();
            CreRacesConfig.SPELL_POOL_MAX_STRENGTH = () -> COMMON.spell_pool_max_strength.get();
            CreRacesConfig.SPELL_POOL_MAX_DURATION = () -> COMMON.spell_pool_max_duration.get();
            CreRacesConfig.SPELL_POOL_MAX_TIME = () -> COMMON.spell_pool_max_time.get();
            CreRacesConfig.SPELL_POOL_MAX_MANA = () -> COMMON.spell_pool_max_mana.get();
            CreRacesConfig.SPELL_POOL_MAX_ORIGIN = () -> COMMON.spell_pool_max_origin.get();
            CreRacesConfig.FAITH_AGE_MULTIPLIER = () -> COMMON.faith_age_multiplier.get();
            CreRacesConfig.FAITH_DAILY_DECAY = () -> COMMON.faith_daily_decay.get();
            CreRacesConfig.FAITH_DEATH_LOSS = () -> COMMON.faith_death_loss.get();
            CreRacesConfig.FAITH_SHRINE_RADIUS = () -> COMMON.faith_shrine_radius.get();
            CreRacesConfig.FAITH_SHRINE_SPACING = () -> COMMON.faith_shrine_spacing.get();
            CreRacesConfig.FAITH_BELIEVERS_PER_SHRINE = () -> COMMON.faith_believers_per_shrine.get();
            CreRacesConfig.FAITH_PRAYER_DIME_CHANCE = () -> COMMON.faith_prayer_dime_chance.get();
            CreRacesConfig.FAITH_CONVERSION_CHANCE = () -> COMMON.faith_conversion_chance.get();
            CreRacesConfig.FAITH_CONVERSION_REPUTATION_FACTOR = () -> COMMON.faith_conversion_reputation_factor.get();
            CreRacesConfig.FAITH_SPREAD_CHANCE = () -> COMMON.faith_spread_chance.get();
            CreRacesConfig.FAITH_SPREAD_MIN_CONDITIONS = () -> COMMON.faith_spread_min_conditions.get();
            CreRacesConfig.FAITH_INHERIT_CHANCE = () -> COMMON.faith_inherit_chance.get();
            CreRacesConfig.FAITH_OPINION_FACTOR = () -> COMMON.faith_opinion_factor.get();
            CreRacesConfig.FAITH_OPINION_RANGE = () -> COMMON.faith_opinion_range.get();
            CreRacesConfig.FAITH_RENOUNCE_OPINION = () -> COMMON.faith_renounce_opinion.get();
            CreRacesConfig.FAITH_CROWDING_LIMIT = () -> COMMON.faith_crowding_limit.get();
            CreRacesConfig.FAITH_DEFAULT_CONDITIONS = () -> COMMON.faith_default_conditions.get();
            CreRacesConfig.FAITH_DONATION_DEVOTION = () -> COMMON.faith_donation_devotion.get();
            CreRacesConfig.FAITH_DONATION_DAILY_LIMIT = () -> COMMON.faith_donation_daily_limit.get();
            CreRacesConfig.FAITH_VISITOR_PRAYER_DEVOTION = () -> COMMON.faith_visitor_prayer_devotion.get();
            CreRacesConfig.FAITH_BLESSING_EFFECTS = () -> (List<String>) (List<?>) COMMON.faith_blessing_effects.get();
            CreRacesConfig.FAITH_BLESSING_PENNY_SECONDS = () -> COMMON.faith_blessing_penny_seconds.get();
            CreRacesConfig.FAITH_BLESSING_DIME_SECONDS = () -> COMMON.faith_blessing_dime_seconds.get();
            CreRacesConfig.FAITH_BLESSING_DIME_AMPLIFIER = () -> COMMON.faith_blessing_dime_amplifier.get();
            CreRacesConfig.FAITH_RANK_INACTIVE_DAYS = () -> COMMON.faith_rank_inactive_days.get();
            CreRacesConfig.FAITH_MAIDEN_DECAY_REDUCTION = () -> COMMON.faith_maiden_decay_reduction.get();
            CreRacesConfig.FAITH_MAIDEN_PRAYER_BONUS = () -> COMMON.faith_maiden_prayer_bonus.get();
            CreRacesConfig.FAITH_MAIDEN_RADIUS_BONUS = () -> COMMON.faith_maiden_radius_bonus.get();
            CreRacesConfig.FAITH_MAIDEN_CONVERSIONS = () -> COMMON.faith_maiden_conversions.get();
            CreRacesConfig.FAITH_PLAYER_MAIDEN_DAYS_PER_LEVEL =
                    () -> COMMON.faith_player_maiden_days_per_level.get();
            CreRacesConfig.COIN_DROP_ENABLED = () -> COMMON.coin_drop_enabled.get();
            CreRacesConfig.POSSESSION_ENABLED = () -> COMMON.possession_enabled.get();
            CreRacesConfig.POSSESS_PLAYERS = () -> COMMON.possess_players.get();
            CreRacesConfig.RITUAL_ENABLED = () -> COMMON.ritual_enabled.get();
            CreRacesConfig.SAG_WINGS = () -> COMMON.sag_wings.get();
            CreRacesConfig.GSTATE_ENABLED = () -> COMMON.gstate_enabled.get();
            CreRacesConfig.ORIGINS_BRIDGE_ENABLED = () -> COMMON.origins_bridge_enabled.get();
            CreRacesConfig.ORIGINS_BUILTINS_ALWAYS_SHOWN = () -> COMMON.origins_builtins_always_shown.get();
            CreRacesConfig.BUILTIN_RACES_ENABLED = () -> COMMON.builtin_races_enabled.get();
            CreRacesConfig.DISABLED_RACES = () -> (List<String>) (List<?>) COMMON.disabled_races.get();

            CreRacesConfig.FAIRY_SOURCE_PICKUP_ENABLED = () -> COMMON.fairy_source_pickup_enabled.get();
            CreRacesConfig.FAIRY_SOURCE_CONVERSION_ENABLED = () -> COMMON.fairy_source_conversion_enabled.get();

            CreRacesConfig.POCKET_DIM_SPACING = () -> COMMON.pocket_dim_spacing.get();
            CreRacesConfig.POCKET_DIM_Y = () -> COMMON.pocket_dim_y.get();
            CreRacesConfig.POCKET_INVITE_MAX = () -> COMMON.pocket_invite_max.get();
            CreRacesConfig.POCKET_BOUNDARY = () -> COMMON.pocket_boundary.get();

            CreRacesConfig.ACTION_DEFAULT_POCKET_DIM = () -> COMMON.action_default_pocket_dim.get();

            CreRacesConfig.RACE_ADDONS_ENABLED = () -> COMMON.race_addons_enabled.get();
            CreRacesConfig.MIRROR_LOCKED_COLOR_RACES = () -> (List<String>) (List<?>) COMMON.mirror_locked_color_races
                    .get();
            CreRacesConfig.MAX_SOUL = () -> COMMON.max_soul.get();

            CreRacesConfig.PASSIVE_EXECUTION_INTERVAL = () -> COMMON.passive_execution_interval.get();
            CreRacesConfig.SUNLIGHT_BURN_SECONDS = () -> COMMON.sunlight_burn_seconds.get();
            CreRacesConfig.PASSIVE_DEFAULT_MAX_FOOD = () -> COMMON.passive_default_max_food.get();
            CreRacesConfig.PASSIVE_DEFAULT_MAX_SATURATION = () -> COMMON.passive_default_max_saturation.get();

            CreRacesConfig.RAT_VENOM_SCALING = () -> COMMON.rat_venom_scaling.get();
            CreRacesConfig.BOILING_SCALING = () -> COMMON.boiling_scaling.get();
            CreRacesConfig.BLEEDING_SCALING = () -> COMMON.bleeding_scaling.get();
            CreRacesConfig.MANA_POTION_SHARE = () -> COMMON.mana_potion_share.get();
            CreRacesConfig.ENERGY_POTION_SHARE = () -> COMMON.energy_potion_share.get();

            CreRacesConfig.DEFAULT_MAX_MANA = () -> COMMON.default_max_mana.get();
            CreRacesConfig.DEFAULT_MAX_ENERGY = () -> COMMON.default_max_energy.get();
            CreRacesConfig.DEFAULT_MAX_RAGE = () -> COMMON.default_max_rage.get();
            CreRacesConfig.DEFAULT_MAX_GRIT = () -> COMMON.default_max_grit.get();
        }

        if (spec == CLIENT_SPEC) {
            CreRacesConfig.VISUAL_SYNC_DISTANCE = () -> CLIENT.visual_sync_distance.get();
            CreRacesConfig.MINI_FACE_SHADING = () -> CLIENT.mini_face_shading.get();
            CreRacesConfig.MINI_CORNER_SHADING = () -> CLIENT.mini_corner_shading.get();
            CreRacesConfig.LARGE_FACE_SHADING = () -> CLIENT.large_face_shading.get();
            CreRacesConfig.LARGE_CORNER_SHADING = () -> CLIENT.large_corner_shading.get();
            CreRacesConfig.RACE_OVERLAYS_ENABLED = () -> CLIENT.race_overlays_enabled.get();
            CreRacesConfig.HUD_ANCHOR_X = () -> CLIENT.hud_anchor_x.get();
            CreRacesConfig.HUD_ANCHOR_Y = () -> CLIENT.hud_anchor_y.get();
            CreRacesConfig.HUD_PORTRAIT_X = () -> CLIENT.hud_portrait_x.get();
            CreRacesConfig.HUD_PORTRAIT_Y = () -> CLIENT.hud_portrait_y.get();
            CreRacesConfig.HUD_ABILITIES_X = () -> CLIENT.hud_abilities_x.get();
            CreRacesConfig.HUD_ABILITIES_Y = () -> CLIENT.hud_abilities_y.get();
            CreRacesConfig.HUD_BARS_X = () -> CLIENT.hud_bars_x.get();
            CreRacesConfig.HUD_BARS_Y = () -> CLIENT.hud_bars_y.get();
            CreRacesConfig.BAR_LABEL_MODE = () -> CLIENT.bar_label_mode.get();
            CreRacesConfig.BAR_SHOW_SECONDS = () -> CLIENT.bar_show_seconds.get();
            CreRacesConfig.HUD_BARS_GROW_UP = () -> CLIENT.hud_bars_grow_up.get();
            CreRacesConfig.HUD_ABILITIES_VERTICAL = () -> CLIENT.hud_abilities_vertical.get();
            CreRacesConfig.HUD_SLOT_LABEL_SIDE = () -> CLIENT.hud_slot_label_side.get();
            CreRacesConfig.HUD_SCALE = () -> CLIENT.hud_scale.get();
            CreRacesConfig.HUD_CONFIG_SAVE = CreRacesConfigSpec::saveClientHudConfig;
        }

        if (spec == ENTITIES_SPEC) {
            CreRacesConfig.REMAINS_HEALTH = () -> ENTITIES.remains_health.get();

            CreRacesConfig.ENTITY_TROLL_PILLAR_MAX_HEALTH = () -> ENTITIES.troll_pillar_health.get();
            CreRacesConfig.ENTITY_TROLL_PILLAR_ARMOR = () -> ENTITIES.troll_pillar_armor.get();
            CreRacesConfig.ENTITY_TROLL_PILLAR_FOLLOW_RANGE = () -> ENTITIES.troll_pillar_follow_range.get();
            CreRacesConfig.ENTITY_TROLL_PILLAR_KNOCKBACK_RES = () -> ENTITIES.troll_pillar_knockback_res.get();

            CreRacesConfig.ENTITY_POISON_EMITTER_HEALTH = () -> ENTITIES.poison_emitter_health.get();
            CreRacesConfig.ENTITY_POISON_EMITTER_ARMOR = () -> ENTITIES.poison_emitter_armor.get();
            CreRacesConfig.ENTITY_POISON_EMITTER_FOLLOW_RANGE = () -> ENTITIES.poison_emitter_follow_range.get();
            CreRacesConfig.ENTITY_POISON_EMITTER_KNOCKBACK_RES = () -> ENTITIES.poison_emitter_knockback_res.get();

            CreRacesConfig.ENTITY_FEATHER_DAMAGE = () -> ENTITIES.feather_damage.get();
            CreRacesConfig.ENTITY_TORNADO_HEALTH = () -> ENTITIES.tornado_health.get();
            CreRacesConfig.ENTITY_TORNADO_ARMOR = () -> ENTITIES.tornado_armor.get();
            CreRacesConfig.ENTITY_TORNADO_ATTACK_DAMAGE = () -> ENTITIES.tornado_attack_damage.get();
            CreRacesConfig.ENTITY_TORNADO_FOLLOW_RANGE = () -> ENTITIES.tornado_follow_range.get();

            CreRacesConfig.ENTITY_TROLL_PILLAR_PULSE_INTERVAL = () -> ENTITIES.troll_pillar_pulse_interval.get();
            CreRacesConfig.ENTITY_TROLL_PILLAR_CURSE_RADIUS = () -> ENTITIES.troll_pillar_curse_radius.get();
            CreRacesConfig.ENTITY_TROLL_PILLAR_CURSE_DURATION = () -> ENTITIES.troll_pillar_curse_duration.get();
            CreRacesConfig.ENTITY_TROLL_PILLAR_LIFETIME_TICKS = () -> ENTITIES.troll_pillar_lifetime_ticks.get();
            CreRacesConfig.ENTITY_TURRET_LIMIT = () -> ENTITIES.turret_limit.get();
            CreRacesConfig.ENTITY_TURRET_REFILL_BY_ANYONE = () -> ENTITIES.turret_refill_by_anyone.get();

            CreRacesConfig.ENTITY_TORNADO_FLYING_SPEED = () -> ENTITIES.tornado_flying_speed.get();
            CreRacesConfig.ENTITY_TORNADO_MOVEMENT_SPEED = () -> ENTITIES.tornado_movement_speed.get();
            CreRacesConfig.ENTITY_TORNADO_RADIUS = () -> (float) (double) ENTITIES.tornado_hurricane_radius.get();
            CreRacesConfig.ENTITY_TORNADO_DIZZINESS_DURATION = () -> ENTITIES.tornado_dizziness_duration.get();
            CreRacesConfig.ENTITY_TORNADO_PULL_FORCE = () -> ENTITIES.tornado_pull_force.get();

            CreRacesConfig.ENTITY_POISON_EMITTER_MOBILE_MAX_HEALTH = () -> ENTITIES.poison_emitter_mobile_max_health
                    .get();
            CreRacesConfig.ENTITY_POISON_EMITTER_MOBILE_MOVEMENT_SPEED = () ->
                    ENTITIES.poison_emitter_mobile_movement_speed
                    .get();
            CreRacesConfig.ENTITY_POISON_EMITTER_LIFETIME_TICKS = () -> ENTITIES.poison_emitter_lifetime_ticks
                    .get();
            CreRacesConfig.ENTITY_POISON_EMITTER_RADIUS = () -> ENTITIES.poison_emitter_radius.get();
            CreRacesConfig.ENTITY_TORNADO_LIFETIME_TICKS = () -> ENTITIES.tornado_lifetime_ticks.get();

            CreRacesConfig.ENTITY_FEATHER_GRAVITY = () -> ENTITIES.feather_gravity.get();

            CreRacesConfig.REMAINS_DECAY_TIME = () -> ENTITIES.remains_decay_time.get();
            CreRacesConfig.MAX_BODIES = () -> ENTITIES.max_bodies.get();
        }

        if (spec == WORLDGEN_SPEC) {
            CreRacesConfig.FAIRY_REALM_BORDER_SIZE = () -> WORLDGEN.fairy_realm_border_size.get();
            CreRacesConfig.VEILWOOD_FOREST_ENABLED = () -> WORLDGEN.veilwood_forest_enabled.get();
            CreRacesConfig.ESSENCE_VORTEX_WORLDGEN_ENABLED = () -> WORLDGEN.essence_vortex_worldgen_enabled.get();
        }
    }
}
