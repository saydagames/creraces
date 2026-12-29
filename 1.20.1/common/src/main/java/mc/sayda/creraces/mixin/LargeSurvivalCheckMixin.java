package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Marks when a block checks if it can stay, to let it see large blocks as normal ones (see
 * LargeBuild.seenFromReal and LargeSurvivalViewMixin). Slots do the same (see
 * SlotView.checkStaying).
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class LargeSurvivalCheckMixin {

    @WrapOperation(method = "canSurvive(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;canSurvive(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean creraces$seeLargeBlocks(Block block, BlockState state, LevelReader level, BlockPos pos,
            Operation<Boolean> original) {
        if (!(level instanceof Level)) {
            return original.call(block, state, level, pos);
        }
        // Slots already see large blocks through SlotView
        if (SlotView.isVirtual(pos)) {
            return SlotView.checkStaying(pos, () -> original.call(block, state, level, pos));
        }
        LargeBuild.startSurvivalCheck();
        try {
            return original.call(block, state, level, pos);
        } finally {
            LargeBuild.endSurvivalCheck();
        }
    }
}
