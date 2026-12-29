package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks vanilla's packets for virtual positions, since only mini build's own check the mode. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SlotViewPacketGuardMixin {

    @Inject(method = "handleUseItemOn(Lnet/minecraft/network/protocol/game/ServerboundUseItemOnPacket;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$ignoreVirtualUse(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (SlotView.isVirtual(packet.getHitResult().getBlockPos())) {
            ci.cancel();
        }
    }

    @Inject(method = "handlePlayerAction(Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$ignoreVirtualAction(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (SlotView.isVirtual(packet.getPos())) {
            ci.cancel();
        }
    }
}
