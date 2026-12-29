package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * The "entity" field of actions and conditions, "self" or "target". AUTO is the target if there is
 * one, otherwise the caster.
 */
public enum EntitySelector {
    AUTO, SELF, TARGET;

    /** Null if there is no target. "self" can also be a clone (see CastSource). */
    @Nullable
    public LivingEntity resolve(Player caster, @Nullable LivingEntity target) {
        LivingEntity self = CastSource.self(caster);
        return switch (this) {
            case AUTO -> target != null ? target : self;
            case SELF -> self;
            case TARGET -> target;
        };
    }

    public static EntitySelector fromJson(JsonObject json, EntitySelector fallback) {
        if (!json.has("entity") || !json.get("entity").isJsonPrimitive()) {
            return fallback;
        }
        String name = json.get("entity").getAsString();
        return switch (name) {
            case "self" -> SELF;
            case "target" -> TARGET;
            default -> {
                CreRaces.LOGGER.error("Unknown entity '{}' (expected \"self\" or \"target\") in {}", name, json);
                yield fallback;
            }
        };
    }
}
