package mc.sayda.creraces.client;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientRawInputEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.client.ClientTooltipEvent;
import dev.architectury.platform.Platform;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.architectury.registry.client.level.entity.EntityModelLayerRegistry;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.item.ItemPropertiesRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.EssenceCauldronBlock;
import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.block.entity.EssenceCauldronBlockEntity;
import mc.sayda.creraces.block.scaled.SlotLight;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.model.GoblinTurretModel;
import mc.sayda.creraces.client.model.PoisonEmitterMobileModel;
import mc.sayda.creraces.client.model.PoisonEmitterModel;
import mc.sayda.creraces.client.model.RemainsModel;
import mc.sayda.creraces.client.model.TornadoModel;
import mc.sayda.creraces.client.model.TrollPillarModel;
import mc.sayda.creraces.client.render.BeamRenderer;
import mc.sayda.creraces.client.render.BodyRenderer;
import mc.sayda.creraces.client.render.ChalkStrokeRenderer;
import mc.sayda.creraces.client.render.CloneRenderer;
import mc.sayda.creraces.client.render.DryadBoatRenderer;
import mc.sayda.creraces.client.render.ElysianVeilBloomBlockEntityRenderer;
import mc.sayda.creraces.client.render.EssenceVortexRenderer;
import mc.sayda.creraces.client.render.FairyStairsRenderer;
import mc.sayda.creraces.client.render.FloatingMoteRenderer;
import mc.sayda.creraces.client.render.GoblinTurretRenderer;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.LightRebuilds;
import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.client.render.PoisonEmitterMobileRenderer;
import mc.sayda.creraces.client.render.PoisonEmitterRenderer;
import mc.sayda.creraces.client.render.RemainsRenderer;
import mc.sayda.creraces.client.render.RunicEnhancerRenderer;
import mc.sayda.creraces.client.render.RunicPillarRenderer;
import mc.sayda.creraces.client.render.SlotHolderRenderer;
import mc.sayda.creraces.client.render.SpiritRealmRenderer;
import mc.sayda.creraces.client.render.TetherRenderer;
import mc.sayda.creraces.client.render.ToriiBellRenderer;
import mc.sayda.creraces.client.render.TornadoRenderer;
import mc.sayda.creraces.client.render.TrollPillarRenderer;
import mc.sayda.creraces.client.render.VeilMushroomBlockEntityRenderer;
import mc.sayda.creraces.client.render.VeilWillowBoatRenderer;
import mc.sayda.creraces.client.render.VeilWillowSaplingBlockEntityRenderer;
import mc.sayda.creraces.client.render.WaypointRenderer;
import mc.sayda.creraces.client.screen.BadAppleScreen;
import mc.sayda.creraces.client.screen.DebugScreen;
import mc.sayda.creraces.client.screen.DynamicMirrorScreen;
import mc.sayda.creraces.client.screen.EssenceBeltScreen;
import mc.sayda.creraces.client.screen.GStateWarningScreen;
import mc.sayda.creraces.client.screen.HUDEditorScreen;
import mc.sayda.creraces.client.screen.LevitationStoneScreen;
import mc.sayda.creraces.client.screen.MenuGUIScreen;
import mc.sayda.creraces.client.screen.QuestBoardScreen;
import mc.sayda.creraces.client.screen.RaceDetailsScreen;
import mc.sayda.creraces.client.screen.RaceInventoryScreen;
import mc.sayda.creraces.client.screen.RaceSelectionScreen;
import mc.sayda.creraces.client.screen.ResearchTableScreen;
import mc.sayda.creraces.client.screen.RunicAltarScreen;
import mc.sayda.creraces.client.screen.RunicControlPanelScreen;
import mc.sayda.creraces.client.screen.RunicPillarScreen;
import mc.sayda.creraces.client.screen.ShopScreen;
import mc.sayda.creraces.client.screen.SkillWheelScreen;
import mc.sayda.creraces.client.screen.SpellComposerScreen;
import mc.sayda.creraces.client.screen.SpellStoneScreen;
import mc.sayda.creraces.client.screen.SubRaceScreen;
import mc.sayda.creraces.client.screen.TerritoryMapScreen;
import mc.sayda.creraces.client.screen.TinkerersWorkshopScreen;
import mc.sayda.creraces.client.waypoint.WaypointDiscovery;
import mc.sayda.creraces.client.waypoint.WaypointStore;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.item.EssenceBucketItem;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.item.SpiritCompassItem;
import mc.sayda.creraces.item.ThermometerItem;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.CastAbilityPacket;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.registry.ModParticles;
import mc.sayda.creraces.spellcraft.ComponentKind;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;

