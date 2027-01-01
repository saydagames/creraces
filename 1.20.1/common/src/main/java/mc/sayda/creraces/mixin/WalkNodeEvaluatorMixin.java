package mc.sayda.creraces.mixin;

import mc.sayda.creraces.CreRaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mobs path around blocks in the creraces:fence_pathing tag as they do around fences. A block that is
 * only not pathfindable counts as solid ground, so mobs would still climb onto it.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin {
    @Unique
    private static final TagKey<Block> creraces$FENCE_PATHING =
            TagKey.create(Registries.BLOCK, CreRaces.id("fence_pathing"));

    @Inject(method = "getBlockPathTypeRaw(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/level/pathfinder/BlockPathTypes;", at = @At("HEAD"), cancellable = true)
    private static void creraces$fencePathing(BlockGetter level, BlockPos pos,
            CallbackInfoReturnable<BlockPathTypes> cir) {
        if (level.getBlockState(pos).is(creraces$FENCE_PATHING)) {
            cir.setReturnValue(BlockPathTypes.FENCE);
        }
    }
}
