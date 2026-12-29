package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Runs after the player has used up an item, like food. event_item checks the item from before. */
public class OnItemUseTrait extends EventTrait {
    OnItemUseTrait(JsonObject json) {
        super(json, null);
    }

    @Override
    public void onItemUse(Player player, ItemStack used) {
        fire(player, null, null, EventContext.ofItem(used));
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_item_use"), OnItemUseTrait::new);
    }
}
