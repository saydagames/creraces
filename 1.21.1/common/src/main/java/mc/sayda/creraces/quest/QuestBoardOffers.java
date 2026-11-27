package mc.sayda.creraces.quest;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.engine.WorldState;
import mc.sayda.creraces.item.QuestScrollItem;
import mc.sayda.creraces.world.inventory.QuestBoardMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The quests a Quest Board offers a player. The board block stores nothing: each player has their
 * own layout for the day, kept in QuestSessionRegistry.
 */
public final class QuestBoardOffers {
    public static final int TIERS = 5;
    public static final int PER_TIER = 2;
    public static final int SLOT_COUNT = TIERS * PER_TIER;

    private QuestBoardOffers() {
    }

    /** Opens the board at {@code boardPos} for the player, showing their offers for today. */
    public static void open(ServerPlayer player, BlockPos boardPos) {
        MenuRegistry.openExtendedMenu(player, new BoardMenu(boardPos, computeOfferedIds(player)));
    }

    /**
     * Picks PER_TIER quests per tier for {@code player}. Active quests stay pinned to their
     * slot; cooldown quests are excluded unless there aren't enough alternatives. Locked in
     * per (player, in-world day) via QuestSessionRegistry, so repeat opens reuse the same
     * layout until the next day rolls a fresh one.
     */
    public static List<ResourceLocation> computeOfferedIds(Player player) {
        long currentDay = WorldState.currentDay(player.level());
        List<ResourceLocation> cached = QuestSessionRegistry.getBoardSlots(player.getUUID(), currentDay);
        if (cached != null) return cached;

        List<ResourceLocation> result = new ArrayList<>();

        for (int tier = 1; tier <= TIERS; tier++) {
            final int t = tier;
            List<ResourceLocation> pool = QuestRegistry.getAll().stream()
                    .filter(q -> q.tier() == t)
                    .map(Quest::id)
                    .sorted(Comparator.comparing(ResourceLocation::toString))
                    .collect(Collectors.toCollection(ArrayList::new));

            List<ResourceLocation> chosen = new ArrayList<>();
            for (ResourceLocation id : pool) {
                if (chosen.size() >= PER_TIER) break;
                if (QuestScrollItem.hasActiveScroll(player, id)) chosen.add(id);
            }

            List<ResourceLocation> available = new ArrayList<>(pool);
            available.removeAll(chosen);
            available.removeIf(id -> QuestSessionRegistry.isOnCooldown(player.getUUID(), id, currentDay));
            Collections.shuffle(available);
            for (ResourceLocation id : available) {
                if (chosen.size() >= PER_TIER) break;
                chosen.add(id);
            }

            // Cooldowns emptied the pool below what's needed: fall back to filling with
            // cooldown quests too rather than showing fewer than PER_TIER slots.
            if (chosen.size() < PER_TIER) {
                List<ResourceLocation> fallback = new ArrayList<>(pool);
                fallback.removeAll(chosen);
                Collections.shuffle(fallback);
                for (ResourceLocation id : fallback) {
                    if (chosen.size() >= PER_TIER) break;
                    chosen.add(id);
                }
            }

            result.addAll(chosen);
        }
        QuestSessionRegistry.setBoardSlots(player.getUUID(), currentDay, result);
        return result;
    }

    public static boolean[] computeTaken(Player player, List<ResourceLocation> ids) {
        boolean[] taken = new boolean[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            taken[i] = QuestScrollItem.hasActiveScroll(player, ids.get(i));
        }
        return taken;
    }

    /** Per slot: is the quest on this player's abandon/expiry cooldown (the same check TakeQuestPacket makes). */
    public static boolean[] computeLocked(Player player, List<ResourceLocation> ids) {
        long currentDay = WorldState.currentDay(player.level());
        boolean[] locked = new boolean[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            locked[i] = QuestSessionRegistry.isOnCooldown(player.getUUID(), ids.get(i), currentDay);
        }
        return locked;
    }

    /** One opening of a board. It holds the offers so the server's menu and the client's copy list the same quests. */
    private record BoardMenu(BlockPos boardPos, List<ResourceLocation> offered) implements ExtendedMenuProvider {
        @Override
        public void saveExtraData(FriendlyByteBuf buf) {
            buf.writeBlockPos(boardPos);
            buf.writeVarInt(offered.size());
            for (ResourceLocation id : offered) buf.writeResourceLocation(id);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("container.creraces.quest_board");
        }

        @Override
        public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInv, @Nonnull Player player) {
            return new QuestBoardMenu(syncId, playerInv, boardPos, offered,
                    computeTaken(player, offered), computeLocked(player, offered));
        }
    }
}
