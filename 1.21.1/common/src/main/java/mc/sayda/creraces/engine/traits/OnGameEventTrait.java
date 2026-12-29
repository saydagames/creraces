package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Runs for game events within "radius" (up to 64) of the player, only for "events" if set. The
 * target is the entity that caused it. Steps and the like happen often, so use a "cooldown".
 */
public class OnGameEventTrait extends EventTrait {
    private final List<String> events;
    private final ScalingValue radius;

    OnGameEventTrait(JsonObject json) {
        super(json, null);
        this.radius = ScalingValue.fromJson(json, "radius", 16.0);
        this.events = GsonHelper.getStringList(json, "events");
    }

    /** Empty for all events. */
    public List<String> events() {
        return events;
    }

    public void hear(Player player, Vec3 pos, @Nullable LivingEntity source) {
        double range = radius.evaluate(player);
        if (player.position().distanceToSqr(pos) <= range * range) {
            fire(player, source, BlockPos.containing(pos), EventContext.NONE);
        }
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_game_event"), OnGameEventTrait::new);
    }
}
