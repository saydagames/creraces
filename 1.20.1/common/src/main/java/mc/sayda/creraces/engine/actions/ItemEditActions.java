package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.mixin.CooldownInstanceAccessor;
import mc.sayda.creraces.mixin.ItemCooldownsAccessor;
import mc.sayda.creraces.power.ItemPowers;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Changes the item in "slot":
 * <ul>
 * <li>creraces:merge_item_data merges "data" (SNBT) into its NBT.</li>
 * <li>creraces:modify_item runs "modifier", an item modifier from a datapack. It can't replace the
 * event's item.</li>
 * <li>creraces:item_cooldown sets, adds to or multiplies its cooldown in "ticks". Players
 * only.</li>
 * <li>creraces:item_power adds or removes the item power "power" for "power_slot". It can be
 * "hidden" in the tooltip or shown as "negative".</li>
 * </ul>
 */
public final class ItemEditActions {
    private ItemEditActions() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("merge_item_data"), json -> {
            CompoundTag data = GsonHelper.getAsCompound(json, "data");
            String slotName = GsonHelper.getAsString(json, "slot", "mainhand");
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            return (player, target, slot, pos) -> {
                LivingEntity holder = subject.resolve(player, target);
                ItemStack stack = holder != null ? ItemSlots.stack(holder, slotName) : ItemStack.EMPTY;
                if (!stack.isEmpty()) {
                    stack.getOrCreateTag().merge(data);
                }
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("modify_item"), json -> {
            ResourceLocation modifier = new ResourceLocation(GsonHelper.getAsString(json, "modifier"));
            String slotName = GsonHelper.getAsString(json, "slot", "mainhand");
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            return (player, target, slot, pos) -> {
                LivingEntity holder = subject.resolve(player, target);
                if (holder == null || !(holder.level() instanceof ServerLevel level)) {
                    return true;
                }
                ItemStack stack = ItemSlots.stack(holder, slotName);
                LootItemFunction function = level.getServer().getLootData().getElement(LootDataType.MODIFIER, modifier);
                if (stack.isEmpty() || function == null) {
                    return true;
                }
                // Same as in /item modify
                LootParams params = new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, holder.position())
                        .withOptionalParameter(LootContextParams.THIS_ENTITY, holder)
                        .create(LootContextParamSets.COMMAND);
                ItemStack result = function.apply(stack, new LootContext.Builder(params).create(null));
                if (result != stack) {
                    ItemSlots.set(holder, slotName, result);
                }
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("item_power"), json -> {
            ResourceLocation power = new ResourceLocation(GsonHelper.getAsString(json, "power"));
            String operation = GsonHelper.getAsString(json, "operation", "add");
            if (!operation.equals("add") && !operation.equals("remove")) {
                throw new IllegalArgumentException("unknown operation '" + operation + "' (add, remove)");
            }
            ItemPowers.Slot powerSlot = json.has("power_slot")
                    ? ItemPowers.Slot.byName(GsonHelper.getAsString(json, "power_slot")) : null;
            ItemPowers.Entry added = new ItemPowers.Entry(power, powerSlot != null ? powerSlot : ItemPowers.Slot.ANY,
                    GsonHelper.getAsBoolean(json, "hidden", false), GsonHelper.getAsBoolean(json, "negative", false));
            String slotName = GsonHelper.getAsString(json, "slot", "mainhand");
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            return (player, target, slot, pos) -> {
                LivingEntity holder = subject.resolve(player, target);
                ItemStack stack = holder != null ? ItemSlots.stack(holder, slotName) : ItemStack.EMPTY;
                if (stack.isEmpty()) {
                    return true;
                }
                if (operation.equals("add")) {
                    ItemPowers.add(stack, added);
                } else {
                    ItemPowers.remove(stack, entry -> entry.power().equals(power)
                            && (powerSlot == null || entry.slot() == powerSlot));
                }
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("item_cooldown"), json -> {
            ScalingValue ticks = ScalingValue.fromJson(json, "ticks", 0.0);
            String operation = GsonHelper.getAsString(json, "operation", "set");
            if (!operation.equals("set") && !operation.equals("add") && !operation.equals("multiply")) {
                throw new IllegalArgumentException("unknown operation '" + operation + "' (set, add, multiply)");
            }
            String slotName = GsonHelper.getAsString(json, "slot", "mainhand");
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            return (player, target, slot, pos) -> {
                if (!(subject.resolve(player, target) instanceof Player holder)) {
                    return true;
                }
                ItemStack stack = ItemSlots.stack(holder, slotName);
                if (stack.isEmpty()) {
                    return true;
                }
                Item item = stack.getItem();
                double amount = ticks.evaluate(player, target, slot, pos);
                double left = ticksLeft(holder.getCooldowns(), item);
                double next = switch (operation) {
                    case "add" -> left + amount;
                    case "multiply" -> left * amount;
                    default -> amount;
                };
                if (next >= 1) {
                    holder.getCooldowns().addCooldown(item, (int) Math.round(next));
                } else {
                    holder.getCooldowns().removeCooldown(item);
                }
                return true;
            };
        });
    }

    private static int ticksLeft(ItemCooldowns cooldowns, Item item) {
        ItemCooldownsAccessor access = (ItemCooldownsAccessor) cooldowns;
        Object cooldown = access.creraces$getCooldowns().get(item);
        if (cooldown == null) {
            return 0;
        }
        return Math.max(0, ((CooldownInstanceAccessor) cooldown).creraces$getEndTime()
                - access.creraces$getTickCount());
    }
}
