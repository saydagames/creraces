package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Runs when an equipped item starts (on_power_gained) or stops (on_power_lost) giving the item
 * power "power". Defaults to its own power in an item power's file. See ItemPowerTracker.
 */
public class OnPowerChangeTrait extends EventTrait {
    private final ResourceLocation power;
    private final boolean gained;

    private OnPowerChangeTrait(JsonObject json, boolean gained) {
        super(json, null);
        this.power = ResourceLocation.parse(GsonHelper.getAsString(json, "power"));
        this.gained = gained;
    }

    @Override
    public void onPowerGained(Player player, ResourceLocation power) {
        if (gained && power.equals(this.power)) {
            fire(player, null, null, EventContext.NONE);
        }
    }

    @Override
    public void onPowerLost(Player player, ResourceLocation power) {
        if (!gained && power.equals(this.power)) {
            fire(player, null, null, EventContext.NONE);
        }
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_power_gained"), json -> new OnPowerChangeTrait(json, true));
        TraitRegistry.register(CreRaces.id("on_power_lost"), json -> new OnPowerChangeTrait(json, false));
    }
}
