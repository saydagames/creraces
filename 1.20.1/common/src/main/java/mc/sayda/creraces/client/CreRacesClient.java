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
import dev.architectury.registry.client.particle.ParticleProviderRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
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
import mc.sayda.creraces.client.particle.DamageCritParticle;
import mc.sayda.creraces.client.particle.EssenceParticle;
import mc.sayda.creraces.client.particle.MarkerParticle;
import mc.sayda.creraces.client.particle.PoisonEmitterParticle;
import mc.sayda.creraces.client.particle.SpriteParticle;
import mc.sayda.creraces.client.particle.VeilEmberParticle;
import mc.sayda.creraces.client.particle.VeilMistParticle;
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
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.CastAbilityPacket;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;

public class CreRacesClient {
    private static final ResourceLocation VEILWOOD_FOREST = new ResourceLocation("creraces", "veilwood_forest");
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

        registerParticles();
        registerVeilwoodEmbers();
        ClientTickEvent.CLIENT_LEVEL_POST.register(SlotLight::tick);
        ClientTickEvent.CLIENT_POST.register(LargeChunkMesh::tick);
        ClientTickEvent.CLIENT_POST.register(MiniChunkMesh::tick);
        AmbientParticles.register();

        // Too early for Forge, which does this in runClientSetupRegistrations
        if (Platform.isFabric()) {
            registerMenuScreens();
        }

