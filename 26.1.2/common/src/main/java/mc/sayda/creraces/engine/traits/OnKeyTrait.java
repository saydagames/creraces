package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.world.entity.player.Player;

/**
 * Runs when the player presses a key binding, like "key.attack", or every tick with "continuous".
 * Doesn't stop the key's normal use. Reported by the client (see KeyTraitInput).
 */
public class OnKeyTrait extends EventTrait {
    private final String key;
    private final boolean continuous;

    OnKeyTrait(JsonObject json) {
        super(json, null);
        this.key = GsonHelper.getAsString(json, "key");
        this.continuous = GsonHelper.getAsBoolean(json, "continuous", false);
    }

    public String key() {
        return key;
    }

    public boolean continuous() {
        return continuous;
    }

    public void press(Player player) {
        fire(player, null, null, EventContext.NONE);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_key"), OnKeyTrait::new);
    }
}
