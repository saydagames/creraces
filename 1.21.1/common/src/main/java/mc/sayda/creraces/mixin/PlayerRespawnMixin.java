package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Respawning next to mini and large beds. Vanilla's helper returns a package-private record in
 * 1.21, so this creates the DimensionTransition itself.
 */
@Mixin(ServerPlayer.class)
public abstract class PlayerRespawnMixin {

    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private void creraces$supportMiniblockRespawn(boolean forced,
            DimensionTransition.PostDimensionTransition postTransition,
            CallbackInfoReturnable<DimensionTransition> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        BlockPos respawnPos = self.getRespawnPosition();
        if (respawnPos == null) {
            return;
        }
        ServerLevel respawnLevel = self.server.getLevel(self.getRespawnDimension());
        if (respawnLevel == null) {
            return;
        }

        BlockState state = respawnLevel.getBlockState(respawnPos);
        if (!(state.is(ModBlocks.MINI_BLOCK.get()) || state.is(ModBlocks.LARGE_BLOCK.get()))
                || !(respawnLevel.getBlockEntity(respawnPos) instanceof SlotHolderEntity holder)) {
            return;
        }

        // Beside the bed and facing it, like vanilla
        int slot = holder.findBedSlot();
        SlotHolderEntity.BedExit exit = slot < 0 ? null
                : holder.bedExit(slot, EntityType.PLAYER, self.getRespawnAngle());
        if (exit != null) {
            cir.setReturnValue(new DimensionTransition(respawnLevel, exit.position(), Vec3.ZERO, exit.yaw(), 0.0f,
                    postTransition));
        }
    }
}
