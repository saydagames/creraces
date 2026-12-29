package mc.sayda.creraces.worldgen;

import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.EssenceClusterBlock;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import javax.annotation.Nullable;
import java.util.List;

public class EssenceVortexFeature extends Feature<NoneFeatureConfiguration> {

    public EssenceVortexFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!CreRacesConfig.ESSENCE_VORTEX_WORLDGEN_ENABLED.get()) return false;
        WorldGenLevel level = ctx.level();
        BlockPos origin = ctx.origin(); // surface Y, from the heightmap placement modifier
        RandomSource random = ctx.random();

        List<EssenceType> types = VortexBlacklist.allowedIn(level.getLevel().dimension());
        if (types.isEmpty()) return false;
        EssenceType chosenType = types.get(random.nextInt(types.size()));

        Block vortexBlock = EssenceRegistry.VORTEXES.get(chosenType).get();
        Block clusterBlock = EssenceRegistry.CLUSTERS.get(chosenType).get();

        // In the Nether the heightmap is the roof, look for a floor below it
        if (level.getLevel().dimensionType().hasCeiling()) {
            origin = findFloor(level, origin);
            if (origin == null) return false;
        }
        if (!level.getFluidState(origin).isEmpty()) return false;
        // Not above the void in the End
        BlockPos below = origin.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;

        // It needs four free blocks above the ground
        for (int i = 1; i <= 4; i++) {
            if (!level.isEmptyBlock(origin.above(i))) return false;
        }

        level.setBlock(origin.above(4), vortexBlock.defaultBlockState(), 2);

        // Clusters on the ground around it
        int targetCount = 4 + random.nextInt(5); // 4-8 clusters
        int placed = 0;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int attempt = 0; attempt < 60 && placed < targetCount; attempt++) {
            int dx = random.nextInt(11) - 5;
            int dz = random.nextInt(11) - 5;
            if (dx * dx + dz * dz > 25) continue; // a circle five blocks out

            // Look a few blocks up and down for the ground
            for (int dy = 3; dy >= -4; dy--) {
                mutable.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                BlockState ground = level.getBlockState(mutable);
                BlockPos abovePos = mutable.above();
                if (!ground.isAir() && level.isEmptyBlock(abovePos)
                        && ground.isFaceSturdy(level, mutable, Direction.UP)) {
                    level.setBlock(abovePos,
                            clusterBlock.defaultBlockState().setValue(EssenceClusterBlock.FACING, Direction.UP), 2);
                    placed++;
                    break;
                }
            }
        }

        return true;
    }

    /** The highest floor below the roof with enough space, or null. */
    @Nullable
    private static BlockPos findFloor(WorldGenLevel level, BlockPos origin) {
        int roof = level.getMinBuildHeight() + level.getLevel().dimensionType().logicalHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin.getX(), Math.min(origin.getY(), roof) - 6,
                origin.getZ());
        for (; pos.getY() > level.getMinBuildHeight(); pos.move(Direction.DOWN)) {
            if (level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above(4))
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return pos.immutable();
            }
        }
        return null;
    }
}