        registerEntityRenderers();
        registerClientSetupHandlers();
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new GuiParts.Loader());
        // Sneak-scrolling with chalk resizes the guide
        ClientRawInputEvent.MOUSE_SCROLLED.register((client, amount) ->
                ChalkGuide.scroll(client, amount) ? EventResult.interruptFalse() : EventResult.pass());

        ClientTooltipEvent.ITEM.register((stack, lines, flag) -> ItemTooltips.append(stack, lines, flag));
        ClientGuiEvent.RENDER_HUD.register((graphics, tickDelta) -> {
            Minecraft minecraft = Minecraft.getInstance();
            // Every loader runs this after the F3 screen, which must stay readable
            boolean showsHud = !minecraft.options.renderDebug;
            ScreenOverlays.render(graphics);
            // Below the bars and waypoints
            CharmClient.renderOutline(graphics, tickDelta);
            // The HUD editor draws its own preview
            if (showsHud && CreRacesConfig.RACE_OVERLAYS_ENABLED.get()
                    && !(minecraft.screen instanceof HUDEditorScreen)) {
                RaceOverlay.render(graphics, tickDelta);
            }
            SpiritRealmRenderer.renderScreenTint(graphics);
            if (showsHud) {
                WaypointRenderer.render(graphics);
            }
            StruggleOverlay.render(graphics, tickDelta);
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

    private static void registerParticles() {
        ParticleProviderRegistry.register(ModParticles.MARKER, MarkerParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.MARKER_MOVE, MarkerParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.MARKER_ATTACK, MarkerParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.POISON_EMITTER, PoisonEmitterParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.MAGIC_DAMAGE, DamageCritParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.PHYSICAL_DAMAGE, DamageCritParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.TRUE_DAMAGE, DamageCritParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.VEIL_EMBER, VeilEmberParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.VEIL_MIST, VeilMistParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.ESSENCE_PARTICLE, EssenceParticle.Provider::new);
        ParticleProviderRegistry.register(ModParticles.FAIRY_SPARKLE, SpriteParticle.SPARKLE::provider);
        ParticleProviderRegistry.register(ModParticles.FEATHERSTORM, SpriteParticle.FEATHER::provider);
        ParticleProviderRegistry.register(ModParticles.RAT_VENOM, SpriteParticle.PUFF::provider);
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

    private static void registerMenuScreens() {
        MenuRegistry.registerScreenFactory(ModMenuTypes.RESEARCH_TABLE.get(), ResearchTableScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.SPELLCRAFTING_TABLE.get(), SpellComposerScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.SPELL_STONE.get(), SpellStoneScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.LEVITATION_STONE.get(), LevitationStoneScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.ESSENCE_BELT.get(), EssenceBeltScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.RACE_INVENTORY.get(), RaceInventoryScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.QUEST_BOARD.get(), QuestBoardScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.SHOP.get(), ShopScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.RUNIC_ALTAR.get(), RunicAltarScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.RUNIC_PILLAR.get(), RunicPillarScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.RUNIC_CONTROL_PANEL.get(), RunicControlPanelScreen::new);
        MenuRegistry.registerScreenFactory(ModMenuTypes.TINKERERS_WORKSHOP.get(), TinkerersWorkshopScreen::new);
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
    }

    private static void registerClientSetupHandlers() {
        // On Fabric CLIENT_SETUP may already have fired, since the order of entrypoints isn't
        // fixed. Forge has to wait until its registries are filled
        if (Platform.isFabric()) {
            runClientSetupRegistrations();
        } else {
            ClientLifecycleEvent.CLIENT_SETUP.register(instance -> runClientSetupRegistrations());
        }
    }

    private static void runClientSetupRegistrations() {
        if (Platform.isForge()) {
            registerMenuScreens();
        }
        registerBlockEntityRenderers();
        registerColorHandlers();
        registerRenderTypes();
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

    private static void registerColorHandlers() {
        ColorHandlerRegistry.registerBlockColors(
                (state, world, pos, tintIndex) -> 0xFF00FFFF,
                ModBlocks.VEIL_WILLOW_LEAVES.get(),
                ModBlocks.VEIL_WILLOW_DRAPE.get(),
                ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING.get());
        ColorHandlerRegistry.registerItemColors(
                (stack, tintIndex) -> 0xFF00FFFF,
                ModBlocks.VEIL_WILLOW_LEAVES.get(),
                ModBlocks.VEIL_WILLOW_DRAPE.get(),
                ModBlocks.VEIL_WILLOW_DRAPE_FLOWERING.get());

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
                ModBlocks.ESSENCE_CAULDRON.get());
        ColorHandlerRegistry.registerItemColors((stack, tintIndex) -> -1, ModBlocks.ESSENCE_CAULDRON.get());

        // Essence bucket contents
        ColorHandlerRegistry.registerItemColors(
                (stack, tintIndex) -> {
                    if (tintIndex != 1) return -1;
                    EssenceType type = EssenceBucketItem.getEssenceType(stack);
                    return type != null ? (0xFF000000 | type.getColor()) : -1;
                },
                ModItems.ESSENCE_BUCKET.get());

        // Umbrella canopy
        ColorHandlerRegistry.registerItemColors(
                (stack, tintIndex) -> tintIndex == 0 && stack.getItem() instanceof UmbrellaItem umbrella
                        ? 0xFF000000 | umbrella.getColor(stack)
                        : -1,
                ModItems.UMBRELLA.get());

        // Summer snowflake petals. Pink keeps the artist's own colours, see its blockstate
        for (DyeColor dye : DyeColor.values()) {
            if (dye == DyeColor.PINK) {
                continue;
            }
            float[] rgb = dye.getTextureDiffuseColors();
            int color = Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
            Block flower = ModBlocks.SUMMER_SNOWFLAKES.get(dye).get();
            ColorHandlerRegistry.registerBlockColors((state, level, pos, tintIndex) -> color, flower);
            ColorHandlerRegistry.registerItemColors((stack, tintIndex) -> tintIndex == 1 ? color : -1, flower);
        }

        // Shards, bottles, clusters and vortexes share their textures
        for (EssenceType type : EssenceType.values()) {
            // 1.21 reads the alpha of tints, so make it opaque
            int color = 0xFF000000 | type.getColor();
            ColorHandlerRegistry.registerItemColors(
                    (stack, tintIndex) -> tintIndex == 0 ? color : -1,
                    EssenceRegistry.SHARDS.get(type).get(),
                    EssenceRegistry.CLUSTER_ITEMS.get(type).get(),
                    EssenceRegistry.VORTEX_ITEMS.get(type).get());
            // Layer 0 is the glass, layer 1 the essence
            ColorHandlerRegistry.registerItemColors(
                    (stack, tintIndex) -> tintIndex == 1 ? color : -1,
                    EssenceRegistry.BOTTLES.get(type).get());
            ColorHandlerRegistry.registerBlockColors(
                    (state, world, pos, tintIndex) -> tintIndex == 0 ? color : -1,
                    EssenceRegistry.CLUSTERS.get(type).get(),
                    EssenceRegistry.VORTEXES.get(type).get());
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
