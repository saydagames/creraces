package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Adds "text" to the tooltip of "items", or all items without it. */
public class ItemTooltipTrait implements TraitRegistry.RaceTrait {
    private final List<String> items;
    private final List<Component> lines = new ArrayList<>();

    ItemTooltipTrait(JsonObject json) {
        this.items = GsonHelper.getStringList(json, "items");
        JsonElement text = json.get("text");
        if (text != null && text.isJsonArray()) {
            text.getAsJsonArray().forEach(line -> lines.add(GsonHelper.asText(line, "")));
        } else if (text != null) {
            lines.add(GsonHelper.asText(text, ""));
        }
    }

    public List<Component> linesFor(ItemStack stack) {
        if (stack.isEmpty()
                || (!items.isEmpty() && items.stream().noneMatch(item -> ItemUtils.matches(stack, item)))) {
            return List.of();
        }
        return lines;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("item_tooltip"), ItemTooltipTrait::new);
    }
}
