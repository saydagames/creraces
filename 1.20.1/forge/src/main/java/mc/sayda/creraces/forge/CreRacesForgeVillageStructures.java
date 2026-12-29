package mc.sayda.creraces.forge;

import mc.sayda.creraces.village.VillageStructureInjector;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerAboutToStartEvent;

/** Adds the guild hut to villages, see VillageStructureInjector. */
public final class CreRacesForgeVillageStructures {
    private CreRacesForgeVillageStructures() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(
                (ServerAboutToStartEvent event) -> VillageStructureInjector.inject(event.getServer()));
    }
}
