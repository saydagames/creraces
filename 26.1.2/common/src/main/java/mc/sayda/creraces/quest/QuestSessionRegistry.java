package mc.sayda.creraces.quest;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quest state of players that isn't saved. Cleared when they disconnect or the server stops.
 * <ul>
 * <li>ABANDONED: abandoned or expired quests. QuestScrollItem.sweepAbandoned removes their scrolls,
 * also ones that turn up later.</li>
 * <li>COOLDOWN_UNTIL_DAY: the day an abandoned or expired quest can be taken again, after its own
 * duration.</li>
 * <li>BOARD_DAY and BOARD_SLOTS: the Quest Board's offers for the day.</li>
 * </ul>
 */
public final class QuestSessionRegistry {
    private static final Map<UUID, Set<Identifier>> ABANDONED = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<Identifier, Long>> COOLDOWN_UNTIL_DAY = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> BOARD_DAY = new ConcurrentHashMap<>();
    private static final Map<UUID, List<Identifier>> BOARD_SLOTS = new ConcurrentHashMap<>();

    private QuestSessionRegistry() {
    }

    /** So the next world starts without them. */
    public static void clearAll() {
        ABANDONED.clear();
        COOLDOWN_UNTIL_DAY.clear();
        BOARD_DAY.clear();
        BOARD_SLOTS.clear();
    }

    /** The board's offers for {@code currentDay}, or null if they weren't picked yet. */
    public static List<Identifier> getBoardSlots(UUID player, long currentDay) {
        Long day = BOARD_DAY.get(player);
        if (day == null || day != currentDay) return null;
        return BOARD_SLOTS.get(player);
    }

    public static void setBoardSlots(UUID player, long currentDay, List<Identifier> slots) {
        BOARD_DAY.put(player, currentDay);
        BOARD_SLOTS.put(player, List.copyOf(slots));
    }

    public static void markAbandoned(UUID player, Identifier questId) {
        ABANDONED.computeIfAbsent(player, k -> ConcurrentHashMap.newKeySet()).add(questId);
    }

    public static boolean isAbandoned(UUID player, Identifier questId) {
        Set<Identifier> set = ABANDONED.get(player);
        return set != null && set.contains(questId);
    }

    /** When the quest is taken again, or its new scroll would be removed too. */
    public static void clearAbandoned(UUID player, Identifier questId) {
        Set<Identifier> set = ABANDONED.get(player);
        if (set != null) set.remove(questId);
    }

    /** Blocks the quest until the given day. */
    public static void startCooldown(UUID player, Identifier questId, long untilDay) {
        COOLDOWN_UNTIL_DAY.computeIfAbsent(player, k -> new ConcurrentHashMap<>()).put(questId, untilDay);
    }

    public static boolean isOnCooldown(UUID player, Identifier questId, long currentDay) {
        Map<Identifier, Long> map = COOLDOWN_UNTIL_DAY.get(player);
        if (map == null) return false;
        Long until = map.get(questId);
        return until != null && currentDay < until;
    }

    /** Called when the player disconnects. */
    public static void clearPlayer(UUID player) {
        ABANDONED.remove(player);
        COOLDOWN_UNTIL_DAY.remove(player);
        BOARD_DAY.remove(player);
        BOARD_SLOTS.remove(player);
    }
}
