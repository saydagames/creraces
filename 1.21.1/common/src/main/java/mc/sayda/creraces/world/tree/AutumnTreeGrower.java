package mc.sayda.creraces.world.tree;

import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import java.util.Optional;

/** An autumn oak in one colour. One in ten is a fancy one, like for oak saplings. */
public final class AutumnTreeGrower {
    private AutumnTreeGrower() {}

    public static TreeGrower of(String colour) {
        return new TreeGrower("creraces_autumn_" + colour, 0.1F,
                Optional.empty(), Optional.empty(),
                Optional.of(tree("fairy_autumn_oak_" + colour)),
                Optional.of(tree("fairy_autumn_fancy_oak_" + colour)),
                Optional.empty(), Optional.empty());
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> tree(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, name));
    }
}
