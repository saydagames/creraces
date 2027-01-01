package mc.sayda.creraces.network;

import com.google.common.collect.MapMaker;
import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.GameInstance;
import io.netty.buffer.Unpooled;
import mc.sayda.creraces.block.entity.ResearchTableBlockEntity;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Registers and sends all of the mod's packets. */
@SuppressWarnings("null")
public class BoundaryHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Consumer<FriendlyByteBuf> NO_PAYLOAD = buf -> {
    };

    private static FriendlyByteBuf newBuf() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    public static void init() {
        registerC2S();
        LOGGER.info("Server network boundaries registered.");
    }

    public static void registerC2S() {
        receive(NetworkManager.Side.C2S, EquipAbilityPacket.ID, EquipAbilityPacket::new, EquipAbilityPacket::handle);
        receive(NetworkManager.Side.C2S, SetRacePacket.ID, SetRacePacket::new, SetRacePacket::handle);
        receive(NetworkManager.Side.C2S, CastAbilityPacket.ID, CastAbilityPacket::new, CastAbilityPacket::handle);
        receive(NetworkManager.Side.C2S, PossessionInputPacket.CONTROL_ID, PossessionInputPacket::new,
                PossessionInputPacket::handleControls);
        receive(NetworkManager.Side.C2S, PossessedBodyMovePacket.ID, PossessedBodyMovePacket::new,
                PossessedBodyMovePacket::handleMove);
        receive(NetworkManager.Side.C2S, StruggleAttemptPacket.ID, StruggleAttemptPacket::new,
                StruggleAttemptPacket::handle);
        receive(NetworkManager.Side.C2S, SetCustomizationPacket.ID, SetCustomizationPacket::new,
                SetCustomizationPacket::handle);
        receive(NetworkManager.Side.C2S, OpenEssenceBeltPacket.ID, OpenEssenceBeltPacket::new,
                OpenEssenceBeltPacket::handle);
        receive(NetworkManager.Side.C2S, RequestMirrorPacket.ID, RequestMirrorPacket::new, RequestMirrorPacket::handle);
        receive(NetworkManager.Side.C2S, TeamRequestPacket.ID, TeamRequestPacket::new, TeamRequestPacket::handle);
        receive(NetworkManager.Side.C2S, RequestSyncPacket.ID, RequestSyncPacket::new, RequestSyncPacket::handle);
        receive(NetworkManager.Side.C2S, DebugActionPacket.ID, DebugActionPacket::new, DebugActionPacket::handle);
        receive(NetworkManager.Side.C2S, MiniPlacePacket.ID, MiniPlacePacket::new, MiniPlacePacket::handle);
        receive(NetworkManager.Side.C2S, MiniRemovePacket.ID, MiniRemovePacket::new, MiniRemovePacket::handle);
        receive(NetworkManager.Side.C2S, MiniUsePacket.ID, MiniUsePacket::new, MiniUsePacket::handle);
        receive(NetworkManager.Side.C2S, UpdateGStatePacket.ID, UpdateGStatePacket::new, UpdateGStatePacket::handle);
        receive(NetworkManager.Side.C2S, FollowAnswerPacket.ID, FollowAnswerPacket::new, FollowAnswerPacket::handle);
        receive(NetworkManager.Side.C2S, DoubleJumpPacket.ID, DoubleJumpPacket::new, DoubleJumpPacket::handle);
        receive(NetworkManager.Side.C2S, KeyPressPacket.ID, KeyPressPacket::new, KeyPressPacket::handle);
        receive(NetworkManager.Side.C2S, ClaimChunkPacket.ID, ClaimChunkPacket::new, ClaimChunkPacket::handle);
        receive(NetworkManager.Side.C2S, ClanActionPacket.ID, ClanActionPacket::new, ClanActionPacket::handle);
        receive(NetworkManager.Side.C2S, RequestTerritoryDataPacket.ID, RequestTerritoryDataPacket::new,
                RequestTerritoryDataPacket::handle);
        receive(NetworkManager.Side.C2S, PlaceEssencePacket.ID, PlaceEssencePacket::new, PlaceEssencePacket::handle);
        receive(NetworkManager.Side.C2S, RemoveEssencePacket.ID, RemoveEssencePacket::new, RemoveEssencePacket::handle);
        receive(NetworkManager.Side.C2S, CraftScrollPacket.ID, CraftScrollPacket::new, CraftScrollPacket::handle);
        receive(NetworkManager.Side.C2S, TakeQuestPacket.ID, TakeQuestPacket::new, TakeQuestPacket::handle);
        receive(NetworkManager.Side.C2S, AbandonQuestPacket.ID, AbandonQuestPacket::new, AbandonQuestPacket::handle);
        receive(NetworkManager.Side.C2S, ShopBuyPacket.ID, ShopBuyPacket::new, ShopBuyPacket::handle);
        receive(NetworkManager.Side.C2S, WriteSpellPacket.ID, WriteSpellPacket::new, WriteSpellPacket::handle);
        receive(NetworkManager.Side.C2S, CastSpellPacket.ID, CastSpellPacket::new, CastSpellPacket::handle);
        receive(NetworkManager.Side.C2S, ChalkStrokePacket.ID, ChalkStrokePacket::new, ChalkStrokePacket::handle);
        receive(NetworkManager.Side.C2S, ChalkActionPacket.ID, ChalkActionPacket::new, ChalkActionPacket::handle);
        receive(NetworkManager.Side.C2S, GestureTracePacket.ID, GestureTracePacket::new, GestureTracePacket::handle);
        receive(NetworkManager.Side.C2S, ForgetSpellPacket.ID, ForgetSpellPacket::new, ForgetSpellPacket::handle);
        receive(NetworkManager.Side.C2S, SpendSpellPointPacket.ID, SpendSpellPointPacket::new,
                SpendSpellPointPacket::handle);
        receive(NetworkManager.Side.C2S, ShareWaypointPacket.ID, ShareWaypointPacket::new, ShareWaypointPacket::handle);
    }

    /** Handlers can only call static methods of client classes, or a dedicated server would crash loading them. */
    public static void registerS2C() {
        receive(NetworkManager.Side.S2C, SyncRacesPacket.ID, SyncRacesPacket::new, SyncRacesPacket::handle);
        receive(NetworkManager.Side.S2C, SyncAbilitiesPacket.ID, SyncAbilitiesPacket::new, SyncAbilitiesPacket::handle);
        receive(NetworkManager.Side.S2C, SyncIncidentPacket.ID, SyncIncidentPacket::new, SyncIncidentPacket::handle);
        receive(NetworkManager.Side.S2C, OpenSelectionScreenPacket.ID, OpenSelectionScreenPacket::new,
                OpenSelectionScreenPacket::handle);
        receive(NetworkManager.Side.S2C, OpenRaceMenuPacket.ID, OpenRaceMenuPacket::new, OpenRaceMenuPacket::handle);
        receive(NetworkManager.Side.S2C, OpenDebugScreenPacket.ID, OpenDebugScreenPacket::new,
                OpenDebugScreenPacket::handle);
        receive(NetworkManager.Side.S2C, OpenMirrorScreenPacket.ID, OpenMirrorScreenPacket::new,
                OpenMirrorScreenPacket::handle);
        receive(NetworkManager.Side.S2C, OpenSkillWheelPacket.ID, OpenSkillWheelPacket::new,
                OpenSkillWheelPacket::handle);
        receive(NetworkManager.Side.S2C, OpenHUDEditorPacket.ID, OpenHUDEditorPacket::new, OpenHUDEditorPacket::handle);
        receive(NetworkManager.Side.S2C, OpenTeamScreenPacket.ID, OpenTeamScreenPacket::new,
                OpenTeamScreenPacket::handle);
        receive(NetworkManager.Side.S2C, TeamUpdatePacket.ID, TeamUpdatePacket::new, TeamUpdatePacket::handle);
        receive(NetworkManager.Side.S2C, ShowItemAnimationPacket.ID, ShowItemAnimationPacket::new,
                ShowItemAnimationPacket::handle);
        receive(NetworkManager.Side.S2C, ShowToastPacket.ID, ShowToastPacket::new, ShowToastPacket::handle);
        receive(NetworkManager.Side.S2C, ClearRemoteCachePacket.ID, ClearRemoteCachePacket::new,
                ClearRemoteCachePacket::handle);
        receive(NetworkManager.Side.S2C, SyncBeamPacket.ID, SyncBeamPacket::new, SyncBeamPacket::handle);
        receive(NetworkManager.Side.S2C, SyncAnimationPacket.ID, SyncAnimationPacket::new, SyncAnimationPacket::handle);
        receive(NetworkManager.Side.S2C, SyncTetherPacket.ID, SyncTetherPacket::new, SyncTetherPacket::handle);
        receive(NetworkManager.Side.S2C, StopSoundPacket.ID, StopSoundPacket::new, StopSoundPacket::handle);
        receive(NetworkManager.Side.S2C, OpenClanManagePacket.ID, OpenClanManagePacket::new,
                OpenClanManagePacket::handle);
        receive(NetworkManager.Side.S2C, OpenTerritoryMapPacket.ID, OpenTerritoryMapPacket::new,
                OpenTerritoryMapPacket::handle);
        receive(NetworkManager.Side.S2C, ClaimResponsePacket.ID, ClaimResponsePacket::new, ClaimResponsePacket::handle);
        receive(NetworkManager.Side.S2C, TerritoryDataPacket.ID, TerritoryDataPacket::new, TerritoryDataPacket::handle);
        receive(NetworkManager.Side.S2C, TerrainSamplePacket.ID, TerrainSamplePacket::new, TerrainSamplePacket::handle);
        receive(NetworkManager.Side.S2C, ClanUpdatePacket.ID, ClanUpdatePacket::new, ClanUpdatePacket::handle);
        receive(NetworkManager.Side.S2C, SyncGamerulePacket.ID, SyncGamerulePacket::new, SyncGamerulePacket::handle);
        receive(NetworkManager.Side.S2C, MiniRulesPacket.ID, MiniRulesPacket::new, MiniRulesPacket::handle);
        receive(NetworkManager.Side.S2C, SyncHexGridPacket.ID, SyncHexGridPacket::new, SyncHexGridPacket::handle);
        receive(NetworkManager.Side.S2C, ResearchResultPacket.ID, ResearchResultPacket::new,
                ResearchResultPacket::handle);
        receive(NetworkManager.Side.S2C, ChalkDrawingDonePacket.ID, ChalkDrawingDonePacket::new,
                ChalkDrawingDonePacket::handle);
        receive(NetworkManager.Side.S2C, SyncQuestsPacket.ID, SyncQuestsPacket::new, SyncQuestsPacket::handle);
        receive(NetworkManager.Side.S2C, SyncItemPowersPacket.ID, SyncItemPowersPacket::new,
                SyncItemPowersPacket::handle);
        receive(NetworkManager.Side.S2C, SyncSpellcraftingPacket.ID, SyncSpellcraftingPacket::new,
                SyncSpellcraftingPacket::handle);
        receive(NetworkManager.Side.S2C, SyncResearchRecipesPacket.ID, SyncResearchRecipesPacket::new,
                SyncResearchRecipesPacket::handle);
        receive(NetworkManager.Side.S2C, QuestBoardStateSyncPacket.ID, QuestBoardStateSyncPacket::new,
                QuestBoardStateSyncPacket::handle);
        receive(NetworkManager.Side.S2C, ShopOffersPacket.ID, ShopOffersPacket::new, ShopOffersPacket::handle);
        receive(NetworkManager.Side.S2C, WaypointOfferPacket.ID, WaypointOfferPacket::new, WaypointOfferPacket::handle);
        receive(NetworkManager.Side.S2C, GateBuiltPacket.ID, GateBuiltPacket::new, GateBuiltPacket::handle);
        receive(NetworkManager.Side.S2C, FollowOfferPacket.ID, FollowOfferPacket::new, FollowOfferPacket::handle);
        receive(NetworkManager.Side.S2C, SyncPossessionPacket.ID, SyncPossessionPacket::new,
                SyncPossessionPacket::handle);
        receive(NetworkManager.Side.S2C, PossessionInputPacket.ID, PossessionInputPacket::new,
                PossessionInputPacket::handle);
        receive(NetworkManager.Side.S2C, PossessedBodyMovePacket.CORRECTION_ID, PossessedBodyMovePacket::new,
                PossessedBodyMovePacket::handleCorrection);
        receive(NetworkManager.Side.S2C, PossessionStrugglePacket.ID, PossessionStrugglePacket::new,
                PossessionStrugglePacket::handle);

        LOGGER.info("Client network boundaries registered.");
    }

    /** {@code decoder} reads the packet, {@code handler} is its handle(Supplier&lt;PacketContext&gt;). */
    private static <P> void receive(NetworkManager.Side side, ResourceLocation id, Function<FriendlyByteBuf, P> decoder,
            BiConsumer<P, Supplier<NetworkManager.PacketContext>> handler) {
        NetworkManager.registerReceiver(side, id, (buf, context) -> handler.accept(decoder.apply(buf), () -> context));
    }

    // Client to server

    public static void sendSetRace(SetRacePacket pkt) {
        sendToServer(SetRacePacket.ID, pkt::encode);
    }

    public static void sendShareWaypoint(ShareWaypointPacket pkt) {
        sendToServer(ShareWaypointPacket.ID, pkt::encode);
    }

    public static void sendTeamRequest(TeamRequestPacket pkt) {
        sendToServer(TeamRequestPacket.ID, pkt::encode);
    }

    public static void sendSyncRequest() {
        sendToServer(RequestSyncPacket.ID, NO_PAYLOAD);
    }

    public static void sendEquipAbility(EquipAbilityPacket pkt) {
        sendToServer(EquipAbilityPacket.ID, pkt::encode);
    }

    public static void sendCastAbility(CastAbilityPacket pkt) {
        sendToServer(CastAbilityPacket.ID, pkt::encode);
    }

    public static void sendBodyMove(PossessedBodyMovePacket pkt) {
        sendToServer(PossessedBodyMovePacket.ID, pkt::encode);
    }

    public static void sendStruggleAttempt(StruggleAttemptPacket pkt) {
        sendToServer(StruggleAttemptPacket.ID, pkt::encode);
    }

    public static void sendPossessionControls(PossessionInputPacket pkt) {
        sendToServer(PossessionInputPacket.CONTROL_ID, pkt::encode);
    }

    public static void sendSetCustomization(SetCustomizationPacket pkt) {
        sendToServer(SetCustomizationPacket.ID, pkt::encode);
    }

    public static void sendOpenEssenceBelt() {
        sendToServer(OpenEssenceBeltPacket.ID, NO_PAYLOAD);
    }

    public static void sendRequestMirror(boolean onlyIfCarried) {
        sendToServer(RequestMirrorPacket.ID, new RequestMirrorPacket(onlyIfCarried)::encode);
    }

    public static void sendGStateUpdate(int gState, int preference) {
        sendToServer(UpdateGStatePacket.ID, new UpdateGStatePacket(gState, preference)::encode);
    }

    public static void sendFollowAnswer(UUID owner, boolean accepted) {
        sendToServer(FollowAnswerPacket.ID, new FollowAnswerPacket(owner, accepted)::encode);
    }

    public static void sendDoubleJump() {
        sendToServer(DoubleJumpPacket.ID, NO_PAYLOAD);
    }

    public static void sendKeyPress(String traitId) {
        sendToServer(KeyPressPacket.ID, new KeyPressPacket(traitId)::encode);
    }

    public static void sendDebugAction(String action, String key, String value) {
        sendToServer(DebugActionPacket.ID, new DebugActionPacket(action, key, value)::encode);
    }

    public static void sendMiniPlace(MiniPlacePacket pkt) {
        sendToServer(MiniPlacePacket.ID, pkt::encode);
    }

    public static void sendMiniRemove(MiniRemovePacket pkt) {
        sendToServer(MiniRemovePacket.ID, pkt::encode);
    }

    public static void sendMiniUse(MiniUsePacket pkt) {
        sendToServer(MiniUsePacket.ID, pkt::encode);
    }

    public static void sendClaimChunk(ClaimChunkPacket pkt) {
        sendToServer(ClaimChunkPacket.ID, pkt::encode);
    }

    public static void sendClanAction(ClanActionPacket pkt) {
        sendToServer(ClanActionPacket.ID, pkt::encode);
    }

    public static void sendRequestTerritoryData() {
        sendToServer(RequestTerritoryDataPacket.ID, NO_PAYLOAD);
    }

    public static void sendPlaceEssence(PlaceEssencePacket pkt) {
        sendToServer(PlaceEssencePacket.ID, pkt::encode);
    }

    public static void sendRemoveEssence(RemoveEssencePacket pkt) {
        sendToServer(RemoveEssencePacket.ID, pkt::encode);
    }

    public static void sendCraftScroll(CraftScrollPacket pkt) {
        sendToServer(CraftScrollPacket.ID, pkt::encode);
    }

    public static void sendTakeQuest(TakeQuestPacket pkt) {
        sendToServer(TakeQuestPacket.ID, pkt::encode);
    }

    public static void sendAbandonQuest(AbandonQuestPacket pkt) {
        sendToServer(AbandonQuestPacket.ID, pkt::encode);
    }

    public static void sendShopBuy(ShopBuyPacket pkt) {
        sendToServer(ShopBuyPacket.ID, pkt::encode);
    }

    public static void sendCastSpell(CastSpellPacket pkt) {
        sendToServer(CastSpellPacket.ID, pkt::encode);
    }

    public static void sendGestureTrace(GestureTracePacket pkt) {
        sendToServer(GestureTracePacket.ID, pkt::encode);
    }

    public static void sendChalkStroke(ChalkStrokePacket pkt) {
        sendToServer(ChalkStrokePacket.ID, pkt::encode);
    }

    public static void sendChalkAction(ChalkActionPacket pkt) {
        sendToServer(ChalkActionPacket.ID, pkt::encode);
    }

    public static void sendWriteSpell(WriteSpellPacket pkt) {
        sendToServer(WriteSpellPacket.ID, pkt::encode);
    }

    public static void sendForgetSpell(ForgetSpellPacket pkt) {
        sendToServer(ForgetSpellPacket.ID, pkt::encode);
    }

    public static void sendSpendSpellPoint(SpendSpellPointPacket pkt) {
        sendToServer(SpendSpellPointPacket.ID, pkt::encode);
    }

    // Server to client

    public static void sendWaypointOffer(ServerPlayer player, WaypointOfferPacket pkt) {
        send(player, WaypointOfferPacket.ID, pkt::encode);
    }

    public static void sendGateBuilt(ServerPlayer player, GateBuiltPacket pkt) {
        send(player, GateBuiltPacket.ID, pkt::encode);
    }

    public static void sendFollowOffer(ServerPlayer player, FollowOfferPacket pkt) {
        send(player, FollowOfferPacket.ID, pkt::encode);
    }

    public static void sendOpenSelection(ServerPlayer player) {
        send(player, OpenSelectionScreenPacket.ID, NO_PAYLOAD);
    }

    public static void sendOpenRaceMenu(ServerPlayer player) {
        send(player, OpenRaceMenuPacket.ID, NO_PAYLOAD);
    }

    public static void sendOpenDebug(ServerPlayer player) {
        send(player, OpenDebugScreenPacket.ID, NO_PAYLOAD);
    }

    /** Use MirrorAccess.open, which also allows the player to save. */
    public static void sendOpenMirror(ServerPlayer player, boolean colorsLocked, boolean forced) {
        send(player, OpenMirrorScreenPacket.ID, new OpenMirrorScreenPacket(colorsLocked, forced)::encode);
    }

    public static void sendOpenSkillWheel(ServerPlayer player) {
        send(player, OpenSkillWheelPacket.ID, NO_PAYLOAD);
    }

    public static void sendOpenHUDEditor(ServerPlayer player) {
        send(player, OpenHUDEditorPacket.ID, NO_PAYLOAD);
    }

    public static void sendOpenTeamGUI(ServerPlayer player) {
        if (RaceTeamManager.FTB_TEAMS) {
            player.displayClientMessage(Component.translatable("msg.creraces.teams_by_ftb"), true);
            return;
        }
        send(player, OpenTeamScreenPacket.ID, NO_PAYLOAD);
    }

    public static void sendOpenClanManage(ServerPlayer player) {
        send(player, OpenClanManagePacket.ID, NO_PAYLOAD);
    }

    public static void sendOpenTerritoryMap(ServerPlayer player) {
        send(player, OpenTerritoryMapPacket.ID, NO_PAYLOAD);
    }

    public static void sendTeamUpdate(ServerPlayer player, TeamUpdatePacket pkt) {
        send(player, TeamUpdatePacket.ID, pkt::encode);
    }

    public static void syncRacesToPlayer(ServerPlayer player, SyncRacesPacket pkt) {
        pkt.parts().forEach(part -> send(player, SyncRacesPacket.ID, part::encode));
    }

    public static void syncAbilitiesToPlayer(ServerPlayer player, SyncAbilitiesPacket pkt) {
        pkt.parts().forEach(part -> send(player, SyncAbilitiesPacket.ID, part::encode));
    }

    public static void syncQuestsToPlayer(ServerPlayer player, SyncQuestsPacket pkt) {
        pkt.parts().forEach(part -> send(player, SyncQuestsPacket.ID, part::encode));
    }

    public static void syncItemPowersToPlayer(ServerPlayer player, SyncItemPowersPacket pkt) {
        pkt.parts().forEach(part -> send(player, SyncItemPowersPacket.ID, part::encode));
    }

    public static void syncSpellcraftingToPlayer(ServerPlayer player, SyncSpellcraftingPacket pkt) {
        pkt.parts().forEach(part -> send(player, SyncSpellcraftingPacket.ID, part::encode));
    }

    public static void syncResearchRecipesToPlayer(ServerPlayer player, SyncResearchRecipesPacket pkt) {
        pkt.parts().forEach(part -> send(player, SyncResearchRecipesPacket.ID, part::encode));
    }

    public static void sendMiniRules(ServerPlayer player) {
        send(player, MiniRulesPacket.ID, new MiniRulesPacket(ScaledMining.Rules.fromConfig())::encode);
    }

    public static void sendIncidentToPlayer(Player player, SyncIncidentPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncIncidentPacket.ID, pkt::encode);
        }
    }

    public static void sendItemAnimation(ServerPlayer player, ResourceLocation itemId) {
        send(player, ShowItemAnimationPacket.ID, new ShowItemAnimationPacket(itemId)::encode);
    }

    public static void sendToast(ServerPlayer player, Component title, Component description, ResourceLocation icon,
            int duration) {
        send(player, ShowToastPacket.ID, new ShowToastPacket(Component.Serializer.toJson(title),
                Component.Serializer.toJson(description), icon, duration)::encode);
    }

    public static void sendStopSound(ServerPlayer player, ResourceLocation soundId, SoundSource source) {
        send(player, StopSoundPacket.ID, new StopSoundPacket(soundId, source)::encode);
    }

    public static void broadcastStopSound(Player player, ResourceLocation soundId, SoundSource source) {
        sendToTrackers(player, StopSoundPacket.ID, new StopSoundPacket(soundId, source)::encode);
        // sendToTrackers skips the player with a sync distance of 0
        if (player instanceof ServerPlayer sp) {
            sendStopSound(sp, soundId, source);
        }
    }

    public static void sendClaimResponse(ServerPlayer player, ClaimResponsePacket pkt) {
        send(player, ClaimResponsePacket.ID, pkt::encode);
    }

    public static void sendTerritoryData(ServerPlayer player, TerritoryDataPacket pkt) {
        send(player, TerritoryDataPacket.ID, pkt::encode);
    }

    public static void sendTerrainSample(ServerPlayer player, TerrainSamplePacket pkt) {
        send(player, TerrainSamplePacket.ID, pkt::encode);
    }

    public static void sendClanUpdate(ServerPlayer player, ClanUpdatePacket pkt) {
        send(player, ClanUpdatePacket.ID, pkt::encode);
    }

    public static void syncHexGrid(ServerPlayer player, ResearchTableBlockEntity be) {
        send(player, SyncHexGridPacket.ID, new SyncHexGridPacket(be.getHexGrid())::encode);
    }

    public static void sendResearchResult(ServerPlayer player, ResearchResultPacket pkt) {
        send(player, ResearchResultPacket.ID, pkt::encode);
    }

    public static void sendChalkDrawingDone(ServerPlayer player, ChalkDrawingDonePacket pkt) {
        send(player, ChalkDrawingDonePacket.ID, pkt::encode);
    }

    public static void sendQuestBoardSync(ServerPlayer player, QuestBoardStateSyncPacket pkt) {
        send(player, QuestBoardStateSyncPacket.ID, pkt::encode);
    }

    public static void sendShopOffers(ServerPlayer player, ShopOffersPacket pkt) {
        send(player, ShopOffersPacket.ID, pkt::encode);
    }

    public static void broadcastClearCache() {
        sendToAll(ClearRemoteCachePacket.ID, NO_PAYLOAD);
    }

    public static void broadcastSpiritFlameGamerule(boolean value) {
        sendToAll(SyncGamerulePacket.ID, new SyncGamerulePacket(value)::encode);
    }

    // Player variables

    /** Not sent to other players. */
    private static final String[] OWNER_ONLY_KEYS = {
            "coins", "karma", "faith", "raceAge", "cooldowns", "unlockedAbilities", "abilityLevels", "traitTimers",
                    "managedModifiers",
            "hasPocket", "pocketSize", "pocketX", "pocketY", "pocketZ", "pocketSpawnX", "pocketSpawnY", "pocketSpawnZ",
            "pocketIndex", "pocketInvitations", "returnX", "returnY", "returnZ", "returnDim", "spellbook",
            "entitySets" };

    /** How often everything is sent again. */
    private static final int FULL_REFRESH_TICKS = 200;

    /** What {@link #syncOwnChanges} last sent to each player. Weak keys compare by identity. */
    private static final Map<Player, CompoundTag> LAST_OWN_SYNC = new MapMaker().weakKeys().makeMap();

    /** {@code full} includes resources. Other players don't get the owner-only keys. */
    public static void resyncVariables(Player target, Player recipient, boolean fullSync) {
        DataUtils.getVariables(target).ifPresent(vars -> {
            CompoundTag tag = withPersistentData(target, vars.serialize(fullSync));
            if (target != recipient) {
                removeOwnerOnly(tag);
            }
            sendIncidentToPlayer(recipient, new SyncIncidentPacket(target.getUUID(), tag));
        });
    }

    /**
     * Syncs a player's variables to themselves once a second, only what changed. Not resources,
     * which the client predicts.
     */
    public static void syncOwnChanges(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            CompoundTag current = withPersistentData(player, vars.serialize(false));
            CompoundTag last = LAST_OWN_SYNC.put(player, current);
            if (last == null || player.tickCount % FULL_REFRESH_TICKS == 0) {
                sendIncidentToPlayer(player, new SyncIncidentPacket(player.getUUID(), current));
                return;
            }

            CompoundTag changed = new CompoundTag();
            for (String key : current.getAllKeys()) {
                Tag value = current.get(key);
                if (value != null && !value.equals(last.get(key))) {
                    changed.put(key, value);
                }
            }
            if (!changed.isEmpty()) {
                sendIncidentToPlayer(player, new SyncIncidentPacket(player.getUUID(), changed));
            }
        });
    }

    private static CompoundTag withPersistentData(Player player, CompoundTag tag) {
        if (player instanceof IPersistentDataAccessor accessor) {
            CompoundTag persistentData = accessor.creraces$getPersistentData();
            if (!persistentData.isEmpty()) {
                tag.put("creraces:persistent_data", persistentData.copy());
            }
        }
        return tag;
    }

    private static void removeOwnerOnly(CompoundTag tag) {
        for (String key : OWNER_ONLY_KEYS) {
            tag.remove(key);
        }
    }

    /** A full sync. */
    public static void resyncVariables(Player target, Player recipient) {
        resyncVariables(target, recipient, true);
    }

    public static void resyncForAllTrackers(Player player) {
        resyncForAllTrackers(player, true);
    }

    public static void resyncForAllTrackers(Player player, boolean fullSync) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            CompoundTag own = vars.serialize(fullSync);
            CompoundTag shared = own.copy();
            removeOwnerOnly(shared);
            for (ServerPlayer viewer : playersInSyncRange(player)) {
                sendIncidentToPlayer(viewer, new SyncIncidentPacket(player.getUUID(), viewer == player ? own : shared));
            }
        });
    }

    public static void sendBodyCorrection(ServerPlayer player, PossessedBodyMovePacket packet) {
        send(player, PossessedBodyMovePacket.CORRECTION_ID, packet::encode);
    }

    public static void sendStruggle(ServerPlayer player, PossessionStrugglePacket packet) {
        send(player, PossessionStrugglePacket.ID, packet::encode);
    }

    public static void sendPossessionInput(ServerPlayer player, PossessionInputPacket packet) {
        send(player, PossessionInputPacket.ID, packet::encode);
    }

    /** Uses the visual sync distance from the config. */
    public static void sendToTrackers(Player entity, ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        for (ServerPlayer viewer : playersInSyncRange(entity)) {
            send(viewer, id, encoder);
        }
    }

    /** Includes the entity itself if it's a player. */
    private static List<ServerPlayer> playersInSyncRange(Player entity) {
        List<ServerPlayer> viewers = new ArrayList<>();
        if (!(entity.level() instanceof ServerLevel serverLevel))
            return viewers;

        int syncDist = CreRacesConfig.VISUAL_SYNC_DISTANCE.get();
        double syncDistSqr = syncDist * syncDist;

        for (ServerPlayer p : serverLevel.getServer().getPlayerList().getPlayers()) {
            if (p.level().dimension() == entity.level().dimension() && p.distanceToSqr(entity) < syncDistSqr) {
                viewers.add(p);
            }
        }
        return viewers;
    }

    private static void sendToServer(ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        FriendlyByteBuf buf = newBuf();
        encoder.accept(buf);
        NetworkManager.sendToServer(id, buf);
    }

    public static void sendToAll(MinecraftServer server, ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player, id, encoder);
        }
    }

    private static void send(ServerPlayer player, ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        FriendlyByteBuf buf = newBuf();
        encoder.accept(buf);
        NetworkManager.sendToPlayer(player, id, buf);
    }

    private static void sendToAll(ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        MinecraftServer server = GameInstance.getServer();
        if (server != null) {
            sendToAll(server, id, encoder);
        }
    }
}
