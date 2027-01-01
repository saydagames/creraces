package mc.sayda.creraces.neoforge.compat;

import dev.ftb.mods.ftbteams.api.neoforge.FTBTeamsEvent;
import mc.sayda.creraces.compat.ftb.FtbTeams;
import net.neoforged.neoforge.common.NeoForge;

/** Adds friendly fire to FTB Teams' team settings. Only load this class if FTB Teams is installed. */
public class FtbTeamsNeoForge {
    public static void register() {
        NeoForge.EVENT_BUS.addListener(FTBTeamsEvent.CollectTeamProperties.class,
                event -> event.addProperty(FtbTeams.FRIENDLY_FIRE));
    }
}
