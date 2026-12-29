package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.CastSource;

import java.util.List;

/**
 * creraces:act_from runs "actions" from the target's position and view, the way clones do (see
 * CastSource). The player stays the caster for stats, teams and ownership. Fails without a target.
 */
public final class ActFromAction {
    private ActFromAction() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("act_from"), json -> {
            List<ActionRegistry.RaceAction> actions = ActionRegistry.listFromJson(json, "actions");
            return (player, target, slot, interactPos) -> {
                if (target == null) {
                    return false;
                }
                boolean[] succeeded = { true };
                CastSource.run(new CastSource.Replay(target, CastSource.damageMultiplier()),
                        () -> succeeded[0] = ActionRegistry.runChain(actions, player, target, slot, interactPos));
                return succeeded[0];
            };
        });
    }
}
