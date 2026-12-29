package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Removes "amount" of "item" (an id or #tag) from the inventory, starting with the held stack, or
 * only from "slot". With "fail_if_insufficient" it fails without removing any if there aren't
 * enough.
 */
public class ConsumeItemAction implements ActionRegistry.RaceAction {
    @Nullable
    private final String item;
    private final ScalingValue amount;
    private final boolean failIfInsufficient;
    @Nullable
    private final String slotName;

    private ConsumeItemAction(@Nullable String item, ScalingValue amount, boolean failIfInsufficient,
            @Nullable String slotName) {
        this.item = item;
        this.amount = amount;
        this.failIfInsufficient = failIfInsufficient;
        this.slotName = slotName;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        int toRemove = (int) amount.evaluate(player, target, slot, interactPos);
        if (toRemove <= 0) {
            return true;
        }
        if (slotName != null) {
            ItemStack stack = ItemSlots.stack(player, slotName);
            int available = item == null || ItemUtils.matches(stack, item) ? stack.getCount() : 0;
            if (failIfInsufficient && available < toRemove) {
                return false;
            }
            stack.shrink(Math.min(available, toRemove));
            return true;
        }
        Inventory inventory = player.getInventory();
        if (failIfInsufficient && count(inventory) < toRemove) {
            return false;
        }
        toRemove = consumeFrom(inventory.getItem(inventory.selected), toRemove);
        for (int i = 0; i < inventory.getContainerSize() && toRemove > 0; i++) {
            if (i != inventory.selected) {
                toRemove = consumeFrom(inventory.getItem(i), toRemove);
            }
        }
        return true;
    }

    private int count(Inventory inventory) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (ItemUtils.matches(stack, item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Returns how many are left to remove. */
    private int consumeFrom(ItemStack stack, int toRemove) {
        if (!ItemUtils.matches(stack, item)) {
            return toRemove;
        }
        int take = Math.min(stack.getCount(), toRemove);
        stack.shrink(take);
        return toRemove - take;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("consume_item"), json -> {
            String slotName = GsonHelper.getNullableString(json, "slot", null);
            return new ConsumeItemAction(slotName == null ? GsonHelper.getAsString(json, "item")
                    : GsonHelper.getNullableString(json, "item", null),
                    ScalingValue.fromJson(json, "amount", 1.0),
                    GsonHelper.getAsBoolean(json, "fail_if_insufficient", false),
                    slotName);
        });
    }
}