public class CreRacesClient {
    private static final ResourceLocation VEILWOOD_FOREST = ResourceLocation.fromNamespaceAndPath("creraces",
            "veilwood_forest");
    // An invalid pick gets no answer from the server, so stop waiting after this
    private static final int RACE_CONFIRM_TIMEOUT_TICKS = 100;

    private static Player lastPlayerInstance = null;
    private static int raceConfirmWaitTicks = 0;
    // Set when the race menu was left with Esc before choosing
    private static boolean pausedWhileChoosing = false;

    public static void init() {
        ModKeyMappings.register();
        BoundaryHandler.registerS2C();
        SpiritMobilityClient.init();
        LevitationClient.init();

        // Particle providers are registered in CreRacesFabricClient and CreRacesNeoForgeClient
        registerVeilwoodEmbers();
        ClientTickEvent.CLIENT_LEVEL_POST.register(SlotLight::tick);
        ClientTickEvent.CLIENT_POST.register(LargeChunkMesh::tick);
        ClientTickEvent.CLIENT_POST.register(MiniChunkMesh::tick);
        AmbientParticles.register();
        registerMenuScreens();
        registerColorHandlers();
        registerEntityRenderers();
        registerClientSetupHandlers();
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new GuiParts.Loader());
        // Sneak-scrolling with chalk resizes the guide
        ClientRawInputEvent.MOUSE_SCROLLED.register((client, amountX, amountY) ->
                ChalkGuide.scroll(client, amountY) ? EventResult.interruptFalse() : EventResult.pass());

        ClientTooltipEvent.ITEM.register((stack, lines, context, flag) -> ItemTooltips.append(stack, lines, flag));
        ClientGuiEvent.RENDER_HUD.register((graphics, tickDelta) -> {
            float partialTick = tickDelta.getGameTimeDeltaPartialTick(false);
            Minecraft minecraft = Minecraft.getInstance();
            // Every loader runs this after the F3 screen, which must stay readable
            boolean showsHud = !minecraft.getDebugOverlay().showDebugScreen();
            ScreenOverlays.render(graphics);
            // Below the bars and waypoints
            CharmClient.renderOutline(graphics, partialTick);
            // The HUD editor draws its own preview
            if (showsHud && CreRacesConfig.RACE_OVERLAYS_ENABLED.get()
                    && !(minecraft.screen instanceof HUDEditorScreen)) {
                RaceOverlay.render(graphics, partialTick);
            }
            SpiritRealmRenderer.renderScreenTint(graphics);
            if (showsHud) {
                WaypointRenderer.render(graphics);
            }
            StruggleOverlay.render(graphics, partialTick);
        });

        ClientPlayerEvent.CLIENT_PLAYER_JOIN.register(player -> {
            ClientAccess.lastSyncedPlayer = null;
            BoundaryHandler.sendSyncRequest();
            TerritoryMapScreen.clearCache();
            WaypointStore.get().onWorldJoin();
            CreRaces.LOGGER.info("CreRacesClient: Requested initial sync from server.");
        });

