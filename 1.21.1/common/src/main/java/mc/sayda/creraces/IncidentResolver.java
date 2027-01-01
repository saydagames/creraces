package mc.sayda.creraces;

import com.mojang.logging.LogUtils;
import dev.architectury.event.CompoundEventResult;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import mc.sayda.creraces.ability.AbilityManager;
import mc.sayda.creraces.ability.HexRecipeManager;
import mc.sayda.creraces.block.LevitationShaft;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.engine.ChannelingManager;
import mc.sayda.creraces.engine.CloneManager;
import mc.sayda.creraces.engine.GlideTracker;
import mc.sayda.creraces.engine.ProjectileHooks;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.EntitySetTrait;
import mc.sayda.creraces.faith.Believers;
import mc.sayda.creraces.faith.Followers;
import mc.sayda.creraces.global.GlobalDispatcher;
import mc.sayda.creraces.item.OmamoriItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.power.ItemPowerManager;
import mc.sayda.creraces.power.ItemPowerTracker;
import mc.sayda.creraces.quest.QuestManager;
import mc.sayda.creraces.quest.QuestSessionRegistry;
import mc.sayda.creraces.quest.QuestTracker;
import mc.sayda.creraces.race.AttributeIncidents;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceInventories;
import mc.sayda.creraces.race.RaceManager;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.race.ResourceTicker;
import mc.sayda.creraces.race.SocialPassivesEvent;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.registry.ModTriggers;
import mc.sayda.creraces.spellcraft.SpellcraftingManager;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.territory.FactionLeaderManager;
import mc.sayda.creraces.territory.TerritoryManager;
import mc.sayda.creraces.util.CombatUtils;
import mc.sayda.creraces.util.DamageGuard;
import mc.sayda.creraces.util.PocketManager;
import mc.sayda.creraces.util.ReturnPoint;
import mc.sayda.creraces.util.Scheduler;
import mc.sayda.creraces.villager.GuildReceptionistOfferSync;
import mc.sayda.creraces.worldgen.FairyRealmTrees;
import mc.sayda.creraces.worldgen.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import org.slf4j.Logger;

import javax.annotation.Nullable;

/** Listens to the game's events and passes them on to races, traits and abilities. */
public class IncidentResolver {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static void init() {
        registerPlayerEvents();
        registerLifecycleEvents();
        SocialPassivesEvent.register();
        registerWorldEvents();
    }

