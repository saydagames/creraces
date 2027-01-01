package mc.sayda.creraces.network;

import com.google.common.collect.MapMaker;
import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import dev.architectury.utils.GameInstance;
import io.netty.buffer.Unpooled;
import mc.sayda.creraces.block.entity.ResearchTableBlockEntity;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.client.ClientAccess;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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

    /** Without a level the RegistryAccess comes from the connection. */
    private static RegistryFriendlyByteBuf newBuf() {
        Level level = ClientAccess.getLevel();
        RegistryAccess registries;
        if (level != null) {
            registries = level.registryAccess();
        } else {
            var connection = Minecraft.getInstance().getConnection();
            if (connection == null) {
                throw new IllegalStateException("Cannot build an outgoing packet before the client has joined a world.");
            }
            registries = connection.registryAccess();
        }
        return newBuf(registries);
    }

    private static RegistryFriendlyByteBuf newBuf(RegistryAccess registries) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
    }

    public static void init() {
        registerC2S();
        if (Platform.getEnvironment() == Env.SERVER) {
            registerS2C(false);
        }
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
        receive(NetworkManager.Side.C2S, MiniPickPacket.ID, MiniPickPacket::new, MiniPickPacket::handle);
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

    public static void registerS2C() {
        registerS2C(true);
        LOGGER.info("Client network boundaries registered.");
    }

    /**
     * Architectury has to know an S2C id to send it. Clients do that by registering receivers,
     * dedicated servers have to declare it.
     * <p>Handlers can only call static methods of client classes, or a dedicated server would crash
     * loading them.
     */
    private static void registerS2C(boolean withReceivers) {
        receiveS2C(withReceivers, SyncRacesPacket.ID, SyncRacesPacket::new, SyncRacesPacket::handle);
        receiveS2C(withReceivers, SyncAbilitiesPacket.ID, SyncAbilitiesPacket::new, SyncAbilitiesPacket::handle);
        receiveS2C(withReceivers, SyncIncidentPacket.ID, SyncIncidentPacket::new, SyncIncidentPacket::handle);
        receiveS2C(withReceivers, OpenSelectionScreenPacket.ID, OpenSelectionScreenPacket::new,
                OpenSelectionScreenPacket::handle);
        receiveS2C(withReceivers, OpenRaceMenuPacket.ID, OpenRaceMenuPacket::new, OpenRaceMenuPacket::handle);
        receiveS2C(withReceivers, OpenDebugScreenPacket.ID, OpenDebugScreenPacket::new, OpenDebugScreenPacket::handle);
        receiveS2C(withReceivers, OpenMirrorScreenPacket.ID, OpenMirrorScreenPacket::new,
                OpenMirrorScreenPacket::handle);
        receiveS2C(withReceivers, OpenSkillWheelPacket.ID, OpenSkillWheelPacket::new, OpenSkillWheelPacket::handle);
        receiveS2C(withReceivers, OpenHUDEditorPacket.ID, OpenHUDEditorPacket::new, OpenHUDEditorPacket::handle);
        receiveS2C(withReceivers, OpenTeamScreenPacket.ID, OpenTeamScreenPacket::new, OpenTeamScreenPacket::handle);
        receiveS2C(withReceivers, TeamUpdatePacket.ID, TeamUpdatePacket::new, TeamUpdatePacket::handle);
        receiveS2C(withReceivers, ShowItemAnimationPacket.ID, ShowItemAnimationPacket::new,
                ShowItemAnimationPacket::handle);
        receiveS2C(withReceivers, ShowToastPacket.ID, ShowToastPacket::new, ShowToastPacket::handle);
        receiveS2C(withReceivers, ClearRemoteCachePacket.ID, ClearRemoteCachePacket::new,
                ClearRemoteCachePacket::handle);
        receiveS2C(withReceivers, SyncBeamPacket.ID, SyncBeamPacket::new, SyncBeamPacket::handle);
        receiveS2C(withReceivers, SyncAnimationPacket.ID, SyncAnimationPacket::new, SyncAnimationPacket::handle);
        receiveS2C(withReceivers, SyncTetherPacket.ID, SyncTetherPacket::new, SyncTetherPacket::handle);
        receiveS2C(withReceivers, StopSoundPacket.ID, StopSoundPacket::new, StopSoundPacket::handle);
        receiveS2C(withReceivers, OpenClanManagePacket.ID, OpenClanManagePacket::new, OpenClanManagePacket::handle);
        receiveS2C(withReceivers, OpenTerritoryMapPacket.ID, OpenTerritoryMapPacket::new,
                OpenTerritoryMapPacket::handle);
        receiveS2C(withReceivers, ClaimResponsePacket.ID, ClaimResponsePacket::new, ClaimResponsePacket::handle);
        receiveS2C(withReceivers, TerritoryDataPacket.ID, TerritoryDataPacket::new, TerritoryDataPacket::handle);
        receiveS2C(withReceivers, TerrainSamplePacket.ID, TerrainSamplePacket::new, TerrainSamplePacket::handle);
        receiveS2C(withReceivers, ClanUpdatePacket.ID, ClanUpdatePacket::new, ClanUpdatePacket::handle);
        receiveS2C(withReceivers, SyncGamerulePacket.ID, SyncGamerulePacket::new, SyncGamerulePacket::handle);
        receiveS2C(withReceivers, MiniRulesPacket.ID, MiniRulesPacket::new, MiniRulesPacket::handle);
        receiveS2C(withReceivers, SyncHexGridPacket.ID, SyncHexGridPacket::new, SyncHexGridPacket::handle);
        receiveS2C(withReceivers, ResearchResultPacket.ID, ResearchResultPacket::new, ResearchResultPacket::handle);
        receiveS2C(withReceivers, ChalkDrawingDonePacket.ID, ChalkDrawingDonePacket::new,
                ChalkDrawingDonePacket::handle);
        receiveS2C(withReceivers, SyncQuestsPacket.ID, SyncQuestsPacket::new, SyncQuestsPacket::handle);
        receiveS2C(withReceivers, SyncItemPowersPacket.ID, SyncItemPowersPacket::new, SyncItemPowersPacket::handle);
        receiveS2C(withReceivers, SyncSpellcraftingPacket.ID, SyncSpellcraftingPacket::new,
                SyncSpellcraftingPacket::handle);
        receiveS2C(withReceivers, SyncResearchRecipesPacket.ID, SyncResearchRecipesPacket::new,
                SyncResearchRecipesPacket::handle);
        receiveS2C(withReceivers, SyncRecipesPacket.ID, SyncRecipesPacket::new, SyncRecipesPacket::handle);
        receiveS2C(withReceivers, QuestBoardStateSyncPacket.ID, QuestBoardStateSyncPacket::new,
                QuestBoardStateSyncPacket::handle);
        receiveS2C(withReceivers, ShopOffersPacket.ID, ShopOffersPacket::new, ShopOffersPacket::handle);
        receiveS2C(withReceivers, WaypointOfferPacket.ID, WaypointOfferPacket::new, WaypointOfferPacket::handle);
        receiveS2C(withReceivers, GateBuiltPacket.ID, GateBuiltPacket::new, GateBuiltPacket::handle);
        receiveS2C(withReceivers, FollowOfferPacket.ID, FollowOfferPacket::new, FollowOfferPacket::handle);
        receiveS2C(withReceivers, SyncPossessionPacket.ID, SyncPossessionPacket::new, SyncPossessionPacket::handle);
        receiveS2C(withReceivers, PossessionInputPacket.ID, PossessionInputPacket::new, PossessionInputPacket::handle);
        receiveS2C(withReceivers, PossessedBodyMovePacket.CORRECTION_ID, PossessedBodyMovePacket::new,
                PossessedBodyMovePacket::handleCorrection);
        receiveS2C(withReceivers, PossessionStrugglePacket.ID, PossessionStrugglePacket::new,
                PossessionStrugglePacket::handle);
    }

    /** {@code decoder} reads the packet, {@code handler} is its handle(Supplier&lt;PacketContext&gt;). */
    private static <P> void receive(NetworkManager.Side side, Identifier id, Function<FriendlyByteBuf, P> decoder,
            BiConsumer<P, Supplier<NetworkManager.PacketContext>> handler) {
        NetworkManager.registerReceiver(side, id, (buf, context) -> handler.accept(decoder.apply(buf), () -> context));
    }

    private static <P> void receiveS2C(boolean withReceivers, Identifier id, Function<FriendlyByteBuf, P> decoder,
            BiConsumer<P, Supplier<NetworkManager.PacketContext>> handler) {
        if (withReceivers) {
            receive(NetworkManager.Side.S2C, id, decoder, handler);
        } else {
            NetworkManager.registerS2CPayloadType(id);
        }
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

    public static void sendMiniPick(MiniPickPacket pkt) {
        sendToServer(MiniPickPacket.ID, pkt::encode);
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
            player.sendOverlayMessage(Component.translatable("msg.creraces.teams_by_ftb"));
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

    public static void syncRecipesToPlayer(ServerPlayer player, SyncRecipesPacket pkt) {
        send(player, SyncRecipesPacket.ID, pkt::encode);
    }

    public static void sendMiniRules(ServerPlayer player) {
        send(player, MiniRulesPacket.ID, new MiniRulesPacket(ScaledMining.Rules.fromConfig())::encode);
    }

    public static void sendIncidentToPlayer(Player player, SyncIncidentPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncIncidentPacket.ID, pkt::encode);
        }
    }

    public static void sendItemAnimation(ServerPlayer player, Identifier itemId) {
        send(player, ShowItemAnimationPacket.ID, new ShowItemAnimationPacket(itemId)::encode);
    }

    public static void sendToast(ServerPlayer player, Component title, Component description, Identifier icon,
            int duration) {
        send(player, ShowToastPacket.ID, new ShowToastPacket(title, description, icon, duration)::encode);
    }

    public static void sendStopSound(ServerPlayer player, Identifier soundId, SoundSource source) {
        send(player, StopSoundPacket.ID, new StopSoundPacket(soundId, source)::encode);
    }

    public static void broadcastStopSound(Player player, Identifier soundId, SoundSource source) {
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
            for (String key : current.keySet()) {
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
    public static void sendToTrackers(Player entity, Identifier id, Consumer<FriendlyByteBuf> encoder) {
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

    private static void sendToServer(Identifier id, Consumer<FriendlyByteBuf> encoder) {
        RegistryFriendlyByteBuf buf = newBuf();
        encoder.accept(buf);
        NetworkManager.sendToServer(id, buf);
    }

    public static void sendToAll(MinecraftServer server, Identifier id, Consumer<FriendlyByteBuf> encoder) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player, id, encoder);
        }
    }

    private static void send(ServerPlayer player, Identifier id, Consumer<FriendlyByteBuf> encoder) {
        RegistryFriendlyByteBuf buf = newBuf(player.registryAccess());
        encoder.accept(buf);
        NetworkManager.sendToPlayer(player, id, buf);
    }

    private static void sendToAll(Identifier id, Consumer<FriendlyByteBuf> encoder) {
        MinecraftServer server = GameInstance.getServer();
        if (server != null) {
            sendToAll(server, id, encoder);
        }
    }
}
