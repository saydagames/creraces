package mc.sayda.creraces.engine;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The slot names used in JSON: mainhand, offhand, head, chest, legs, feet, "armor", "hands", "any"
 * (all equipment), "inventory", an inventory index, or "event" for the event's item. The event's
 * item can be changed but not replaced.
 */
public final class ItemSlots {
    private ItemSlots() {
    }

    /** Includes empty stacks. Unknown names return none. */
    public static List<ItemStack> stacks(LivingEntity entity, String slot) {
        List<ItemStack> stacks = new ArrayList<>();
        EquipmentSlot equipment = equipment(slot);
        if (equipment != null) {
            stacks.add(entity.getItemBySlot(equipment));
            return stacks;
        }
        switch (slot) {
            case "hands" -> {
                stacks.add(entity.getMainHandItem());
                stacks.add(entity.getOffhandItem());
            }
            case "armor" -> EquipmentSlot.VALUES.stream()
                    .filter(armor -> armor.getType() == EquipmentSlot.Type.HUMANOID_ARMOR)
                    .forEach(armor -> stacks.add(entity.getItemBySlot(armor)));
            case "event" -> {
                ItemStack item = EventContext.current().item();
                if (!item.isEmpty()) {
                    stacks.add(item);
                }
            }
            case "any" -> EquipmentSlot.VALUES.forEach(worn -> stacks.add(entity.getItemBySlot(worn)));
            case "inventory" -> {
                if (entity instanceof Player player) {
                    for (int index = 0; index < player.getInventory().getContainerSize(); index++) {
                        stacks.add(player.getInventory().getItem(index));
                    }
                }
            }
            default -> {
                int index = entity instanceof Player player ? inventoryIndex(player, slot) : -1;
                if (index >= 0) {
                    stacks.add(((Player) entity).getInventory().getItem(index));
                }
            }
        }
        return stacks;
    }

    /** Returns false if the name isn't a single slot. */
    public static boolean set(LivingEntity entity, String slot, ItemStack stack) {
        EquipmentSlot equipment = equipment(slot);
        if (equipment != null) {
            entity.setItemSlot(equipment, stack);
            return true;
        }
        int index = entity instanceof Player player ? inventoryIndex(player, slot) : -1;
        if (index < 0) {
            return false;
        }
        ((Player) entity).getInventory().setItem(index, stack);
        return true;
    }

    public static boolean isSingle(String slot) {
        return equipment(slot) != null || !slot.isEmpty() && slot.chars().allMatch(Character::isDigit);
    }

    @Nullable
    private static EquipmentSlot equipment(String slot) {
        return switch (slot) {
            case "mainhand" -> EquipmentSlot.MAINHAND;
            case "offhand" -> EquipmentSlot.OFFHAND;
            case "head" -> EquipmentSlot.HEAD;
            case "chest" -> EquipmentSlot.CHEST;
            case "legs" -> EquipmentSlot.LEGS;
            case "feet" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    /** -1 if the name isn't an index. */
    private static int inventoryIndex(Player player, String slot) {
        try {
            int index = Integer.parseInt(slot);
            return index >= 0 && index < player.getInventory().getContainerSize() ? index : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** EMPTY if the name isn't a single slot. */
    public static ItemStack stack(LivingEntity entity, String slot) {
        List<ItemStack> stacks = stacks(entity, slot);
        return stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(0);
    }
}