    private static void registerPlayerEvents() {
        PlayerEvent.PLAYER_JOIN.register(IncidentResolver::onIncidentBegin);
        PlayerEvent.PLAYER_CLONE.register((oldPlayer, newPlayer, wonGame) ->
                onIncidentClone(oldPlayer, newPlayer, !wonGame));
        PlayerEvent.CHANGE_DIMENSION.register(IncidentResolver::onIncidentTransition);
        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, removalReason) -> onRespawn(player));
        // Clones that copy attacks swing too. Fires before the hit, while the attack meter is still charged.
        PlayerEvent.ATTACK_ENTITY.register((player, level, target, hand, hit) -> {
            if (!level.isClientSide()) {
                CloneManager.copyAttack(player);
            }
            return EventResult.pass();
        });
        PlayerEvent.PICKUP_ITEM_PRE.register((player, itemEntity, stack) -> {
            LivingEntity thrower = itemEntity.getOwner() instanceof LivingEntity living ? living : null;
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
                if (trait.cancelsPickup(player, stack, thrower)) {
                    return EventResult.interruptFalse();
                }
            }
            return EventResult.pass();
        });
        BlockEvent.BREAK.register((level, pos, state, player, experience) -> {
            ItemStack tool = player.getMainHandItem();
            TraitDispatch.runVoid("onBlockBreak", player, trait -> trait.onBlockBreak(player, pos, tool));
            return EventResult.pass();
        });
        PlayerEvent.PICKUP_ITEM_POST.register((player, itemEntity, stack) -> {
            if (player instanceof ServerPlayer sp) {
                onIncidentPickup(sp, stack, itemEntity.getOwner() instanceof LivingEntity living ? living : null);
            }
        });

        TickEvent.SERVER_POST.register(IncidentResolver::onIncidentTick);

        PlayerEvent.PLAYER_JOIN.register(FactionLeaderManager::onPlayerJoin);

        // Disconnect: clear transient engine state and hand faction leadership on
        PlayerEvent.PLAYER_QUIT.register(player -> {
            ActionRegistry.cleanup(player);
            QuestSessionRegistry.clearPlayer(player.getUUID());
            TerritoryManager.get().clearPlayerTracking(player.getUUID());
            MinecraftServer server = player.getServer();
            if (server != null) {
                FactionLeaderManager.onPlayerLeave(player, server);
            }
        });
    }

    private static void registerLifecycleEvents() {
        LifecycleEvent.SERVER_STARTED.register(server -> {
            RaceTeamManager.load(server);
            PocketManager.load(server);
            TerritoryManager.load(server);
        });
        // Save persisted state first, then drop everything transient
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            RaceTeamManager.save(server);
            PocketManager.save(server);
            TerritoryManager.save(server);
            Scheduler.clear();
            ActionRegistry.clearAll();
            CloneManager.clearAll();
            BodyManager.clearAll();
            GlideTracker.clearAll();
            QuestSessionRegistry.clearAll();
            FactionLeaderManager.clear();
            PocketManager.onServerStop();
            FairyRealmTrees.onServerStop();
            Followers.clearAll();
        });
    }

    private static void registerWorldEvents() {
        EntityEvent.ADD.register((entity, level) -> {
            // No hostile mobs in the fairy realm
            if (!level.isClientSide()
                    && entity instanceof Monster
                    && level instanceof ServerLevel sl
                    && isFairyRealm(sl.dimension())) {
                entity.discard();
                return EventResult.interruptFalse();
            }
            GlobalDispatcher.onEntitySpawn(entity);
            return EventResult.pass();
        });

        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer victim) {
                onIncidentDeath(victim, source);
            }
            Player killer = CombatUtils.getRootOwner(source.getEntity());
            if (killer instanceof ServerPlayer sp) {
                onIncidentVictory(sp, entity);
            }
            GlobalDispatcher.onLivingDeath(entity, source);
            EntitySetTrait.forget(entity);
            return EventResult.pass();
        });

        // Both clicks are reported before vanilla turns spectators away.
        InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) -> {
            if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
                return onIncidentInteraction(sp, hand);
            }
            return CompoundEventResult.<ItemStack>pass();
        });

        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, direction) -> {
            if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
                return onIncidentBlockInteraction(sp, hand, pos);
            }
            return EventResult.pass();
        });

        BlockEvent.PLACE.register((level, pos, state, placer) -> {
            if (placer instanceof ServerPlayer sp && !level.isClientSide()) {
                return onIncidentBlockPlace(sp, pos, state);
            }
            return EventResult.pass();
        });

        BlockEvent.BREAK.register((level, pos, state, player, xp) -> {
            if (!level.isClientSide() && player != null) {
                QuestTracker.onBlockBroken(player, state);
            }
            return EventResult.pass();
        });

        InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) -> {
            // Checked first, or a villager would open its trades instead.
            ItemStack charm = player.getItemInHand(hand);
            if (charm.is(ModItems.OMAMORI.get()) && entity instanceof LivingEntity mob
                    && mob.getType().is(Believers.TAG)) {
                if (player instanceof ServerPlayer sp) {
                    OmamoriItem.offer(sp, mob, charm);
                }
                return EventResult.interruptTrue();
            }
            if (charm.is(ModItems.OMAMORI.get()) && entity instanceof Player asked) {
                if (player instanceof ServerPlayer sp && asked instanceof ServerPlayer askedPlayer) {
                    Followers.offer(sp, askedPlayer);
                }
                return EventResult.interruptTrue();
            }
            // Vanilla unlocks two trades per level, the receptionist should always show all five.
            if (player instanceof ServerPlayer && entity instanceof Villager villager) {
                GuildReceptionistOfferSync.sync(villager);
            }
            // The player clicked on has a say too (creraces:on_interacted_with).
            if (player instanceof ServerPlayer && hand == InteractionHand.MAIN_HAND
                    && entity instanceof Player clicked) {
                ItemStack held = player.getItemInHand(hand);
                boolean cancel = false;
                for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(clicked)) {
                    cancel |= trait.onInteractedWith(clicked, player, held);
                }
                if (cancel) {
                    return EventResult.interruptFalse();
                }
            }
            // The click comes through once per hand
            if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND
                    && entity instanceof LivingEntity target) {
                return onIncidentEntityInteraction(sp, target);
            }
            return EventResult.pass();
        });
    }

    private static boolean isFairyRealm(ResourceKey<Level> dimension) {
        return dimension.equals(ModWorldgen.FAIRY_REALM);
    }

    private static boolean isPlayerLocked(ServerPlayer player) {
        var stunned = ModMobEffects.STUNNED;
        if (stunned != null && player.hasEffect(stunned)) {
            return true;
        }
        if (CreRacesConfig.FORCED_SELECTION.get()) {
            return !DataUtils.getVariables(player).map(IPlayerVariables::hasChosenRace).orElse(true);
        }
        return false;
    }

    private static CompoundEventResult<ItemStack> onIncidentInteraction(ServerPlayer player, InteractionHand hand) {
        if (isPlayerLocked(player)) {
            return CompoundEventResult.interruptTrue(player.getItemInHand(hand));
        }

        ItemStack stack = player.getItemInHand(hand);
        boolean handled = TraitDispatch.runUntilTrue("onIncidentInteraction", player,
                trait -> trait.onInteraction(player, stack));
        if (handled) {
            return CompoundEventResult.interruptTrue(stack);
        }
        return CompoundEventResult.pass();
    }

    private static EventResult onIncidentBlockInteraction(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        if (isPlayerLocked(player)) {
            return EventResult.interruptTrue();
        }

        BlockState state = player.level().getBlockState(pos);
        boolean handled = TraitDispatch.runUntilTrue("onIncidentBlockInteraction", player,
                trait -> trait.onBlockInteraction(player, pos, state));
        if (handled) {
            return EventResult.interruptTrue();
        }
        return EventResult.pass();
    }

    private static EventResult onIncidentEntityInteraction(ServerPlayer player, LivingEntity target) {
        if (isPlayerLocked(player)) {
            return EventResult.interruptTrue();
        }
        boolean handled = TraitDispatch.runUntilTrue("onIncidentEntityInteraction", player,
                trait -> trait.onEntityInteraction(player, target));
        return handled ? EventResult.interruptTrue() : EventResult.pass();
    }

    private static EventResult onIncidentBlockPlace(ServerPlayer player, BlockPos pos, BlockState state) {
        if (isPlayerLocked(player)) {
            return EventResult.interruptTrue();
        }

        boolean handled = TraitDispatch.runUntilTrue("onIncidentBlockPlace", player,
                trait -> trait.onBlockPlace(player, pos, state));
        if (handled) {
            return EventResult.interruptTrue();
        }
        return EventResult.pass();
    }

    /** Called from LivingEntityMixin after the damage is applied, so blocked hits never get here. */
    public static void onHitLanded(LivingEntity victim, DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer player) {
            onIncidentAttack(player, victim, source, amount);
        }
        ProjectileHooks.onHurt(victim, source, amount);
        GlobalDispatcher.onLivingHurt(victim, source);
    }

    private static void onIncidentAttack(ServerPlayer player, LivingEntity victim, DamageSource source, float amount) {
        if (DamageGuard.isProcessing()) {
            return;
        }

        // PlayerMixin already cancels attacks from locked players, this catches the rest
        if (isPlayerLocked(player)) {
            return;
        }

        DamageGuard.setProcessing(true);
        try {
            TraitDispatch.runVoid("onIncidentAttack", player, trait -> trait.onHit(player, victim, source, amount));
        } finally {
            DamageGuard.setProcessing(false);
        }
    }

    /** Runs before the respawn resets the player's data. */
    private static void onIncidentDeath(ServerPlayer player, DamageSource source) {
        TraitDispatch.runVoid("onIncidentDeath", player, trait -> trait.onDeath(player, source));
        Race race = DataUtils.getVariables(player).map(vars -> RaceRegistry.get(vars.getRace())).orElse(null);
        if (race != null) {
            RaceIncidents.spawnOnDeath(player, race);
        }
    }

    private static void onIncidentVictory(ServerPlayer killer, LivingEntity victim) {
        QuestTracker.onPlayerKill(killer, victim);
        TraitDispatch.runVoid("onIncidentVictory", killer, trait -> trait.onKill(killer, victim));

        // Illagers carry a little coin. Taxing works on loot drops instead, see TaxingDrops.
        if (CreRacesConfig.COIN_DROP_ENABLED.get() && victim instanceof AbstractIllager
                && killer.getRandom().nextFloat() < 0.2f) {
            // A Dime one time in five, otherwise a Penny.
            Item coin = killer.getRandom().nextFloat() < 0.2f ? ModItems.DIME.get() : ModItems.PENNY.get();
            victim.spawnAtLocation(new ItemStack(coin));
        }
    }

    private static void onIncidentPickup(ServerPlayer player, ItemStack stack, @Nullable LivingEntity thrower) {
        QuestTracker.recheckCollectProgress(player);
        TraitDispatch.runVoid("onIncidentPickup", player, trait -> trait.onItemPickup(player, stack, thrower));
    }

    private static void onIncidentBegin(ServerPlayer player) {
        AttributeIncidents.eikiJudgment(player);

        // Kicked from a team while offline
        RaceTeamManager.handlePlayerJoin(player);

        // Race elements have to be re-applied on every login
        RaceIncidents.refreshPlayer(player);
        // Also on login, for races chosen before the advancement existed
        DataUtils.getVariables(player).filter(vars -> vars.hasChosenRace())
                .ifPresent(vars -> ModTriggers.RACE_CHOSEN.trigger(player, vars.getRace().toString()));

        // refreshPlayer just set the race's own scale, but everyone is full size in the fairy realm
        if (isFairyRealm(player.level().dimension())) {
            // CHANGE_DIMENSION doesn't fire on a direct login, and the client needs ~20 ticks to load in
            prepareFairyRealm(player, player.serverLevel(), 20);
            applyFairyRealmScale(player);
        }
        // Other players are synced in EntityMixin.creraces$syncToNewViewer
    }

    public static void onClientRequestedSync(ServerPlayer player) {
        LOGGER.debug("IncidentResolver: Client {} explicitly requested data sync.", player.getScoreboardName());
        BoundaryHandler.resyncVariables(player, player);

        BoundaryHandler.syncRacesToPlayer(player, RaceManager.createSyncPacket());
        BoundaryHandler.syncAbilitiesToPlayer(player, AbilityManager.createSyncPacket());
        BoundaryHandler.syncItemPowersToPlayer(player, ItemPowerManager.createSyncPacket());
        BoundaryHandler.syncQuestsToPlayer(player, QuestManager.createSyncPacket());
        BoundaryHandler.syncSpellcraftingToPlayer(player, SpellcraftingManager.createSyncPacket());
        BoundaryHandler.syncResearchRecipesToPlayer(player, HexRecipeManager.createSyncPacket());
        BoundaryHandler.sendMiniRules(player);

        RaceTeamManager.handlePlayerJoin(player);
    }

    private static void onIncidentTransition(ServerPlayer player, ResourceKey<Level> oldLevel,
            ResourceKey<Level> newLevel) {
        BoundaryHandler.resyncVariables(player, player);
        ReturnPoint.forgetUnlessIn(player, newLevel);

        if (isFairyRealm(newLevel)) {
            ServerLevel fairyLevel = player.server.getLevel(ModWorldgen.FAIRY_REALM);
            if (fairyLevel != null) {
                // Vanilla sends the overworld's border after this event, so the realm's follows two ticks later
                prepareFairyRealm(player, fairyLevel, 2);
            }
            applyFairyRealmScale(player);
        } else if (isFairyRealm(oldLevel)) {
            RaceIncidents.refreshPlayer(player);
        } else {
            DataUtils.getVariables(player).ifPresent(vars -> {
                Race race = RaceRegistry.get(vars.getRace());
                if (race != null && (race.hasDimensionScale(oldLevel) || race.hasDimensionScale(newLevel))) {
                    RaceIncidents.applyScaleWithDimensionOverride(player, race);
                }
            });
        }
    }

    /** Grows the realm's missing trees and sends its world border to the player. */
    private static void prepareFairyRealm(ServerPlayer player, ServerLevel fairyLevel, int borderDelayTicks) {
        FairyRealmTrees.growAll(fairyLevel);

        // Vanilla copies the overworld's border to every other level, so this is set again each time
        WorldBorder border = fairyLevel.getWorldBorder();
        border.setCenter(0, 0);
        border.setSize(CreRacesConfig.FAIRY_REALM_BORDER_SIZE.get());
        border.setWarningBlocks(20);
        Scheduler.delay(borderDelayTicks, () -> {
            if (player.isRemoved() || player.connection == null) return;
            player.connection.send(new ClientboundInitializeBorderPacket(border));
        });
    }

    private static void applyFairyRealmScale(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            Race race = RaceRegistry.get(vars.getRace());
            if (race != null) {
                RaceIncidents.applyFairyRealmScale(player, race);
            }
        });
    }

    private static void onIncidentClone(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean wasDeath) {
        RaceInventories.of(oldPlayer).moveTo(RaceInventories.of(newPlayer));
        DataUtils.getVariables(oldPlayer).ifPresent(oldVars -> {
            DataUtils.getVariables(newPlayer).ifPresent(newVars -> {
                newVars.deserialize(oldVars.serialize());
                LOGGER.debug("Copied {}'s variables to their new player entity (race {}, death: {})",
                        newPlayer.getScoreboardName(), newVars.getRace(), wasDeath);

                if (wasDeath) {
                    newVars.resetOnDeath();
                }
                RaceIncidents.refreshPlayer(newPlayer);
                BoundaryHandler.resyncVariables(newPlayer, newPlayer);
            });
        });
    }

    private static void onIncidentTick(MinecraftServer server) {
        GlobalDispatcher.onWorldTick(server);

        if (CreRacesConfig.FORCED_SELECTION.get()) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                holdUntilRaceChosen(player);
            }
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ResourceTicker.tick(player);
            ItemPowerTracker.tick(player);
            LevitationShaft.tick(player);
            if (player.tickCount % 300 == 0) {
                QuestTracker.tickQuests(player);
            }
            if (player.tickCount % 20 == 0) {
                QuestTracker.recheckCollectProgress(player);
            }
        }

        Scheduler.tick();
        FairyRealmTrees.tick();
        GlideTracker.tick(server);
        RaceTeamManager.tick(server);
        TerritoryManager.get().tick(server);
        ChannelingManager.tick(server);
    }

    /** Keeps a player without a race invulnerable and stunned. */
    private static void holdUntilRaceChosen(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            if (vars.hasChosenRace()) {
                return;
            }
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 255, false, false, false));
            var stunned = ModMobEffects.STUNNED;
            if (stunned != null) {
                player.addEffect(new MobEffectInstance(stunned, 40, 0, false, false, false));
            }
        });
    }

    public static void onRespawn(ServerPlayer player) {
        LOGGER.debug("IncidentResolver: onRespawn triggered for {}", player.getName().getString());

        RaceIncidents.refreshPlayer(player);

        DataUtils.getVariables(player).ifPresent(vars -> {
            Holder<Attribute> maxMana = ModAttributes.MAX_MANA;
            Holder<Attribute> maxEnergy = ModAttributes.MAX_ENERGY;
            if (maxMana != null) vars.setMana(player.getAttributeValue(maxMana));
            if (maxEnergy != null) vars.setEnergy(player.getAttributeValue(maxEnergy));
            vars.setRage(0);
            vars.setGrit(0);

            TraitDispatch.runVoid("onRespawn", player, trait -> trait.onRespawn(player));

            Race race = RaceRegistry.get(vars.getRace());
            if (race != null && player.getRespawnPosition() == null) {
                teleportToRaceRespawn(player, race);
            }
        });
    }

    /** Sends the player to their race's spawn point if they have no bed or anchor. */
    private static void teleportToRaceRespawn(ServerPlayer player, Race race) {
        double[] pos = race.respawnPos();
        if (pos == null || pos.length < 3) {
            return;
        }
        ServerLevel targetLevel = player.serverLevel();
        if (race.respawnDimension() != null) {
            ServerLevel dimLevel = player.server.getLevel(ResourceKey.create(Registries.DIMENSION,
                    race.respawnDimension()));
            if (dimLevel != null) targetLevel = dimLevel;
        }
        RaceIncidents.teleportToRaceSpot(player, targetLevel, pos[0], pos[1], pos[2]);
    }
}
