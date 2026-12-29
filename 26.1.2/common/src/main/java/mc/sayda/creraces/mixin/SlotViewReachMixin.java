package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Measures a menu's reach to the slot's real position. */
@Mixin(Player.class)
public abstract class SlotViewReachMixin {

    @Inject(method = "isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z", at = @At("HEAD"),
            cancellable = true)
    private void creraces$slotReach(BlockPos pos, double extraReach, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos)) {
            Player player = (Player) (Object) this;
            BlockPos real = SlotView.toRealBlock(player.level(), pos);
            cir.setReturnValue(real != null && player.isWithinBlockInteractionRange(real, extraReach));
        }
    }
}
