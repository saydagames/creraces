package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Leaves slots out of vanilla's block prediction. The server never sends slots as blocks, so the
 * client would always undo them. The holder's update has the result.
 */
@Mixin(BlockStatePredictionHandler.class)
public class SlotPredictionMixin {

    @Inject(method = "retainKnownServerState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/player/LocalPlayer;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$leaveSlotsToTheirHolder(BlockPos pos, BlockState state, LocalPlayer player,
            CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
        }
    }
}
