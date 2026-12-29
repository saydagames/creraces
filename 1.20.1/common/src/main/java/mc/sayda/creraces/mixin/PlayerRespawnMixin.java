package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Respawning next to mini and large beds. */
@Mixin(Player.class)
public abstract class PlayerRespawnMixin {

    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private static void creraces$supportMiniblockRespawn(ServerLevel level, BlockPos respawnPos, float angle,
            boolean forced, boolean conqueredEnd, CallbackInfoReturnable<Optional<Vec3>> cir) {
        BlockState state = level.getBlockState(respawnPos);
        if (!(state.is(ModBlocks.MINI_BLOCK.get()) || state.is(ModBlocks.LARGE_BLOCK.get()))
                || !(level.getBlockEntity(respawnPos) instanceof SlotHolderEntity holder)) {
            return;
        }

        // Beside the bed, like vanilla
        int slot = holder.findBedSlot();
        SlotHolderEntity.BedExit exit = slot < 0 ? null : holder.bedExit(slot, EntityType.PLAYER, angle);
        if (exit != null) {
            cir.setReturnValue(Optional.of(exit.position()));
        }
    }
}
