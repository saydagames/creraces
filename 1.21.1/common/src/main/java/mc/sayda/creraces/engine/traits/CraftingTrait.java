package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Changes what the player gets from crafting certain "items" or a "recipe": another "result", or
 * "actions" that run when they take it. See RaceCrafting.
 */
public class CraftingTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final ResourceLocation recipe;
    private final List<String> items;
    @Nullable
    private final Item result;
    private final int count;
    @Nullable
    private final Condition condition;
    private final List<ActionRegistry.RaceAction> actions;

    CraftingTrait(JsonObject json) {
        this.recipe = json.has("recipe") ? IdRef.parse(GsonHelper.getAsString(json, "recipe")) : null;
        this.items = GsonHelper.getStringList(json, "items");
        JsonObject resultJson = json.has("result") && json.get("result").isJsonObject()
                ? json.getAsJsonObject("result") : null;
        if (resultJson != null) {
            ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(resultJson, "item", ""));
            Item item = id != null ? BuiltInRegistries.ITEM.get(id) : Items.AIR;
            this.result = item != Items.AIR ? item : null;
            this.count = GsonHelper.getAsInt(resultJson, "count", 1);
        } else {
            this.result = null;
            this.count = 1;
        }
        this.condition = ConditionRegistry.optional(json, "condition");
        this.actions = ActionRegistry.listFromJson(json, "actions");
    }

    /** The recipe can be unknown. */
    public boolean applies(Player player, @Nullable ResourceLocation recipeUsed, ItemStack crafted) {
        if (crafted.isEmpty() || (recipe != null && !recipe.equals(recipeUsed))) {
            return false;
        }
        if (!items.isEmpty() && items.stream().noneMatch(item -> ItemUtils.matches(crafted, item))) {
            return false;
        }
        return condition == null || condition.evaluate(player, null, null, null);
    }

    public ItemStack result(ItemStack crafted) {
        return result != null ? new ItemStack(result, count) : crafted;
    }

    public void onCrafted(Player player) {
        ActionRegistry.runChain(actions, player, null, null, null);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("crafting"), CraftingTrait::new);
    }
}
