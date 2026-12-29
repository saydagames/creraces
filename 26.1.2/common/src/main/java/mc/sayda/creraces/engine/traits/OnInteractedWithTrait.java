package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Runs when another player right-clicks this one, with them as the target. "cancel" stops the click
 * from doing anything else.
 */
public class OnInteractedWithTrait extends EventTrait {
    private final boolean cancel;

    OnInteractedWithTrait(JsonObject json) {
        super(json, null);
        this.cancel = GsonHelper.getAsBoolean(json, "cancel", false);
    }

    @Override
    public boolean onInteractedWith(Player player, Player user, ItemStack held) {
        EventContext event = EventContext.ofItem(held);
        if (!allows(player, user, null, event)) {
            return false;
        }
        fire(player, user, null, event);
        return cancel;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_interacted_with"), OnInteractedWithTrait::new);
    }
}
