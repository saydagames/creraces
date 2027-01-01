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
import dev.architectury.registry.client.gui.MenuScreenRegistry;
import dev.architectury.registry.client.level.entity.EntityModelLayerRegistry;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.EssenceCauldronBlock;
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
import mc.sayda.creraces.client.render.EssenceVortexRenderer;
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
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.CastAbilityPacket;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class CreRacesClient {
    private static final Identifier VEILWOOD_FOREST = Identifier.fromNamespaceAndPath("creraces",
            "veilwood_forest");
    // An invalid pick gets no answer from the server, so stop waiting after this
    private static final int RACE_CONFIRM_TIMEOUT_TICKS = 100;
    // Vanilla's default water colour
    private static final int WATER_BLUE = 0xFF3F76E4;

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
        registerEntityRenderers();
        registerClientSetupHandlers();
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new GuiParts.Loader(), CreRaces.id("gui_parts"));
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
            long timeOfDay = level.getOverworldClockTime() % 24000L;
            if (timeOfDay < 13000L || timeOfDay > 23000L) return; // day
            if (!level.getBiome(player.blockPosition()).is(VEILWOOD_FOREST)) return;
            int sparks = 2 + level.getRandom().nextInt(2);
            for (int i = 0; i < sparks; i++) {
                level.addParticle(ModParticles.VEIL_EMBER.get(),
                        player.getX() + (level.getRandom().nextDouble() - 0.5) * 20,
                        player.getY() + level.getRandom().nextDouble() * 8,
                        player.getZ() + (level.getRandom().nextDouble() - 0.5) * 20,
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
        ModMenuTypes.RESEARCH_TABLE.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, ResearchTableScreen::new));
        ModMenuTypes.SPELLCRAFTING_TABLE.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, SpellComposerScreen::new));
        ModMenuTypes.SPELL_STONE.listen(type -> MenuScreenRegistry.registerScreenFactory(type, SpellStoneScreen::new));
        ModMenuTypes.LEVITATION_STONE.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, LevitationStoneScreen::new));
        ModMenuTypes.ESSENCE_BELT.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, EssenceBeltScreen::new));
        ModMenuTypes.RACE_INVENTORY.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, RaceInventoryScreen::new));
        ModMenuTypes.QUEST_BOARD.listen(type -> MenuScreenRegistry.registerScreenFactory(type, QuestBoardScreen::new));
        ModMenuTypes.SHOP.listen(type -> MenuScreenRegistry.registerScreenFactory(type, ShopScreen::new));
        ModMenuTypes.RUNIC_ALTAR.listen(type -> MenuScreenRegistry.registerScreenFactory(type, RunicAltarScreen::new));
        ModMenuTypes.RUNIC_PILLAR.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, RunicPillarScreen::new));
        ModMenuTypes.RUNIC_CONTROL_PANEL.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, RunicControlPanelScreen::new));
        ModMenuTypes.TINKERERS_WORKSHOP.listen(
                type -> MenuScreenRegistry.registerScreenFactory(type, TinkerersWorkshopScreen::new));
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

        registerBoat(ModEntities.DRYAD_BOAT, "boat/dryad", BoatModel::createBoatModel);
        registerBoat(ModEntities.DRYAD_CHEST_BOAT, "chest_boat/dryad", BoatModel::createChestBoatModel);
        registerBoat(ModEntities.VEIL_WILLOW_BOAT, "boat/veil_willow", BoatModel::createBoatModel);
        registerBoat(ModEntities.VEIL_WILLOW_CHEST_BOAT, "chest_boat/veil_wood", BoatModel::createChestBoatModel);

        // These never spawn, but vanilla warns about entities without a renderer
        EntityRendererRegistry.register(ModEntities.UNDEAD_PLAYER, NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.AQUATIC_PLAYER, NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.ARTHROPOD_PLAYER, NoopRenderer::new);
    }

    /** Vanilla's boat model with a texture named after its layer. */
    private static void registerBoat(Supplier<? extends EntityType<? extends AbstractBoat>> type, String layerName,
            Supplier<LayerDefinition> model) {
        ModelLayerLocation layer = new ModelLayerLocation(CreRaces.id(layerName), "main");
        EntityModelLayerRegistry.register(layer, model);
        EntityRendererRegistry.register(type, context -> new BoatRenderer(context, layer));
    }

    private static void registerClientSetupHandlers() {
        // On Fabric CLIENT_SETUP may already have fired, since the order of entrypoints isn't
        // fixed. NeoForge has to wait until its registries are filled and the game's block colours
        // exist
        if (Platform.isFabric()) {
            registerBlockEntityRenderers();
            registerColorHandlers();
        } else {
            ClientLifecycleEvent.CLIENT_SETUP.register(instance -> {
                registerBlockEntityRenderers();
                registerColorHandlers();
            });
        }
    }

    private static void registerBlockEntityRenderers() {
        BlockEntityRendererRegistry.register(ModBlocks.MINI_BLOCK_ENTITY.get(),
                context -> new SlotHolderRenderer<>(context, true));
        BlockEntityRendererRegistry.register(ModBlocks.LARGE_BLOCK_ENTITY.get(),
                context -> new SlotHolderRenderer<>(context, false));
        BlockEntityRendererRegistry.register(ModBlocks.TORII_BELL_ENTITY.get(), ToriiBellRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.ESSENCE_VORTEX_ENTITY.get(), EssenceVortexRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.RUNIC_PILLAR_ENTITY.get(), RunicPillarRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.RUNIC_ENHANCER_ENTITY.get(), RunicEnhancerRenderer::new);
    }

    /** Block tints only, item tints are in the item model definitions. */
    private static void registerColorHandlers() {
        ColorHandlerRegistry.registerBlockColors(BlockTintSources.constant(0xFF00FFFF),
                ModBlocks.VEIL_WILLOW_LEAVES,
                ModBlocks.VEIL_WILLOW_DRAPE,
                ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING);

        // Essence cauldron liquid
        ColorHandlerRegistry.registerBlockColors(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return WATER_BLUE;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                // Check the block state, the block entity may arrive later
                if (state.getValue(EssenceCauldronBlock.HAS_ESSENCE)
                        && level.getBlockEntity(pos) instanceof EssenceCauldronBlockEntity be
                        && be.getEssenceType() != null) {
                    return ARGB.opaque(be.getEssenceType().getColor());
                }
                return WATER_BLUE;
            }
        }, ModBlocks.ESSENCE_CAULDRON);

        // Summer snowflake petals. Pink keeps the artist's own colours, see its blockstate
        for (DyeColor dye : DyeColor.values()) {
            if (dye == DyeColor.PINK) {
                continue;
            }
            ColorHandlerRegistry.registerBlockColors(BlockTintSources.constant(dye.getTextureDiffuseColor()),
                    ModBlocks.SUMMER_SNOWFLAKES.get(dye));
        }

        // Clusters and vortexes share their textures
        for (EssenceType type : EssenceType.values()) {
            ColorHandlerRegistry.registerBlockColors(BlockTintSources.constant(ARGB.opaque(type.getColor())),
                    EssenceRegistry.CLUSTERS.get(type),
                    EssenceRegistry.VORTEXES.get(type));
        }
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
