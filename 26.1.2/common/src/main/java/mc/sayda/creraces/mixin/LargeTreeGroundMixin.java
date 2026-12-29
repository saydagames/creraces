package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BiConsumer;

/** Turns large grass to dirt below a tree, see LargeBuild.growTreeOn. */
@Mixin(TrunkPlacer.class)
public abstract class LargeTreeGroundMixin {

    @Inject(method = "placeBelowTrunkBlock(Lnet/minecraft/world/level/WorldGenLevel;Ljava/util/function/BiConsumer;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)V",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$largeGround(WorldGenLevel worldGen, BiConsumer<BlockPos, BlockState> setter,
            RandomSource random, BlockPos pos, TreeConfiguration tree, CallbackInfo ci) {
        // World generation has no large blocks
        if (worldGen instanceof ServerLevel level && LargeBuild.growTreeOn(level, pos, tree, random)) {
            ci.cancel();
        }
    }
}