        PossessionClient.register();

        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> {
            ClientAccess.lastSyncedPlayer = null;
            lastPlayerInstance = null;
            ClientAccess.isWaitingForRaceSelection = false;
            ActionRegistry.cleanup(player);
            BeamRenderer.clear();
            TetherRenderer.clear();
            SpiritMobilityClient.reset();
            ChalkGuide.clear();
            LightRebuilds.clear();
            CharmClient.clear();
        });

        registerTickHandler();

        CreRaces.LOGGER.info("CreRaces Client initialized.");
    }

    /** Embers in the Veilwood Forest at night. Biome particles can't depend on the time. */
    private static void registerVeilwoodEmbers() {
        ClientTickEvent.CLIENT_POST.register(client -> {
            if (client.isPaused()) return;
            ClientLevel level = client.level;
            Player player = client.player;
            if (level == null || player == null) return;
            long timeOfDay = level.getDayTime() % 24000L;
            if (timeOfDay < 13000L || timeOfDay > 23000L) return; // day
            if (!level.getBiome(player.blockPosition()).is(VEILWOOD_FOREST)) return;
            int sparks = 2 + level.random.nextInt(2);
            for (int i = 0; i < sparks; i++) {
                level.addParticle(ModParticles.VEIL_EMBER.get(),
                        player.getX() + (level.random.nextDouble() - 0.5) * 20,
                        player.getY() + level.random.nextDouble() * 8,
                        player.getZ() + (level.random.nextDouble() - 0.5) * 20,
                        0, 0, 0);
            }
        });
    }

    /**
     * Waits for each menu type to be registered. At CLIENT_SETUP it is too late on NeoForge, where
     * the event behind registerScreenFactory has already fired, and during construction it is too
     * early.
     */
    private static void registerMenuScreens() {
        ModMenuTypes.RESEARCH_TABLE.listen(type -> MenuRegistry.registerScreenFactory(type, ResearchTableScreen::new));
        ModMenuTypes.SPELLCRAFTING_TABLE.listen(type ->
                MenuRegistry.registerScreenFactory(type, SpellComposerScreen::new));
        ModMenuTypes.SPELL_STONE.listen(type -> MenuRegistry.registerScreenFactory(type, SpellStoneScreen::new));
        ModMenuTypes.LEVITATION_STONE.listen(type -> MenuRegistry.registerScreenFactory(type,
                LevitationStoneScreen::new));
        ModMenuTypes.ESSENCE_BELT.listen(type -> MenuRegistry.registerScreenFactory(type, EssenceBeltScreen::new));
        ModMenuTypes.RACE_INVENTORY.listen(type -> MenuRegistry.registerScreenFactory(type, RaceInventoryScreen::new));
        ModMenuTypes.QUEST_BOARD.listen(type -> MenuRegistry.registerScreenFactory(type, QuestBoardScreen::new));
        ModMenuTypes.SHOP.listen(type -> MenuRegistry.registerScreenFactory(type, ShopScreen::new));
        ModMenuTypes.RUNIC_ALTAR.listen(type -> MenuRegistry.registerScreenFactory(type, RunicAltarScreen::new));
        ModMenuTypes.RUNIC_PILLAR.listen(type -> MenuRegistry.registerScreenFactory(type, RunicPillarScreen::new));
        ModMenuTypes.RUNIC_CONTROL_PANEL.listen(
                type -> MenuRegistry.registerScreenFactory(type, RunicControlPanelScreen::new));
        ModMenuTypes.TINKERERS_WORKSHOP.listen(
                type -> MenuRegistry.registerScreenFactory(type, TinkerersWorkshopScreen::new));
    }

    private static void registerEntityRenderers() {
        EntityRendererRegistry.register(ModEntities.FEATHER_PROJECTILE, ThrownItemRenderer::new);

        EntityModelLayerRegistry.register(TrollPillarModel.LAYER_LOCATION, TrollPillarModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.TROLL_PILLAR, TrollPillarRenderer::new);
        EntityModelLayerRegistry.register(GoblinTurretModel.LAYER_LOCATION, GoblinTurretModel::createBodyLayer);
        EntityModelLayerRegistry.register(GoblinTurretModel.ADVANCED_LAYER_LOCATION,
                GoblinTurretModel::createAdvancedLayer);
        EntityRendererRegistry.register(ModEntities.GOBLIN_TURRET,
                context -> new GoblinTurretRenderer(context, GoblinTurretModel.LAYER_LOCATION, "goblin_turret",
                        "mad_turret"));
        EntityRendererRegistry.register(ModEntities.GOBLIN_TURRET_ADVANCED, context -> new GoblinTurretRenderer(
                context, GoblinTurretModel.ADVANCED_LAYER_LOCATION, "goblin_turret_advanced"));
        EntityRendererRegistry.register(ModEntities.SLINGSHOT_STONE, ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModEntities.TURRET_BULLET,
                context -> new ThrownItemRenderer<>(context, 0.5f, false));
        EntityRendererRegistry.register(ModEntities.CHALK_STROKE, ChalkStrokeRenderer::new);

        EntityModelLayerRegistry.register(PoisonEmitterModel.LAYER_LOCATION, PoisonEmitterModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.POISON_EMITTER, PoisonEmitterRenderer::new);

        EntityModelLayerRegistry.register(PoisonEmitterMobileModel.LAYER_LOCATION,
                PoisonEmitterMobileModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.POISON_EMITTER_MOBILE, PoisonEmitterMobileRenderer::new);

        EntityModelLayerRegistry.register(TornadoModel.LAYER_LOCATION, TornadoModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.TORNADO, TornadoRenderer::new);

        EntityModelLayerRegistry.register(RemainsModel.LAYER_LOCATION, RemainsModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.REMAINS, RemainsRenderer::new);
        EntityRendererRegistry.register(ModEntities.REMAINS_UNDEAD, RemainsRenderer::new);
        EntityRendererRegistry.register(ModEntities.CLONE, CloneRenderer::new);
        EntityRendererRegistry.register(ModEntities.BODY, BodyRenderer::new);

        EntityRendererRegistry.register(ModEntities.FLOATING_MOTE, FloatingMoteRenderer::new);

        EntityRendererRegistry.register(ModEntities.DRYAD_BOAT, ctx -> new DryadBoatRenderer(ctx, false));
        EntityRendererRegistry.register(ModEntities.DRYAD_CHEST_BOAT, ctx -> new DryadBoatRenderer(ctx, true));
        EntityRendererRegistry.register(ModEntities.VEIL_WILLOW_BOAT, ctx -> new VeilWillowBoatRenderer(ctx, false));
        EntityRendererRegistry.register(ModEntities.VEIL_WILLOW_CHEST_BOAT,
                ctx -> new VeilWillowBoatRenderer(ctx, true));

        // These never spawn, but vanilla warns about entities without a renderer
        EntityRendererRegistry.register(ModEntities.UNDEAD_PLAYER, NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.AQUATIC_PLAYER, NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.ARTHROPOD_PLAYER, NoopRenderer::new);
    }

    private static void registerClientSetupHandlers() {
        // On Fabric CLIENT_SETUP may already have fired, since the order of entrypoints isn't
        // fixed. NeoForge has to wait until its registries are filled
        if (Platform.isFabric()) {
            runClientSetupRegistrations();
        } else {
            ClientLifecycleEvent.CLIENT_SETUP.register(instance -> runClientSetupRegistrations());
        }
    }

    private static void runClientSetupRegistrations() {
        registerBlockEntityRenderers();
        registerRenderTypes();

        // ItemProperties.register is private in vanilla
        ItemPropertiesRegistry.register(ModItems.SPIRIT_COMPASS.get(),
                ResourceLocation.fromNamespaceAndPath("creraces", "angle"),
                (stack, level, entity, seed) -> SpiritCompassItem.needleAngle(stack, level, entity));
        ItemPropertiesRegistry.register(ModItems.THERMOMETER.get(),
                ResourceLocation.fromNamespaceAndPath("creraces", "temperature"),
                (stack, level, entity, seed) -> ThermometerItem.stage(stack, level, entity));
        ItemPropertiesRegistry.register(ModItems.FAIRY_STAIRS.get(),
                ResourceLocation.fromNamespaceAndPath("creraces", "left"),
                (stack, level, entity, seed) -> FairyStairsItem.sideOf(stack) == FairyStairsBlock.Side.LEFT ? 1 : 0);
        for (ComponentKind kind : ComponentKind.values()) {
            ItemPropertiesRegistry.register(ModItems.SPELL_GLYPH.get(),
                    ResourceLocation.fromNamespaceAndPath("creraces", kind.id()),
                    (stack, level, entity, seed) -> SpellGlyphItem.kindOf(stack) == kind ? 1 : 0);
        }
        ItemPropertiesRegistry.register(ModItems.SPELL_PAGE.get(),
                ResourceLocation.fromNamespaceAndPath("creraces", "written"),
                (stack, level, entity, seed) -> SpellPageItem.isEmptyPage(stack) ? 0 : 1);
    }

    private static void registerBlockEntityRenderers() {
        BlockEntityRendererRegistry.register(ModBlocks.MINI_BLOCK_ENTITY.get(), SlotHolderRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.LARGE_BLOCK_ENTITY.get(), SlotHolderRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.FAIRY_STAIRS_ENTITY.get(), FairyStairsRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.TORII_BELL_ENTITY.get(), ToriiBellRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.VEIL_MUSHROOM_BE.get(), VeilMushroomBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.VEIL_BLOOM_BE.get(), ElysianVeilBloomBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.ESSENCE_VORTEX_ENTITY.get(), EssenceVortexRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.RUNIC_PILLAR_ENTITY.get(), RunicPillarRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.RUNIC_ENHANCER_ENTITY.get(), RunicEnhancerRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.VEIL_WILLOW_SAPLING_BE.get(),
                VeilWillowSaplingBlockEntityRenderer::new);
    }

    /**
     * Passes suppliers because this runs before the blocks are registered. At CLIENT_SETUP it is
     * too late on NeoForge.
     */
    private static void registerColorHandlers() {
        ColorHandlerRegistry.registerBlockColors(
                (state, world, pos, tintIndex) -> 0xFF00FFFF,
                ModBlocks.VEIL_WILLOW_LEAVES,
                ModBlocks.VEIL_WILLOW_DRAPE,
                ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING);
        ColorHandlerRegistry.registerItemColors(
                (stack, tintIndex) -> 0xFF00FFFF,
                ModBlocks.VEIL_WILLOW_LEAVES,
                ModBlocks.VEIL_WILLOW_DRAPE,
                ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING);

        // Essence cauldron liquid
        ColorHandlerRegistry.registerBlockColors(
                (state, world, pos, tintIndex) -> {
                    if (tintIndex != 0 || world == null || pos == null) return -1;
                    // Check the block state, the block entity may arrive later
                    if (state.getValue(EssenceCauldronBlock.HAS_ESSENCE)
                            && world.getBlockEntity(pos) instanceof EssenceCauldronBlockEntity be
                            && be.getEssenceType() != null) {
                        return 0xFF000000 | be.getEssenceType().getColor();
                    }
                    return 0xFF3F76E4;
                },
                ModBlocks.ESSENCE_CAULDRON);
        ColorHandlerRegistry.registerItemColors((stack, tintIndex) -> -1, ModBlocks.ESSENCE_CAULDRON);

        // Essence bucket contents
        ColorHandlerRegistry.registerItemColors(
                (stack, tintIndex) -> {
                    if (tintIndex != 1) return -1;
                    EssenceType type = EssenceBucketItem.getEssenceType(stack);
                    return type != null ? (0xFF000000 | type.getColor()) : -1;
                },
                ModItems.ESSENCE_BUCKET);

        // Umbrella canopy
        ColorHandlerRegistry.registerItemColors(
                (stack, tintIndex) -> tintIndex == 0 ? 0xFF000000 | UmbrellaItem.getColor(stack) : -1,
                ModItems.UMBRELLA);

        // Summer snowflake petals. Pink keeps the artist's own colours, see its blockstate
        for (DyeColor dye : DyeColor.values()) {
            if (dye == DyeColor.PINK) {
                continue;
            }
            int color = 0xFF000000 | dye.getTextureDiffuseColor();
            RegistrySupplier<Block> flower = ModBlocks.SUMMER_SNOWFLAKES.get(dye);
            ColorHandlerRegistry.registerBlockColors((state, level, pos, tintIndex) -> color, flower);
            ColorHandlerRegistry.registerItemColors((stack, tintIndex) -> tintIndex == 1 ? color : -1, flower);
        }

        // Shards, bottles, clusters and vortexes share their textures
        for (EssenceType type : EssenceType.values()) {
            // 1.21 reads the alpha of tints, so make it opaque
            int color = 0xFF000000 | type.getColor();
            ColorHandlerRegistry.registerItemColors(
                    (stack, tintIndex) -> tintIndex == 0 ? color : -1,
                    EssenceRegistry.SHARDS.get(type),
                    EssenceRegistry.CLUSTER_ITEMS.get(type),
                    EssenceRegistry.VORTEX_ITEMS.get(type));
            // Layer 0 is the glass, layer 1 the essence
            ColorHandlerRegistry.registerItemColors(
                    (stack, tintIndex) -> tintIndex == 1 ? color : -1,
                    EssenceRegistry.BOTTLES.get(type));
            ColorHandlerRegistry.registerBlockColors(
                    (state, world, pos, tintIndex) -> tintIndex == 0 ? color : -1,
                    EssenceRegistry.CLUSTERS.get(type),
                    EssenceRegistry.VORTEXES.get(type));
        }
    }

    private static void registerRenderTypes() {
        RenderTypeRegistry.register(RenderType.cutout(),
                ModBlocks.TORII_BELL.get(),
                ModBlocks.WEATHERED_TORII_BELL.get(),
                ModBlocks.DRYAD_LEAVES.get(),
                ModBlocks.DRYAD_LEAVES_FLOWERING.get(),
                ModBlocks.DRYAD_LANTERN.get(),
                ModBlocks.RAT_HOLE.get(),
                ModBlocks.RUNIC_PILLAR.get(),
                ModBlocks.VEIL_BLOOM.get(),
                ModBlocks.VEIL_WILLOW_LEAVES.get(),
                ModBlocks.VEIL_WILLOW_DRAPE.get(),
                ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING.get());

        // Clusters have transparent pixels, vortexes are translucent
        for (EssenceType type : EssenceType.values()) {
            RenderTypeRegistry.register(RenderType.cutout(), EssenceRegistry.CLUSTERS.get(type).get());
            RenderTypeRegistry.register(RenderType.translucent(), EssenceRegistry.VORTEXES.get(type).get());
        }

        RenderTypeRegistry.register(RenderType.cutout(),
                ModBlocks.DRYAD_SAPLING.get(),
                ModBlocks.VEIL_WILLOW_SAPLING.get(),
                ModBlocks.AUTUMN_SAPLING_ORANGE.get(),
                ModBlocks.AUTUMN_SAPLING_RED.get(),
                ModBlocks.AUTUMN_SAPLING_YELLOW.get(),
                ModBlocks.VEIL_MUSHROOM.get());
        RenderTypeRegistry.register(RenderType.translucent(), ModBlocks.MINI_BLOCK.get());
        RenderTypeRegistry.register(RenderType.translucent(), ModBlocks.CONJURED_BLOCK.get());
        RenderTypeRegistry.register(RenderType.cutout(), ModBlocks.LIGHT_ORB.get());
        RenderTypeRegistry.register(RenderType.cutout(), ModBlocks.JAR.get());
        for (RegistrySupplier<Block> flower : ModBlocks.SUMMER_SNOWFLAKES.values()) {
            RenderTypeRegistry.register(RenderType.cutout(), flower.get());
        }
        RenderTypeRegistry.register(RenderType.cutout(), ModBlocks.SPIKES.get(), ModBlocks.POISON_SPIKES.get());

        // Fairy source block
        RenderTypeRegistry.register(RenderType.translucent(), ModBlocks.FAIRY_SOURCE_BLOCK.get());

        // The fluid needs its own entry to be translucent
        RenderTypeRegistry.register(RenderType.translucent(),
                ModFluids.FAIRY_SOURCE.get(),
                ModFluids.FAIRY_SOURCE_FLOWING.get(),
                ModFluids.ETERVEIL.get(),
                ModFluids.ETERVEIL_FLOWING.get());
    }

    private static void registerTickHandler() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            LocalPlayer player = minecraft.player;
            if (player == null || player.isRemoved()) {
                return;
            }
            enforceRaceSelection(minecraft, player);
            MirrorPrompt.tick(minecraft, player);
            WaypointStore.get().tick(player);
            KeyTraitInput.tick(minecraft);
            ShaderView.tick(minecraft);
            BlockRenderRules.tick(minecraft);
            WaypointDiscovery.tick(player);
            GestureInput.tick(minecraft);
            ChalkInput.tick(minecraft);
            ChalkGuide.tick(minecraft);
            handleKeyPresses(minecraft);
        });
    }

    /** Reopens the race menu until a race is chosen. */
    private static void enforceRaceSelection(Minecraft minecraft, LocalPlayer player) {
        // Respawned or rejoined
        if (player != lastPlayerInstance) {
            lastPlayerInstance = player;
            ClientAccess.isWaitingForRaceSelection = false;
            pausedWhileChoosing = false;
        }

        // Wait for the server to confirm the pick, an older sync must not reopen the menu
        if (ClientAccess.isWaitingForRaceSelection && ++raceConfirmWaitTicks < RACE_CONFIRM_TIMEOUT_TICKS) {
            return;
        }
        ClientAccess.isWaitingForRaceSelection = false;
        raceConfirmWaitTicks = 0;

        // Leave the pause menu and everything opened from it alone
        if (pausedWhileChoosing) {
            if (minecraft.screen != null) {
                return;
            }
            pausedWhileChoosing = false;
        }

        if (mustChooseRace(player) && !isExemptFromForcedSelection(minecraft.screen)) {
            minecraft.setScreen(new MenuGUIScreen());
        }
    }

    private static boolean mustChooseRace(LocalPlayer player) {
        return CreRacesConfig.FORCED_SELECTION.get()
                && player.isAlive()
                && ClientAccess.lastSyncedPlayer == player
                && DataUtils.getVariables(player).map(vars -> !vars.hasChosenRace()).orElse(false);
    }

    /** Closes a race menu screen. Opens the pause menu if a race still has to be chosen, so the player can quit. */
    public static void closeRaceMenu(Minecraft minecraft) {
        if (minecraft.player != null && mustChooseRace(minecraft.player)) {
            pausedWhileChoosing = true;
            minecraft.setScreen(new PauseScreen(true));
        } else {
            minecraft.setScreen(null);
        }
    }

    /** Screens that aren't replaced by the race menu. */
    private static boolean isExemptFromForcedSelection(Screen screen) {
        return screen instanceof RaceSelectionScreen
                || screen instanceof RaceDetailsScreen
                || screen instanceof SubRaceScreen
                || screen instanceof MenuGUIScreen
                || screen instanceof DebugScreen
                || screen instanceof DynamicMirrorScreen
                || screen instanceof BadAppleScreen
                || screen instanceof GStateWarningScreen
                || screen instanceof PauseScreen
                || screen instanceof ConfirmLinkScreen;
    }

    private static void handleKeyPresses(Minecraft minecraft) {
        while (ModKeyMappings.WAYPOINT_TOGGLE.consumeClick()) {
            WaypointStore store = WaypointStore.get();
            store.setMarkersEnabled(!store.isMarkersEnabled());
        }
        while (ModKeyMappings.SKILL_WHEEL.consumeClick()) {
            minecraft.setScreen(new SkillWheelScreen());
        }
        castOnPress(ModKeyMappings.ABILITY_A1, AbilitySlot.A1);
        castOnPress(ModKeyMappings.ABILITY_A2, AbilitySlot.A2);
        castOnPress(ModKeyMappings.ABILITY_A3, AbilitySlot.A3);
        castOnPress(ModKeyMappings.ABILITY_A4, AbilitySlot.A4);
        castOnPress(ModKeyMappings.ABILITY_A5, AbilitySlot.A5);
        while (ModKeyMappings.MENU_GUI.consumeClick()) {
            minecraft.setScreen(new MenuGUIScreen());
        }
        while (ModKeyMappings.ESSENCE_BELT.consumeClick()) {
            BoundaryHandler.sendOpenEssenceBelt();
        }
        while (ModKeyMappings.OPEN_SPELLBOOK.consumeClick()) {
            if (carries(minecraft.player, ModItems.SPELLBOOK.get())) {
                ClientAccess.openSpellbook();
            }
        }
    }

    private static boolean carries(@Nullable Player player, Item item) {
        if (player == null) {
            return false;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    private static void castOnPress(KeyMapping key, AbilitySlot slot) {
        while (key.consumeClick()) {
            BoundaryHandler.sendCastAbility(new CastAbilityPacket(slot));
        }
    }
}
