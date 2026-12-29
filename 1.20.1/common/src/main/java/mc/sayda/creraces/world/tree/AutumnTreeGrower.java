package mc.sayda.creraces.world.tree;

import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** An autumn oak in one colour. One in ten is a fancy one, like for oak saplings. */
public class AutumnTreeGrower extends AbstractTreeGrower {
    private final ResourceKey<ConfiguredFeature<?, ?>> oak;
    private final ResourceKey<ConfiguredFeature<?, ?>> fancyOak;

    public AutumnTreeGrower(String colour) {
        this.oak = tree("fairy_autumn_oak_" + colour);
        this.fancyOak = tree("fairy_autumn_fancy_oak_" + colour);
    }

    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return random.nextInt(10) == 0 ? fancyOak : oak;
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> tree(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation(CreRaces.MODID, name));
    }
}
