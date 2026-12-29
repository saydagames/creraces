package mc.sayda.creraces.quest;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.item.QuestScrollItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Progress and expiry of quests, stored on their scrolls. A kill, block or item only counts for the
 * first matching scroll in the inventory, hotbar first.
 */
public class QuestTracker {
    private record ActiveScroll<T extends Quest.Objective>(ItemStack stack, Quest quest, T objective) {}

    public static void onPlayerKill(ServerPlayer killer, LivingEntity victim) {
        creditFirst(killer, Quest.KillEntityObjective.class, objective -> objective.matches(victim));
    }

    public static void onBlockBroken(ServerPlayer player, BlockState state) {
        creditFirst(player, Quest.MineBlockObjective.class, objective -> objective.matches(state));
    }

    private static <T extends Quest.Objective> void creditFirst(ServerPlayer player, Class<T> type,
            Predicate<T> matches) {
        for (ActiveScroll<T> scroll : activeScrolls(player, type)) {
            if (matches.test(scroll.objective())) {
                progress(player, scroll.stack(), scroll.quest(), 1);
                return;
            }
        }
    }

    /**
     * Only counts items above the most the player has held since taking the quest, so dropping and
     * picking them up again doesn't help. Runs on pickup, and every second for items from furnaces,
     * chests and trades.
     */
    public static void recheckCollectProgress(ServerPlayer player) {
        List<ActiveScroll<Quest.CollectItemObjective>> scrolls =
                activeScrolls(player, Quest.CollectItemObjective.class);
        for (int i = 0; i < scrolls.size(); i++) {
            ActiveScroll<Quest.CollectItemObjective> scroll = scrolls.get(i);
            int credited = creditCollected(player, scroll);
            if (credited > 0 && CreRacesConfig.KEEP_QUEST_ITEMS.get()) {
                skipCounted(player, scroll.objective(), credited, scrolls.subList(i + 1, scrolls.size()));
            }
        }
    }

    /** Returns how many items it counted. */
    private static int creditCollected(ServerPlayer player, ActiveScroll<Quest.CollectItemObjective> scroll) {
        ItemStack stack = scroll.stack();
        Quest.CollectItemObjective objective = scroll.objective();
        int total = QuestScrollItem.countMatching(player, objective);
        int peak = QuestScrollItem.getCollectPeak(stack);
        int remaining = objective.count() - QuestScrollItem.getProgress(stack);
        int delta = Math.min(total - peak, remaining);
        if (delta <= 0) return 0;

        QuestScrollItem.setCollectPeak(stack, peak + delta);
        progress(player, stack, scroll.quest(), delta);
        if (!CreRacesConfig.KEEP_QUEST_ITEMS.get()) {
            // The items were taken, so lower the peak or it would block further progress
            QuestScrollItem.removeMatching(player, objective, delta);
            QuestScrollItem.setCollectPeak(stack, QuestScrollItem.countMatching(player, objective));
        }
        return delta;
    }

    /** Items that were counted but not taken, for the scrolls after this one. */
    private static void skipCounted(ServerPlayer player, Quest.CollectItemObjective counted, int amount,
            List<ActiveScroll<Quest.CollectItemObjective>> later) {
        for (ActiveScroll<Quest.CollectItemObjective> scroll : later) {
            Quest.CollectItemObjective objective = scroll.objective();
            boolean overlaps = player.getInventory()
                    .hasAnyMatching(item -> counted.matches(item) && objective.matches(item));
            if (!overlaps) continue;

            int total = QuestScrollItem.countMatching(player, objective);
            int peak = QuestScrollItem.getCollectPeak(scroll.stack());
            if (total > peak) QuestScrollItem.setCollectPeak(scroll.stack(), Math.min(total, peak + amount));
        }
    }

    public static void tickQuests(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.getItem() instanceof QuestScrollItem) {
                QuestScrollItem.tick(player, stack);
            }
        }
        // For scrolls that weren't in the inventory when the quest was abandoned
        QuestScrollItem.sweepAbandoned(player);
    }

    private static void progress(ServerPlayer player, ItemStack stack, Quest quest, int amount) {
        boolean completed = QuestScrollItem.incrementProgress(stack, amount);
        int progress = QuestScrollItem.getProgress(stack);
        int count = quest.objective().count();
        if (completed) {
            player.sendSystemMessage(Component.translatable("msg.creraces.quest_completed", quest.name())
                    .withStyle(ChatFormatting.GREEN));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        } else {
            player.sendSystemMessage(Component.translatable("msg.creraces.quest_progress",
                    quest.name(), progress, count).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Active scrolls with this objective, in inventory order. */
    private static <T extends Quest.Objective> List<ActiveScroll<T>> activeScrolls(ServerPlayer player, Class<T> type) {
        List<ActiveScroll<T>> scrolls = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!(stack.getItem() instanceof QuestScrollItem)
                    || QuestScrollItem.getState(stack) != QuestScrollItem.State.ACTIVE) continue;
            Quest quest = QuestScrollItem.getQuest(stack).orElse(null);
            if (quest != null && type.isInstance(quest.objective())) {
                scrolls.add(new ActiveScroll<>(stack, quest, type.cast(quest.objective())));
            }
        }
        return scrolls;
    }
}
