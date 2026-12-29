package mc.sayda.creraces.item;

import mc.sayda.creraces.client.ClientAccess;
import mc.sayda.creraces.engine.WorldState;
import mc.sayda.creraces.quest.Quest;
import mc.sayda.creraces.quest.QuestRegistry;
import mc.sayda.creraces.quest.QuestSessionRegistry;
import mc.sayda.creraces.registry.ModDataComponents;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.util.ItemNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.Consumer;

/** A quest from a Quest Board. The stack has the quest, owner, tier, progress and deadline. */
public class QuestScrollItem extends Item {
    public enum State {
        ACTIVE, COMPLETED
    }

    private static final String TAG_QUEST_ID = "QuestId";
    private static final String TAG_TIER = "Tier";
    private static final String TAG_OWNER_UUID = "OwnerUUID";
    private static final String TAG_OWNER_NAME = "OwnerName";
    private static final String TAG_PROGRESS = "Progress";
    private static final String TAG_DAY_OBTAINED = "DayObtained";
    private static final String TAG_TARGET_DAY = "TargetDay";
    private static final String TAG_DURATION_DAYS = "DurationDays";
    private static final String TAG_STATE = "State";
    private static final String TAG_COLLECT_PEAK = "CollectPeak";

    public QuestScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getState(stack) == State.COMPLETED;
    }

    public static ItemStack create(Quest quest, ServerPlayer owner) {
        // An earlier copy may have been abandoned, which would remove this one too
        QuestSessionRegistry.clearAbandoned(owner.getUUID(), quest.id());

        ItemStack stack = new ItemStack(ModItems.QUEST_SCROLL.get());
        CompoundTag tag = new CompoundTag();
        long dayObtained = WorldState.currentDay(owner.level());
        tag.putString(TAG_QUEST_ID, quest.id().toString());
        tag.putInt(TAG_TIER, quest.tier());
        tag.store(TAG_OWNER_UUID, UUIDUtil.CODEC, owner.getUUID());
        tag.putString(TAG_OWNER_NAME, owner.getName().getString());
        tag.putInt(TAG_PROGRESS, 0);
        tag.putLong(TAG_DAY_OBTAINED, dayObtained);
        tag.putLong(TAG_TARGET_DAY, dayObtained + quest.durationDays());
        tag.putInt(TAG_DURATION_DAYS, quest.durationDays());
        tag.putString(TAG_STATE, State.ACTIVE.name());
        // Only count items above the most the player ever held, or dropping and picking them up
        // would count again (see QuestTracker.recheckCollectProgress). Starts at what they have now
        if (quest.objective() instanceof Quest.CollectItemObjective objective) {
            tag.putInt(TAG_COLLECT_PEAK, countMatching(owner, objective));
        }
        ItemNbt.set(stack, tag);
        return stack;
    }

    /** Counts the items in the inventory that match the objective. */
    public static int countMatching(Player player, Quest.CollectItemObjective objective) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (objective.matches(stack)) total += stack.getCount();
        }
        return total;
    }

    public static void removeMatching(Player player, Quest.CollectItemObjective objective, int amount) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (amount <= 0) break;
            if (stack.isEmpty() || !objective.matches(stack)) continue;
            int take = Math.min(stack.getCount(), amount);
            stack.shrink(take);
            amount -= take;
        }
    }

    /** Only has a tier and state, for villager trades. */
    public static ItemStack createTemplate(int tier, State state) {
        ItemStack stack = new ItemStack(ModItems.QUEST_SCROLL.get());
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_TIER, tier);
        tag.putString(TAG_STATE, state.name());
        ItemNbt.set(stack, tag);
        if (state == State.COMPLETED) {
            // For the trades in GuildReceptionistTrades
            stack.set(ModDataComponents.QUEST_GRADE.get(), tier);
        }
        return stack;
    }

    public static Optional<Quest> getQuest(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        if (!tag.contains(TAG_QUEST_ID)) return Optional.empty();
        Identifier id = Identifier.tryParse(tag.getStringOr(TAG_QUEST_ID, ""));
        return id == null ? Optional.empty() : Optional.ofNullable(QuestRegistry.get(id));
    }

    public static int getProgress(ItemStack stack) {
        return ItemNbt.get(stack).getIntOr(TAG_PROGRESS, 0);
    }

    /** The most of the target item the owner has held since accepting the quest. */
    public static int getCollectPeak(ItemStack stack) {
        return ItemNbt.get(stack).getIntOr(TAG_COLLECT_PEAK, 0);
    }

    public static void setCollectPeak(ItemStack stack, int value) {
        ItemNbt.mutate(stack, t -> t.putInt(TAG_COLLECT_PEAK, value));
    }

    public static State getState(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        if (!tag.contains(TAG_STATE)) {
            // Trade costs only keep the item, count and component predicate, so there is no
            // CUSTOM_DATA here. Only completed scrolls have QUEST_GRADE
            return stack.has(ModDataComponents.QUEST_GRADE.get())
                    ? State.COMPLETED
                    : State.ACTIVE;
        }
        try {
            return State.valueOf(tag.getStringOr(TAG_STATE, ""));
        } catch (IllegalArgumentException e) {
            return State.ACTIVE;
        }
    }

    /**
     * The stack's tier, then QUEST_GRADE for trade costs without CUSTOM_DATA, then the quest's own.
     * GuiGraphicsMixin draws it on the slot.
     */
    public static int getTier(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        if (tag.contains(TAG_TIER)) return tag.getIntOr(TAG_TIER, 0);
        Integer grade = stack.get(ModDataComponents.QUEST_GRADE.get());
        if (grade != null) return grade;
        return getQuest(stack).map(Quest::tier).orElse(0);
    }

    public static boolean hasActiveScroll(Player player, Identifier questId) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (matchesActive(stack, questId)) return true;
        }
        return false;
    }

    public static boolean removeActiveScroll(ServerPlayer player, Identifier questId) {
        if (!hasActiveScroll(player, questId)) return false;
        abandonQuest(player, questId);
        return true;
    }

    private static boolean matchesActive(ItemStack stack, Identifier questId) {
        if (!(stack.getItem() instanceof QuestScrollItem)) return false;
        if (getState(stack) != State.ACTIVE) return false;
        CompoundTag tag = ItemNbt.get(stack);
        return questId.toString().equals(tag.getStringOr(TAG_QUEST_ID, ""));
    }

    /** Returns true if this completed the quest. */
    public static boolean incrementProgress(ItemStack stack, int amount) {
        Optional<Quest> questOpt = getQuest(stack);
        if (questOpt.isEmpty()) return false;
        int newProgress = ItemNbt.get(stack).getIntOr(TAG_PROGRESS, 0) + amount;
        boolean completed = newProgress >= questOpt.get().objective().count();
        ItemNbt.mutate(stack, t -> {
            t.putInt(TAG_PROGRESS, newProgress);
            if (completed) {
                t.putString(TAG_STATE, State.COMPLETED.name());
            }
        });
        if (completed) {
            // For the trades in GuildReceptionistTrades, CUSTOM_DATA is different on every scroll
            stack.set(ModDataComponents.QUEST_GRADE.get(), getTier(stack));
        }
        return completed;
    }

    /**
     * Abandons the quest after a click or when it expires. Marks it as abandoned, removes its
     * scrolls from the inventory and starts a cooldown as long as the quest. Scrolls stored
     * elsewhere are removed by the sweep.
     */
    public static void abandonQuest(ServerPlayer player, Identifier questId) {
        Quest quest = QuestRegistry.get(questId);
        String name = quest != null ? quest.name().getString() : "?";
        player.sendSystemMessage(Component.translatable("msg.creraces.quest_abandoned", name)
                .withStyle(ChatFormatting.YELLOW));

        QuestSessionRegistry.markAbandoned(player.getUUID(), questId);
        if (quest != null) {
            long currentDay = WorldState.currentDay(player.level());
            QuestSessionRegistry.startCooldown(player.getUUID(), questId, currentDay + quest.durationDays());
        }
        sweepAbandoned(player);
    }

    /** Removes active scrolls of abandoned quests, without a message. */
    public static void sweepAbandoned(ServerPlayer player) {
        var items = player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!(stack.getItem() instanceof QuestScrollItem) || getState(stack) != State.ACTIVE) continue;
            Optional<Quest> quest = getQuest(stack);
            if (quest.isPresent() && QuestSessionRegistry.isAbandoned(player.getUUID(), quest.get().id())) {
                items.set(i, ItemStack.EMPTY);
            }
        }
    }

    /** Abandons the quest after its deadline. */
    public static void tick(ServerPlayer player, ItemStack stack) {
        if (getState(stack) != State.ACTIVE) return;
        CompoundTag tag = ItemNbt.get(stack);
        if (!tag.contains(TAG_TARGET_DAY) || !tag.contains(TAG_QUEST_ID)) return;

        long currentDay = WorldState.currentDay(player.level());
        long targetDay = tag.getLongOr(TAG_TARGET_DAY, 0L);
        int durationDays = tag.getIntOr(TAG_DURATION_DAYS, 0);

        // The time was set back, don't give extra time
        if (targetDay - currentDay > durationDays) {
            long correctedDay = currentDay + durationDays;
            ItemNbt.mutate(stack, t -> t.putLong(TAG_TARGET_DAY, correctedDay));
            targetDay = correctedDay;
        }

        if (currentDay >= targetDay) {
            Identifier questId = Identifier.tryParse(tag.getStringOr(TAG_QUEST_ID, ""));
            if (questId != null) abandonQuest(player, questId);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        Optional<Quest> questOpt = getQuest(stack);
        if (questOpt.isPresent()) {
            Quest quest = questOpt.get();
            tooltip.accept(Component.translatable("gui.creraces.quest_board.objective",
                    quest.objective().verb(), quest.objective().count(), quest.objective().targetName())
                    .withStyle(ChatFormatting.GRAY));

            int progress = getProgress(stack);
            int count = quest.objective().count();
            tooltip.accept(Component.translatable("tooltip.creraces.quest_progress", progress, count)
                    .withStyle(ChatFormatting.GRAY));

            CompoundTag tag = ItemNbt.get(stack);
            tag.getString(TAG_OWNER_NAME).ifPresent(owner -> tooltip.accept(
                    Component.translatable("tooltip.creraces.quest_owner", owner).withStyle(ChatFormatting.DARK_GRAY)));

            // TooltipContext has no level
            Level clientLevel = ClientAccess.getLevel();
            if (getState(stack) == State.COMPLETED) {
                tooltip.accept(Component.translatable("tooltip.creraces.quest_completed")
                        .withStyle(ChatFormatting.GREEN));
            } else if (clientLevel != null) {
                long currentDay = WorldState.currentDay(clientLevel);
                long targetDay = tag.getLongOr(TAG_TARGET_DAY, 0L);
                long daysLeft = Math.max(0, targetDay - currentDay);
                ChatFormatting color = daysLeft <= 1 ? ChatFormatting.RED : ChatFormatting.YELLOW;
                tooltip.accept(Component.translatable("tooltip.creraces.quest_days_left", daysLeft).withStyle(color));
            }
        }
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
