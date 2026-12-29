package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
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
 * Changes what a grindstone gives the player for the items "top" and "bottom". Without one of them
 * any item counts, or none.
 */
public class GrindstoneTrait implements TraitRegistry.RaceTrait {
    private final List<String> top;
    private final List<String> bottom;
    private final Item result;
    private final int count;
    @Nullable
    private final Condition condition;

    GrindstoneTrait(JsonObject json) {
        this.top = GsonHelper.getStringList(json, "top");
        this.bottom = GsonHelper.getStringList(json, "bottom");
        JsonObject resultJson = json.getAsJsonObject("result");
        ResourceLocation id = resultJson != null
                ? ResourceLocation.tryParse(GsonHelper.getAsString(resultJson, "item", "")) : null;
        Item item = id != null ? BuiltInRegistries.ITEM.get(id) : Items.AIR;
        if (item == Items.AIR) {
            throw new IllegalArgumentException("needs a \"result\" item");
        }
        this.result = item;
        this.count = GsonHelper.getAsInt(resultJson, "count", 1);
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    public boolean matches(Player player, ItemStack topStack, ItemStack bottomStack) {
        return (!topStack.isEmpty() || !bottomStack.isEmpty()) && fits(topStack, top) && fits(bottomStack, bottom)
                && (condition == null || condition.evaluate(player, null, null, null));
    }

    private static boolean fits(ItemStack stack, List<String> items) {
        return items.isEmpty() || items.stream().anyMatch(item -> ItemUtils.matches(stack, item));
    }

    public ItemStack result() {
        return new ItemStack(result, count);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("grindstone"), GrindstoneTrait::new);
    }
}
