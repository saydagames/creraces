package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.MiniBlock;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Whether mini and large blocks are solid, and whether others can attach to them. A mini block's
 * face counts if anything in it touches that face.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateSolidityMixin {

    @Shadow
    public abstract Block getBlock();

    // Vanilla calculates this once per state, which doesn't work here. These blocks keep it in
    // their state instead (see SlotView.isSolid)
    @Inject(method = "calculateSolid()Z", at = @At("HEAD"), cancellable = true)
    private void creraces$holderSolid(CallbackInfoReturnable<Boolean> cir) {
        if (getBlock() instanceof MiniBlock || getBlock() instanceof LargeBlock) {
            cir.setReturnValue(((BlockState) (Object) this).getValue(MiniBlock.SOLID));
        }
    }

    @Inject(method = "isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/SupportType;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$isMiniFaceSturdy(BlockGetter level, BlockPos pos, Direction face,
            SupportType supportType, CallbackInfoReturnable<Boolean> cir) {
        if (!(this.getBlock() instanceof MiniBlock) || !(level.getBlockEntity(pos) instanceof MiniBlockEntity mini))
            return;

        int last = MiniBlockEntity.SIZE - 1;
        int xStart = (face == Direction.EAST) ? last : 0;
        int xEnd = (face == Direction.WEST) ? 0 : last;
        int yStart = (face == Direction.UP) ? last : 0;
        int yEnd = (face == Direction.DOWN) ? 0 : last;
        int zStart = (face == Direction.SOUTH) ? last : 0;
        int zEnd = (face == Direction.NORTH) ? 0 : last;

        for (int x = xStart; x <= xEnd; x++) {
            for (int y = yStart; y <= yEnd; y++) {
                for (int z = zStart; z <= zEnd; z++) {
                    if (!mini.getSlot(x, y, z).isAir()) {
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }
    }
}
