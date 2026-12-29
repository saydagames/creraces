package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Runs "actions" for each stack in "slots", the whole inventory by default. The stack is the
 * event's item, for the "event" slot and creraces:event_item. "per_item" runs once per item
 * instead, and "limit" is the most runs.
 */
public class ForEachItemAction implements ActionRegistry.RaceAction {
    private final List<String> slots;
    @Nullable
    private final Condition condition;
    private final boolean perItem;
    private final int limit;
    private final List<ActionRegistry.RaceAction> actions;
    private final EntitySelector entity;

    private ForEachItemAction(List<String> slots, @Nullable Condition condition, boolean perItem, int limit,
            List<ActionRegistry.RaceAction> actions, EntitySelector entity) {
        this.slots = slots;
        this.condition = condition;
        this.perItem = perItem;
        this.limit = limit;
        this.actions = actions;
        this.entity = entity;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        LivingEntity holder = entity.resolve(player, target);
        if (holder == null) {
            return true;
        }
        Set<ItemStack> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        int runs = 0;
        for (String slotName : slots) {
            for (ItemStack stack : ItemSlots.stacks(holder, slotName)) {
                if (stack.isEmpty() || !visited.add(stack)) {
                    continue;
                }
                EventContext event = EventContext.ofItem(stack);
                if (condition != null && !event.call(() -> condition.evaluate(player, target, slot, interactPos))) {
                    continue;
                }
                // The actions may use up the stack
                int times = perItem ? stack.getCount() : 1;
                for (int i = 0; i < times; i++) {
                    if (limit > 0 && runs >= limit) {
                        return true;
                    }
                    event.run(() -> ActionRegistry.runChain(actions, player, target, slot, interactPos));
                    runs++;
                }
            }
        }
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("for_each_item"), json -> new ForEachItemAction(
                json.has("slots") ? GsonHelper.getStringList(json, "slots") : List.of("inventory"),
                json.has("condition") ? ConditionRegistry.fromJson(json.getAsJsonObject("condition")) : null,
                GsonHelper.getAsBoolean(json, "per_item", false),
                GsonHelper.getAsInt(json, "limit", 0),
                ActionRegistry.listFromJson(json, "actions"),
                EntitySelector.fromJson(json, EntitySelector.SELF)));
    }
}
