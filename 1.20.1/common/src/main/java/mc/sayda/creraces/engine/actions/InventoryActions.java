package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * creraces:set_item puts "count" of "item" in "slot", air clears it. creraces:drop_inventory drops
 * the stacks in "slots" that match "item", or only "amount" of each.
 */
public final class InventoryActions {
    private InventoryActions() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("set_item"), json -> {
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            String slotName = GsonHelper.getAsString(json, "slot", "mainhand");
            ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "item", "minecraft:air"));
            Item item = id != null ? BuiltInRegistries.ITEM.get(id) : Items.AIR;
            ScalingValue count = ScalingValue.fromJson(json, "count", 1.0);
            return (player, target, slot, pos) -> {
                LivingEntity entity = subject.resolve(player, target);
                if (entity == null) {
                    return false;
                }
                ItemStack stack = item == Items.AIR ? ItemStack.EMPTY
                        : new ItemStack(item, (int) Math.max(1, count.evaluate(player, target, slot, pos)));
                return ItemSlots.set(entity, slotName, stack);
            };
        });

        ActionRegistry.register(CreRaces.id("drop_inventory"), json -> {
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            List<String> slots = json.has("slots") ? GsonHelper.getStringList(json, "slots") : List.of("inventory");
            String item = GsonHelper.getNullableString(json, "item", null);
            int amount = GsonHelper.getAsInt(json, "amount", 0);
            return (player, target, slot, pos) -> {
                if (!(subject.resolve(player, target) instanceof Player owner) || owner.level().isClientSide()) {
                    return false;
                }
                for (String slotName : slots) {
                    for (ItemStack stack : ItemSlots.stacks(owner, slotName)) {
                        if (!stack.isEmpty() && (item == null || ItemUtils.matches(stack, item))) {
                            ItemStack dropped = stack.split(amount > 0 ? amount : stack.getCount());
                            owner.drop(dropped, false, true);
                        }
                    }
                }
                return true;
            };
        });
    }
}
