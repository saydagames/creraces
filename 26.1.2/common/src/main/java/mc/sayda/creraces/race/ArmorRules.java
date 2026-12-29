package mc.sayda.creraces.race;

import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * creraces:blocked_armor and creraces:max_armor. Mixins stop players from equipping such armor, and
 * the server takes off what is still worn, for example when a condition changes. Twilight Lib
 * handles its allow_<slot> attributes itself.
 */
public final class ArmorRules {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private ArmorRules() {
    }

    /** Checks the slot the stack is worn in. */
    public static boolean canWear(Player player, ItemStack stack) {
        return canWear(player, stack, player.getEquipmentSlotForItem(stack));
    }

    /** Always true outside the four armor slots. */
    public static boolean canWear(Player player, ItemStack stack, EquipmentSlot slot) {
        return stack.isEmpty() || !isArmorSlot(slot) || allows(RacePassives.of(player), stack, slot);
    }

    /** Moves it to the inventory, or drops it if that's full. */
    public static void takeOffForbidden(ServerPlayer player, Race.Passives passives) {
        if (passives.blockedArmor().isEmpty() && passives.maxArmor().equals(Race.ArmorCaps.NONE)) {
            return;
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty() || allows(passives, worn, slot)) {
                continue;
            }
            player.setItemSlot(slot, ItemStack.EMPTY);
            if (!player.getInventory().add(worn)) {
                player.drop(worn, false);
            }
        }
    }

    private static boolean allows(Race.Passives passives, ItemStack stack, EquipmentSlot slot) {
        for (String blocked : passives.blockedArmor()) {
            if (ItemUtils.matches(stack, blocked)) {
                return false;
            }
        }
        double cap = passives.maxArmor().of(slot);
        return cap < 0 || armorValue(stack, slot) <= cap;
    }

    /** 0 for items that aren't armor, like elytra. */
    private static double armorValue(ItemStack stack, EquipmentSlot slot) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .compute(Attributes.ARMOR, 0, slot);
    }

    private static boolean isArmorSlot(EquipmentSlot slot) {
        for (EquipmentSlot armorSlot : ARMOR_SLOTS) {
            if (armorSlot == slot) {
                return true;
            }
        }
        return false;
    }
}
