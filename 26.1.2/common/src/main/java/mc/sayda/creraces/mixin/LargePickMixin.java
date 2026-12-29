package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import javax.annotation.Nullable;

/** Copies the large block's own data when picking with Ctrl in creative, not the holder's. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class LargePickMixin {

    @WrapOperation(method = "addBlockDataToItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    @Nullable
    private static BlockEntity creraces$pickedLargeData(ServerLevel level, BlockPos pos,
            Operation<BlockEntity> original) {
        if (!level.getBlockState(pos).is(ModBlocks.LARGE_BLOCK.get())) {
            return original.call(level, pos);
        }
        return level.getBlockEntity(LargeBuild.cornerOf(pos)) instanceof LargeBlockEntity large
                ? large.getSlotEntity(0) : null;
    }
}
