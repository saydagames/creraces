package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.engine.Resources;
import mc.sayda.creraces.engine.ScalingValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Possesses the target (see Possession). Fails for #creraces:unpossessable, if the config doesn't
 * allow it, or if either one is already part of a possession. "upkeep" is the cost for mobs,
 * "escape" how hard it is for players to break free.
 */
public class PossessAction implements ActionRegistry.RaceAction {
    @Nullable
    private final Possession.Upkeep upkeep;
    private final Possession.Escape escape;

    private PossessAction(@Nullable Possession.Upkeep upkeep, Possession.Escape escape) {
        this.upkeep = upkeep;
        this.escape = escape;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        return target != null && player instanceof ServerPlayer spirit
                && Possession.start(spirit, target, upkeep, escape);
    }

    @Nullable
    private static Possession.Upkeep upkeepFrom(JsonObject json) {
        if (!json.has("upkeep")) {
            return null;
        }
        JsonObject upkeep = GsonHelper.getAsJsonObject(json, "upkeep");
        String name = GsonHelper.getAsString(upkeep, "resource", "mana");
        Resources.Resource resource = Resources.get(name);
        if (resource == null) {
            throw new IllegalArgumentException("unknown resource '" + name + "'; known: " + Resources.knownNames());
        }
        return new Possession.Upkeep(resource, ScalingValue.fromJson(upkeep, "base", 0.0),
                ScalingValue.fromJson(upkeep, "per_health", 0.0),
                GsonHelper.getAsDouble(upkeep, "boss_multiplier", 1.0));
    }

    private static Possession.Escape escapeFrom(JsonObject json) {
        if (!json.has("escape")) {
            return Possession.Escape.DEFAULT;
        }
        JsonObject escape = GsonHelper.getAsJsonObject(json, "escape");
        Possession.Escape fallback = Possession.Escape.DEFAULT;
        int hits = GsonHelper.getAsInt(escape, "hits", fallback.hits());
        float zone = GsonHelper.getAsFloat(escape, "zone", fallback.zone());
        int sweepTicks = GsonHelper.getAsInt(escape, "sweep_ticks", fallback.sweepTicks());
        int stunTicks = GsonHelper.getAsInt(escape, "stun_ticks", fallback.stunTicks());
        if (hits < 1 || zone <= 0 || zone > 1 || sweepTicks < 2 || stunTicks < 0) {
            throw new IllegalArgumentException("escape needs hits of at least 1, a zone above 0 and up to 1, "
                    + "sweep_ticks of at least 2 and stun_ticks of at least 0");
        }
        return new Possession.Escape(hits, zone, sweepTicks, stunTicks);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("possess"), json -> new PossessAction(upkeepFrom(json), escapeFrom(json)));
    }
}
