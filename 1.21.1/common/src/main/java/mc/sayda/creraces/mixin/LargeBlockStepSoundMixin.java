package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Uses the block's own step sound. Only needed on Fabric, NeoForge has LargeBlock.getSoundType. */
@Mixin(Entity.class)
public abstract class LargeBlockStepSoundMixin {
    @ModifyVariable(method = "playStepSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), argsOnly = true)
    private BlockState creraces$largeBlockStepsOnItsBlock(BlockState state, BlockPos pos) {
        return LargeBuild.standIn(((Entity) (Object) this).level(), pos, state);
    }
}
