package mc.sayda.creraces.worldgen;

import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.Identifier;
import terrablender.api.Regions;

public class TerraBlenderIntegration {

    // Same as TerraBlender's default for vanilla, makes veilwood as common as mangrove
    private static final int VEILWOOD_REGION_WEIGHT = 10;

    public static void register() {
        Regions.register(new VeilwoodRegion(
                Identifier.fromNamespaceAndPath(CreRaces.MODID, "veilwood"), VEILWOOD_REGION_WEIGHT));
    }
}
