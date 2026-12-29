package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.MiniPickPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Picks the slot the player looks at. The server doesn't know which one that is, so MiniPickPacket tells it. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MiniPickMixin {

    @Inject(method = "handlePickItemFromBlock(Lnet/minecraft/core/BlockPos;Z)V", at = @At("HEAD"), cancellable = true)
    private void creraces$pickSlot(BlockPos pos, boolean includeData, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos)
                && minecraft.level.getBlockEntity(pos) instanceof MiniBlockEntity mini) {
            Vec3i aimed = MiniBlockEntity.slotHit(hit);
            if (!mini.getSlot(aimed.getX(), aimed.getY(), aimed.getZ()).isAir()) {
                BoundaryHandler.sendMiniPick(
                        new MiniPickPacket(pos, aimed.getX(), aimed.getY(), aimed.getZ(), includeData));
                ci.cancel();
            }
        }
    }
}
