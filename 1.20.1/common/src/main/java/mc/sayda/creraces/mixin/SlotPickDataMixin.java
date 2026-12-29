package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import javax.annotation.Nullable;

/** Copies the slot's own data when picking with Ctrl in creative, not the holder's. */
@Mixin(Minecraft.class)
public class SlotPickDataMixin {

    @WrapOperation(method = "pickBlock()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    @Nullable
    private BlockEntity creraces$pickedSlotData(ClientLevel level, BlockPos pos, Operation<BlockEntity> original) {
        return ((Minecraft) (Object) this).hitResult instanceof BlockHitResult hit
                && SlotView.isHolderBlock(level.getBlockState(pos))
                ? SlotView.pickedBlockEntity(level, hit) : original.call(level, pos);
    }
}
