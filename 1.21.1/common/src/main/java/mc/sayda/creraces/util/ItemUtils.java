package mc.sayda.creraces.util;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Checks items against ids or #tags. */
public class ItemUtils {
    /**
     * Whether an anvil can repair it with this item or #tag. Used to find the material of armor and
     * tools, like iron ingots for iron and chainmail.
     */
    public static boolean repairableWith(ItemStack stack, String definition) {
        if (stack.isEmpty() || definition == null || definition.isEmpty()) {
            return false;
        }
        if (definition.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(definition.substring(1));
            if (tagId == null) {
                return false;
            }
            for (Holder<Item> repairItem
                    : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tagId))) {
                if (stack.getItem().isValidRepairItem(stack, new ItemStack(repairItem.value()))) {
                    return true;
                }
            }
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(definition.contains(":") ? definition
                : "minecraft:" + definition);
        Item repairItem = id != null ? BuiltInRegistries.ITEM.get(id) : Items.AIR;
        return repairItem != Items.AIR && stack.getItem().isValidRepairItem(stack, new ItemStack(repairItem));
    }

    /** {@code definition} is an item id or #tag, minecraft is the default namespace. */
    public static boolean matches(ItemStack stack, String definition) {
        if (stack.isEmpty() || definition == null || definition.isEmpty()) {
            return false;
        }

        if (definition.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(definition.substring(1));
            if (tagId == null) {
                return false;
            }
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagId);
            return stack.is(tagKey);
        }

        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.toString().equals(definition)) {
            return true;
        }
        return !definition.contains(":") && id.getNamespace().equals("minecraft") && id.getPath().equals(definition);
    }
}
