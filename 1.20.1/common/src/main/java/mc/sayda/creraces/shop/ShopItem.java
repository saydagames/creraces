package mc.sayda.creraces.shop;

import com.google.gson.JsonObject;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;

/** An item in a shop: "item", "count" (default 1) and "nbt" as SNBT. */
@SuppressWarnings("null")
public record ShopItem(Item item, int count, @Nullable CompoundTag nbt) {

    public static ShopItem fromJson(JsonObject json) {
        String text = GsonHelper.getAsString(json, "item");
        ResourceLocation id = ResourceLocation.tryParse(text);
        Item item = id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : Items.AIR;
        if (item == Items.AIR) {
            throw new IllegalArgumentException("unknown item '" + text + "'");
        }
        int count = GsonHelper.getAsInt(json, "count", 1);
        if (count < 1) {
            throw new IllegalArgumentException("\"count\" must be at least 1");
        }
        return new ShopItem(item, count, json.has("nbt") ? GsonHelper.getAsCompound(json, "nbt") : null);
    }

    /** Always a new stack. */
    public ItemStack create(Player player) {
        ItemStack stack = new ItemStack(item, count);
        if (nbt != null) {
            stack.setTag(nbt.copy());
        }
        return stack;
    }
}
