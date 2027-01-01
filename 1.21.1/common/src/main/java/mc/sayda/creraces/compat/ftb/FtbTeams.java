package mc.sayda.creraces.compat.ftb;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamManager;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.event.TeamEvent;
import dev.ftb.mods.ftbteams.api.property.BooleanProperty;
import mc.sayda.creraces.CreRaces;

import java.util.UUID;

/** Teams and allies from FTB Teams, used instead of race teams. Only load this class if FTB Teams is installed. */
public class FtbTeams {
    /** A switch in FTB Teams' own team settings. */
    public static final BooleanProperty FRIENDLY_FIRE = new BooleanProperty(CreRaces.id("friendly_fire"), false);

    public static void register() {
        TeamEvent.COLLECT_PROPERTIES.register(event -> event.add(FRIENDLY_FIRE));
    }

    /** False for members and allies, unless the attacker's team has friendly fire on. */
    public static boolean canHurt(UUID victim, UUID attacker) {
        if (!FTBTeamsAPI.api().isManagerLoaded()) {
            return true;
        }
        TeamManager manager = FTBTeamsAPI.api().getManager();
        Team team = manager.getTeamForPlayerID(attacker).orElse(null);
        if (team == null) {
            return true;
        }
        boolean friends = isFriend(team, victim)
                || manager.getTeamForPlayerID(victim).map(other -> isFriend(other, attacker)).orElse(false);
        return !friends || team.getProperty(FRIENDLY_FIRE);
    }

    public static boolean sameParty(UUID first, UUID second) {
        return FTBTeamsAPI.api().isManagerLoaded()
                && FTBTeamsAPI.api().getManager().arePlayersInSameTeam(first, second);
    }

    private static boolean isFriend(Team team, UUID player) {
        TeamRank rank = team.getRankForPlayer(player);
        return rank == TeamRank.ALLY || rank.isMemberOrBetter();
    }
}
