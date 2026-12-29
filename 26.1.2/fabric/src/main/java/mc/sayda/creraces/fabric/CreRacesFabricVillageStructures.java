package mc.sayda.creraces.fabric;

import mc.sayda.creraces.village.VillageStructureInjector;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** Like CreRacesNeoForgeVillageStructures. SERVER_STARTING is also after loading registries but before the worlds. */
public final class CreRacesFabricVillageStructures {
    private CreRacesFabricVillageStructures() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(VillageStructureInjector::inject);
    }
}
