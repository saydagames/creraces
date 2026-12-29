package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows large blocks as normal ones to blocks that check if they can stay (see LargeSurvivalCheckMixin). */
@Mixin(Level.class)
public abstract class LargeSurvivalViewMixin {

    @ModifyReturnValue(method = "getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("RETURN"))
    private BlockState creraces$largeSeenFromReal(BlockState state, @Local(argsOnly = true) BlockPos pos) {
        return state.getBlock() instanceof LargeBlock ? LargeBuild.seenFromReal((Level) (Object) this, pos, state)
                : state;
    }
}
