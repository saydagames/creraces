package mc.sayda.creraces.shop;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;

/** An item in a shop: "item", "count" (default 1) and "components", like in a recipe result. */
@SuppressWarnings("null")
public record ShopItem(Item item, int count, @Nullable JsonObject components) {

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
        return new ShopItem(item, count, json.has("components") ? json.getAsJsonObject("components") : null);
    }

    /** Always a new stack. Components are read with the world's registries, for enchantments and such. */
    public ItemStack create(Player player) {
        ItemStack stack = new ItemStack(item, count);
        if (components != null) {
            DataComponentPatch.CODEC.parse(player.level().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                            components)
                    .resultOrPartial(error -> CreRaces.LOGGER.error("Shop item has bad components: {}", error))
                    .ifPresent(stack::applyComponents);
        }
        return stack;
    }
}
