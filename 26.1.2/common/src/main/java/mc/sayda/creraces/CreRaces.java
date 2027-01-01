package mc.sayda.creraces;

import com.mojang.logging.LogUtils;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.platform.Platform;
import dev.architectury.registry.ReloadListenerRegistry;
import mc.sayda.creraces.ability.AbilityManager;
import mc.sayda.creraces.ability.HexRecipeManager;
import mc.sayda.creraces.block.EssenceCauldronDispensing;
import mc.sayda.creraces.block.RootBlock;
import mc.sayda.creraces.block.ToriiGateInteractions;
import mc.sayda.creraces.block.scaled.SlotLight;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.commands.CreracesCommand;
import mc.sayda.creraces.compat.origins.OriginsBridge;
import mc.sayda.creraces.compat.origins.OriginsItemPowers;
import mc.sayda.creraces.effect.PaceCompensation;
import mc.sayda.creraces.effect.SizeShiftScale;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.engine.PossessionReach;
import mc.sayda.creraces.engine.SpiritRealmBarrier;
import mc.sayda.creraces.engine.SpiritSpawningHandler;
import mc.sayda.creraces.engine.TemplateManager;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.WorldState;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.global.GlobalManager;
import mc.sayda.creraces.mixin.AxeItemAccessor;
import mc.sayda.creraces.mixin.BlockEntityTypeAccessor;
import mc.sayda.creraces.mixin.FireBlockAccessor;
import mc.sayda.creraces.mixin.PoiTypesAccessor;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.power.ItemPowerManager;
import mc.sayda.creraces.quest.QuestManager;
import mc.sayda.creraces.race.RaceManager;
import mc.sayda.creraces.race.ShoulderRiding;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModDataComponents;
import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.registry.ModFeatures;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.registry.ModParticles;
import mc.sayda.creraces.registry.ModPoiTypes;
import mc.sayda.creraces.registry.ModPotions;
import mc.sayda.creraces.registry.ModRecipes;
import mc.sayda.creraces.registry.ModSounds;
import mc.sayda.creraces.registry.ModTabs;
import mc.sayda.creraces.registry.ModTriggers;
import mc.sayda.creraces.registry.ModVillagerProfessions;
import mc.sayda.creraces.registry.ModWoodTypes;
import mc.sayda.creraces.shop.ShopManager;
import mc.sayda.creraces.spellcraft.GestureTrail;
import mc.sayda.creraces.spellcraft.SpellLoot;
import mc.sayda.creraces.spellcraft.SpellTriggers;
import mc.sayda.creraces.spellcraft.SpellcraftingManager;
import mc.sayda.creraces.util.DataErrors;
import mc.sayda.creraces.util.DocCache;
import mc.sayda.creraces.worldgen.ModWorldgen;
import mc.sayda.creraces.worldgen.VortexBlacklist;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CreRaces {
    public static final String MODID = "creraces";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static Identifier lastDataListener;

    /** An id in this mod's namespace. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    public static void init() {
        LOGGER.info("CreRaces is loading...");

        DocCache.init(Platform.getConfigFolder());

        DataErrors.init();
        // DataErrors counts what the listeners between LOAD_START and LOAD_END log.
        registerDataListener("data_errors_start", DataErrors.LOAD_START);
        // Before the ability and race managers, which take in what it translates.
        registerDataListener("origins_bridge", new OriginsBridge());
        registerDataListener("abilities", new AbilityManager());
        registerDataListener("vortex_blacklist", new VortexBlacklist());
        registerDataListener("races", new RaceManager());
        registerDataListener("item_powers", new ItemPowerManager());
        registerDataListener("quests", new QuestManager());
        registerDataListener("shops", new ShopManager());
        registerDataListener("research_recipes", new HexRecipeManager());
        registerDataListener("globals", new GlobalManager());
        registerDataListener("templates", new TemplateManager());
        registerDataListener("spellcrafting", new SpellcraftingManager());
        registerDataListener("data_errors_end", DataErrors.LOAD_END);

        BoundaryHandler.init();

        ActionRegistry.init();
        ConditionRegistry.init();
        TraitRegistry.init();

        ShoulderRiding.register();
        IncidentResolver.init();
        SpiritSpawningHandler.init();
        ToriiGateInteractions.register();
        SpellTriggers.register();
        GestureTrail.register();
        WorldState.register();
        // Before the realm barrier, for the possessing spirit's own attacks.
        Possession.register();
        SpiritRealmBarrier.register();
        SpellLoot.register();
        // Clients light their own slots, from CreRacesClient.
        TickEvent.SERVER_LEVEL_POST.register(SlotLight::tick);

        BlockEvent.BREAK.register((level, pos, state, player, xp) -> {
            if (state.getBlock() instanceof RootBlock) {
                if (player != null && !player.isCreative() && !RootBlock.isOwner(player, pos)) {
                    return EventResult.interruptFalse();
                }
            }

            // Mini build mode removes single slots through MiniRemovePacket instead.
            if (state.is(ModBlocks.MINI_BLOCK.get()) && player != null) {
                boolean isMiniBuild = DataUtils.getVariables(player)
                        .map(IPlayerVariables::isMiniBuild)
                        .orElse(false);
                if (isMiniBuild || !player.isShiftKeyDown()) {
                    return EventResult.interruptFalse();
                }
            }
            return EventResult.pass();
        });

        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) ->
                CreracesCommand.register(dispatcher));

        ModWoodTypes.init();

        ModWorldgen.registerCodecs();
        ModDataComponents.register();
        OriginsItemPowers.register();
        ModAttributes.init();
        ModGameRules.register();
        ModMobEffects.register();
        ModPotions.register();
        ModTriggers.register();
        if (Platform.isModLoaded("pehkui")) {
            SizeShiftScale.register();
            PaceCompensation.register();
            PossessionReach.register();
        }
        ModEntities.register();
        ModParticles.register();

        // Fluids must be registered before blocks due to fluid states in block registration
        ModFluids.register();
        ModBlocks.register();
        ModSounds.register();
        ModItems.register();
        ModRecipes.register();
        ModTabs.register();
        ModMenuTypes.register();
        ModFeatures.register();
        ModPoiTypes.register();
        ModVillagerProfessions.register();

        LifecycleEvent.SETUP.register(() -> {
            registerStrippables();
            extendSignBlockEntities();

            // Not in ModEntities.register(): FLOATING_MOTE isn't registered yet during mod construction.
            ModEntities.registerSpawnPlacements();

            registerJobSitePoiStates();
            registerCompostables();
            registerFlammables();

            // Wraps the bucket and bottle behaviours vanilla registered at bootstrap.
            EssenceCauldronDispensing.register();
        });

        LOGGER.info("CreRaces initialized (Common).");
    }

    /** Registers a data reload listener that runs after the one registered before it. */
    private static void registerDataListener(String name, PreparableReloadListener listener) {
        Identifier listenerId = id(name);
        List<Identifier> runsAfter = lastDataListener == null ? List.of() : List.of(lastDataListener);
        ReloadListenerRegistry.register(PackType.SERVER_DATA, listener, listenerId, runsAfter);
        lastDataListener = listenerId;
    }

    /** Axe stripping for our logs. Uses a mixin accessor because NeoForge rejects the widened field outside dev. */
    private static void registerStrippables() {
        Map<Block, Block> strippables = new HashMap<>(AxeItemAccessor.creraces$getStrippables());
        strippables.put(ModBlocks.DRYAD_LOG.get(), ModBlocks.STRIPPED_DRYAD_LOG.get());
        strippables.put(ModBlocks.DRYAD_WOOD.get(), ModBlocks.STRIPPED_DRYAD_WOOD.get());
        strippables.put(ModBlocks.VEIL_WILLOW_LOG.get(), ModBlocks.STRIPPED_VEIL_WILLOW_LOG.get());
        strippables.put(ModBlocks.VEIL_WILLOW_WOOD.get(), ModBlocks.STRIPPED_VEIL_WILLOW_WOOD.get());
        // Stays a mutable map for the other mods that add their logs to it.
        AxeItemAccessor.creraces$setStrippables(strippables);
    }

    /** Lets our sign blocks use the vanilla sign block entities. Without this they are invisible. */
    private static void extendSignBlockEntities() {
        addValidBlocks(BlockEntityType.SIGN,
                ModBlocks.DRYAD_SIGN.get(), ModBlocks.DRYAD_WALL_SIGN.get(),
                ModBlocks.VEIL_WILLOW_SIGN.get(), ModBlocks.VEIL_WILLOW_WALL_SIGN.get());
        addValidBlocks(BlockEntityType.HANGING_SIGN,
                ModBlocks.DRYAD_HANGING_SIGN.get(), ModBlocks.DRYAD_WALL_HANGING_SIGN.get(),
                ModBlocks.VEIL_WILLOW_HANGING_SIGN.get(), ModBlocks.VEIL_WILLOW_WALL_HANGING_SIGN.get());
    }

    private static void addValidBlocks(BlockEntityType<?> type, Block... blocks) {
        var accessor = (BlockEntityTypeAccessor) type;
        Set<Block> validBlocks = new HashSet<>(accessor.creraces$getValidBlocks());
        Collections.addAll(validBlocks, blocks);
        accessor.creraces$setValidBlocks(Collections.unmodifiableSet(validBlocks));
    }

    /** TYPE_BY_STATE only has vanilla's states, ours are added here. */
    private static void registerJobSitePoiStates() {
        var typeByState = PoiTypesAccessor.creraces$getTypeByState();
        for (PoiType type : List.of(ModPoiTypes.GUILD_RECEPTIONIST.get(), ModPoiTypes.SHRINE_MAIDEN.get())) {
            var holder = BuiltInRegistries.POINT_OF_INTEREST_TYPE.wrapAsHolder(type);
            type.matchingStates().forEach(state -> typeByState.putIfAbsent(state, holder));
        }
    }

    private static void registerCompostables() {
        ComposterBlock.COMPOSTABLES.put(ModItems.DRYAD_SAPLING_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.DRYAD_LEAVES_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.DRYAD_LEAVES_FLOWERING_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.AUTUMN_LEAVES_ORANGE_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.AUTUMN_LEAVES_RED_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.AUTUMN_LEAVES_YELLOW_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.AUTUMN_SAPLING_ORANGE_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.AUTUMN_SAPLING_RED_ITEM.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(ModItems.AUTUMN_SAPLING_YELLOW_ITEM.get(), 0.3f);
        // Summer snowflakes, like vanilla's small flowers
        ModItems.SUMMER_SNOWFLAKE_ITEMS.values()
                .forEach(flower -> ComposterBlock.COMPOSTABLES.put(flower.get(), 0.65f));
    }

    private static void registerFlammables() {
        var fire = (FireBlockAccessor) Blocks.FIRE;
        // Veil Willow: logs/bark
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_LOG.get(), 5, 5);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_WOOD.get(), 5, 5);
        // Veil Willow: planks and derivatives
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_PLANKS.get(), 5, 20);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_STAIRS.get(), 5, 20);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_SLAB.get(), 5, 20);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_FENCE.get(), 5, 20);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_FENCE_GATE.get(), 5, 20);
        // Veil Willow: leaves and drape
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_LEAVES.get(), 30, 60);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_DRAPE.get(), 15, 100);
        fire.creraces$callSetFlammable(ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING.get(), 15, 100);
        // Autumn Leaves
        fire.creraces$callSetFlammable(ModBlocks.AUTUMN_LEAVES_ORANGE.get(), 30, 60);
        fire.creraces$callSetFlammable(ModBlocks.AUTUMN_LEAVES_RED.get(), 30, 60);
        fire.creraces$callSetFlammable(ModBlocks.AUTUMN_LEAVES_YELLOW.get(), 30, 60);
        // Stripped logs and woods
        fire.creraces$callSetFlammable(ModBlocks.STRIPPED_DRYAD_LOG.get(), 5, 5);
        fire.creraces$callSetFlammable(ModBlocks.STRIPPED_DRYAD_WOOD.get(), 5, 5);
        fire.creraces$callSetFlammable(ModBlocks.STRIPPED_VEIL_WILLOW_LOG.get(), 5, 5);
        fire.creraces$callSetFlammable(ModBlocks.STRIPPED_VEIL_WILLOW_WOOD.get(), 5, 5);
        // Summer snowflakes, like vanilla's small flowers
        ModBlocks.SUMMER_SNOWFLAKES.values().forEach(flower -> fire.creraces$callSetFlammable(flower.get(), 60, 100));
    }
}
