package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Runs when the player wakes up, with the bed as the "block" position. */
public class OnWakeUpTrait extends EventTrait {
    OnWakeUpTrait(JsonObject json) {
        super(json, null);
    }

    @Override
    public void onWakeUp(Player player, @Nullable BlockPos bed) {
        fire(player, null, bed, EventContext.NONE);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_wake_up"), OnWakeUpTrait::new);
    }
}
