package mc.sayda.creraces.race;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.engine.traits.PassivesTrait;
import net.minecraft.world.entity.player.Player;

import java.util.Set;

/**
 * A player's passives as they are right now: their race's own, with whatever their
 * creraces:passives traits grant at the moment laid on top. Read passives through here rather
 * than from the race, so a granted passive works everywhere a race-wide one does.
 */
public final class RacePassives {
    private RacePassives() {
    }

    /** The player's passives, or Race.Passives.DEFAULT when they have no race. */
    public static Race.Passives of(Player player) {
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null) {
            return Race.Passives.DEFAULT;
        }
        Race race = RaceRegistry.get(vars.getRace());
        Race.Passives passives = race != null && race.passives() != null ? race.passives() : Race.Passives.DEFAULT;

        Set<String> granted = vars.getGrantedPassives();
        if (granted.isEmpty()) {
            return passives;
        }
        for (RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof PassivesTrait grant && granted.contains(grant.getTraitId())) {
                passives = passives.with(grant.passives(), grant.keys());
            }
        }
        return passives;
    }
}
