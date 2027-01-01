package mc.sayda.creraces.fabric.compat;

import dev.ftb.mods.ftbteams.api.fabric.FTBTeamsEvents;
import mc.sayda.creraces.compat.ftb.FtbTeams;

/** Adds friendly fire to FTB Teams' team settings. Only load this class if FTB Teams is installed. */
public class FtbTeamsFabric {
    public static void register() {
        FTBTeamsEvents.COLLECT_TEAM_PROPERTIES.register(data -> data.addProperty(FtbTeams.FRIENDLY_FIRE));
    }
}
