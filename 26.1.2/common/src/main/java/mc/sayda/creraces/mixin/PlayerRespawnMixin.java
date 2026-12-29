package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Respawning next to mini and large beds. Vanilla's helper returns a private record, so this
 * creates the TeleportTransition itself.
 */
@Mixin(ServerPlayer.class)
public abstract class PlayerRespawnMixin {

    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private void creraces$supportMiniblockRespawn(boolean consumeSpawnBlock,
            TeleportTransition.PostTeleportTransition postTransition,
            CallbackInfoReturnable<TeleportTransition> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ServerPlayer.RespawnConfig config = self.getRespawnConfig();
        if (config == null) {
            return;
        }
        BlockPos respawnPos = config.respawnData().pos();
        ServerLevel respawnLevel = self.level().getServer().getLevel(config.respawnData().dimension());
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
                : holder.bedExit(slot, EntityType.PLAYER, config.respawnData().yaw());
        if (exit != null) {
            cir.setReturnValue(new TeleportTransition(respawnLevel, exit.position(), Vec3.ZERO, exit.yaw(), 0.0f,
                    postTransition));
        }
    }
}
