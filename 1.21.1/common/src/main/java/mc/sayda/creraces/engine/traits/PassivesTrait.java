package mc.sayda.creraces.engine.traits;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceManager;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Grants race passives, written with the same keys as in a race file, while the condition holds:
 * "creraces:unaffected_by_lava": true for a fire form, say. Switches and lists add to the race's
 * own, and a number or interval replaces it. The server checks the condition and syncs which
 * grants hold, so the client sees them too. RacePassives.of reads the result.
 */
public class PassivesTrait implements TraitRegistry.RaceTrait {
    private static final int CONDITION_CHECK_INTERVAL = 5;

    private final Race.Passives passives;
    private final Set<String> keys;
    @Nullable
    private final Condition condition;
    private String traitId = "";

    private PassivesTrait(Race.Passives passives, Set<String> keys, @Nullable Condition condition) {
        this.passives = passives;
        this.keys = keys;
        this.condition = condition;
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide() || player.tickCount % CONDITION_CHECK_INTERVAL != 0) {
            return;
        }
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null) {
            return;
        }
        boolean holds = condition == null || condition.evaluate(player, null, null, null);
        Set<String> granted = vars.getGrantedPassives();
        if (holds ? granted.add(traitId) : granted.remove(traitId)) {
            vars.sync(player);
        }
    }

    public Race.Passives passives() {
        return passives;
    }

    /** The passive keys this trait names; the rest are left to the race. */
    public Set<String> keys() {
        return keys;
    }

    @Override
    public void setTraitId(String id) {
        this.traitId = id;
    }

    @Override
    public String getTraitId() {
        return traitId;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("passives"), json -> {
            Set<String> keys = new HashSet<>();
            for (String key : json.keySet()) {
                if (RaceManager.PASSIVE_KEYS.contains(key)) {
                    keys.add(key);
                } else if (key.startsWith("creraces:")) {
                    CreRaces.LOGGER.error("creraces:passives: '{}' isn't a race passive", key);
                }
            }
            return new PassivesTrait(RaceManager.parsePassives(json), Set.copyOf(keys),
                    ConditionRegistry.optional(json, "condition"));
        });
    }
}
