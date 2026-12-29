package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge adds a snapshot to vanilla's record of each predicted block. Slots have no record (see
 * SlotPredictionMixin), so skip it.
 */
@Mixin(BlockStatePredictionHandler.class)
public class SlotPredictionSnapshotMixin {

    @Inject(method = "retainSnapshot(Lnet/minecraft/core/BlockPos;Lnet/neoforged/neoforge/common/util/BlockSnapshot;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void creraces$leaveSlotsToTheirHolder(BlockPos pos, BlockSnapshot snapshot, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
        }
    }
}
