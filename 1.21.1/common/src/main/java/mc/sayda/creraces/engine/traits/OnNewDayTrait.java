package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.world.entity.player.Player;

/** Runs at each sunrise while the player is online. */
public class OnNewDayTrait extends EventTrait {
    OnNewDayTrait(JsonObject json) {
        super(json, null);
    }

    @Override
    public void onNewDay(Player player) {
        fire(player, null, null, EventContext.NONE);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_new_day"), OnNewDayTrait::new);
    }
}
