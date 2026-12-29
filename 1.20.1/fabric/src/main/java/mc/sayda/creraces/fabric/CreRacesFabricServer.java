package mc.sayda.creraces.fabric;

import mc.sayda.creraces.worldgen.VeilwoodBiomeInjector;
import net.fabricmc.api.DedicatedServerModInitializer;

public class CreRacesFabricServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        // After TerraBlender has loaded its config, see CreRacesFabric
        VeilwoodBiomeInjector.init();
    }
}
