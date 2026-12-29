package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Runs when the player clicks an item in "using" on one in "on" in an inventory. Uses up "use_up"
 * and "use_up_on" of them, gives "result" and runs "actions".
 */
public class ItemOnItemTrait implements TraitRegistry.RaceTrait {
    private final List<String> using;
    private final List<String> on;
    private final ClickAction click;
    private final int useUp;
    private final int useUpOn;
    @Nullable
    private final Item result;
    private final int resultCount;
    private final List<ActionRegistry.RaceAction> actions;
    @Nullable
    private final Condition condition;

    ItemOnItemTrait(JsonObject json) {
        this.using = GsonHelper.getStringList(json, "using");
        this.on = GsonHelper.getStringList(json, "on");
        boolean left = GsonHelper.getAsString(json, "click", "right").equals("left");
        this.click = left ? ClickAction.PRIMARY : ClickAction.SECONDARY;
        this.useUp = GsonHelper.getAsInt(json, "use_up", 0);
        this.useUpOn = GsonHelper.getAsInt(json, "use_up_on", 0);
        JsonObject resultJson = json.has("result") && json.get("result").isJsonObject()
                ? json.getAsJsonObject("result") : null;
        Item item = null;
        if (resultJson != null) {
            ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(resultJson, "item", ""));
            item = id != null ? BuiltInRegistries.ITEM.get(id) : Items.AIR;
        }
        this.result = item != Items.AIR ? item : null;
        this.resultCount = resultJson != null ? GsonHelper.getAsInt(resultJson, "count", 1) : 1;
        this.actions = ActionRegistry.listFromJson(json, "actions");
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    public boolean matches(Player player, ClickAction action, ItemStack carried, ItemStack target) {
        return action == click && !carried.isEmpty() && !target.isEmpty()
                && carried.getCount() >= useUp && target.getCount() >= useUpOn
                && (condition == null || condition.evaluate(player, null, null, null))
                && (using.isEmpty() || using.stream().anyMatch(item -> ItemUtils.matches(carried, item)))
                && (on.isEmpty() || on.stream().anyMatch(item -> ItemUtils.matches(target, item)));
    }

    /** Runs on both sides, to show the result right away. */
    public void use(Player player, ItemStack carried, ItemStack target) {
        carried.shrink(useUp);
        target.shrink(useUpOn);
        if (result != null) {
            ItemStack given = new ItemStack(result, resultCount);
            if (!player.getInventory().add(given)) {
                player.drop(given, false);
            }
        }
        if (!player.level().isClientSide()) {
            ActionRegistry.runChain(actions, player, null, null, null);
        }
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("item_on_item"), ItemOnItemTrait::new);
    }
}
