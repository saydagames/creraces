package mc.sayda.creraces.shop;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ItemFilter;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** A shop from data/&lt;namespace&gt;/shops/, with its name, offers and haggle rules. */
@SuppressWarnings("null")
public record Shop(ResourceLocation id, Component name, List<Haggle> haggles, List<Offer> offers) {

    /** Takes "percent" off the price if the condition passes, negative ones make it more expensive. */
    public record Haggle(Condition condition, int percent, @Nullable Component reason) {
    }

    /**
     * Buying it gives the result and runs the actions. The shop shows the icon, or the result
     * without one. Hidden while its condition fails.
     */
    public record Offer(String key, @Nullable ShopItem result, List<ActionRegistry.RaceAction> actions,
            ShopItem icon, @Nullable Component name, @Nullable Component description, int coins,
            List<Cost> items, @Nullable Condition condition, @Nullable Stock stock, List<Haggle> haggles) {
    }

    /** "count" items that match the filter, shown as the item or tag in "item". */
    public record Cost(ItemFilter filter, String item, int count) {

        /** The item, or all items in the tag. */
        public List<ItemStack> displays() {
            List<ItemStack> stacks = new ArrayList<>();
            if (item.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(item.substring(1));
                if (tag != null) {
                    TagKey<Item> key = TagKey.create(Registries.ITEM, tag);
                    for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(key)) {
                        stacks.add(new ItemStack(holder.value(), count));
                    }
                }
            } else {
                ResourceLocation id = ResourceLocation.tryParse(item);
                if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                    stacks.add(new ItemStack(BuiltInRegistries.ITEM.get(id), count));
                }
            }
            return stacks;
        }
    }

    /**
     * How many can be bought, and after how many ticks from the first sale it restocks (0 for
     * never). Shared between all players, or one for each.
     */
    public record Stock(int count, long restockTicks, boolean shared) {
    }

    public static Shop fromJson(ResourceLocation id, JsonObject json) {
        Component name = GsonHelper.getAsText(json, "name", "shop." + id.getNamespace() + "." + id.getPath());
        List<Offer> offers = new ArrayList<>();
        JsonArray offerArray = json.getAsJsonArray("offers");
        if (offerArray == null) {
            throw new IllegalArgumentException("a shop needs \"offers\"");
        }
        for (int i = 0; i < offerArray.size(); i++) {
            offers.add(offer(String.valueOf(i), offerArray.get(i).getAsJsonObject()));
        }
        return new Shop(id, name, haggles(json), offers);
    }

    private static Offer offer(String index, JsonObject json) {
        ShopItem result = json.has("result") ? ShopItem.fromJson(json.getAsJsonObject("result")) : null;
        List<ActionRegistry.RaceAction> actions = ActionRegistry.listFromJson(json, "actions");
        if (result == null && actions.isEmpty()) {
            throw new IllegalArgumentException("offer " + index + " needs a \"result\" or \"actions\"");
        }
        ShopItem icon = json.has("icon") ? ShopItem.fromJson(json.getAsJsonObject("icon")) : result;
        if (icon == null) {
            throw new IllegalArgumentException("offer " + index + " sells only actions, so it needs an \"icon\"");
        }

        int coins = 0;
        List<Cost> items = new ArrayList<>();
        if (json.has("price")) {
            JsonObject price = json.getAsJsonObject("price");
            coins = GsonHelper.getAsInt(price, "coins", 0);
            if (price.has("items")) {
                for (JsonElement element : price.getAsJsonArray("items")) {
                    JsonObject cost = element.getAsJsonObject();
                    items.add(new Cost(ItemFilter.fromJson(cost), GsonHelper.getAsString(cost, "item"),
                            Math.max(1, GsonHelper.getAsInt(cost, "count", 1))));
                }
            }
        }

        Stock stock = null;
        if (json.has("stock")) {
            JsonObject stockJson = json.getAsJsonObject("stock");
            stock = new Stock(Math.max(1, GsonHelper.getAsInt(stockJson, "count", 1)),
                    Math.round(Math.max(0, GsonHelper.getAsDouble(stockJson, "restock_days", 0)) * 24000),
                    GsonHelper.getAsBoolean(stockJson, "shared", false));
        }

        return new Offer(GsonHelper.getAsString(json, "key", index), result, actions, icon,
                json.has("name") ? GsonHelper.getAsText(json, "name", "") : null,
                json.has("description") ? GsonHelper.getAsText(json, "description", "") : null,
                Math.max(0, coins), items, ConditionRegistry.optional(json, "condition"), stock, haggles(json));
    }

    private static List<Haggle> haggles(JsonObject json) {
        List<Haggle> haggles = new ArrayList<>();
        if (json.has("haggle")) {
            for (JsonElement element : json.getAsJsonArray("haggle")) {
                JsonObject haggle = element.getAsJsonObject();
                Condition condition = ConditionRegistry.optional(haggle, "condition");
                haggles.add(new Haggle(condition != null ? condition : (player, target, slot, pos) -> true,
                        GsonHelper.getAsInt(haggle, "percent", 0),
                        haggle.has("reason") ? GsonHelper.getAsText(haggle, "reason", "") : null));
            }
        }
        return haggles;
    }
}
