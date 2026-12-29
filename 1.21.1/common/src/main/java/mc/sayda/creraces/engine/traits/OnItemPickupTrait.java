package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Runs when the player picks up an item, with who threw it as the target. With "cancel" the item
 * stays on the ground and the actions run on touch.
 */
public class OnItemPickupTrait extends EventTrait {
    private final boolean cancel;

    OnItemPickupTrait(JsonObject json) {
        super(json, null);
        this.cancel = GsonHelper.getAsBoolean(json, "cancel", false);
    }

    @Override
    public void onItemPickup(Player player, ItemStack stack, @Nullable LivingEntity thrower) {
        if (!cancel) {
            fire(player, thrower, null, EventContext.ofItem(stack));
        }
    }

    @Override
    public boolean cancelsPickup(Player player, ItemStack stack, @Nullable LivingEntity thrower) {
        EventContext event = EventContext.ofItem(stack);
        if (!cancel || !allows(player, thrower, null, event)) {
            return false;
        }
        fire(player, thrower, null, event);
        return true;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_item_pickup"), OnItemPickupTrait::new);
    }
}
