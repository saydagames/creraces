package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.world.entity.player.Player;

/** Runs when the player leaves this race, just before it's gone. */
public class OnDeselectTrait extends EventTrait {
    OnDeselectTrait(JsonObject json) {
        super(json, null);
    }

    @Override
    public void onDeselect(Player player) {
        fire(player, null, null, EventContext.NONE);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_deselect"), OnDeselectTrait::new);
    }
}
