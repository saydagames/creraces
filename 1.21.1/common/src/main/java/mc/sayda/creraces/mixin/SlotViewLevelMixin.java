package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Handles blocks and block entities at virtual positions (see SlotView). Real positions only cost one comparison. */
@Mixin(Level.class)
public abstract class SlotViewLevelMixin implements SlotView.CellsHolder {

    @Shadow
    @Final
    private Thread thread;

    @Unique
    private SlotView.Cells creraces$slotCells;

    @Override
    public SlotView.Cells creraces$slotCells() {
        if (creraces$slotCells == null) {
            creraces$slotCells = new SlotView.Cells((Level) (Object) this);
        }
        return creraces$slotCells;
    }

    @Override
    public boolean creraces$onLevelThread() {
        return Thread.currentThread() == thread;
    }

    @Inject(method = "getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotBlockState(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(SlotView.getBlockState((Level) (Object) this, pos));
        }
    }

    @Inject(method = "getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotFluidState(BlockPos pos, CallbackInfoReturnable<FluidState> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(SlotView.getFluidState((Level) (Object) this, pos));
        }
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotSetBlock(BlockPos pos, BlockState state, int flags, int recursionLeft,
            CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(SlotView.setBlock((Level) (Object) this, pos, state, flags, recursionLeft));
        }
    }

    // Slots can't break real blocks
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotDestroyBlock(BlockPos pos, boolean drop, Entity breaker, int recursionLeft,
            CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos) && SlotView.realBlockAt((Level) (Object) this, pos) != null) {
            cir.setReturnValue(false);
        }
    }

    // Update comparators next to a slot. There are no chunks to check in virtual space
    @WrapOperation(method = "updateNeighbourForOutputSignal(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean creraces$slotNeighbourLoaded(Level level, BlockPos pos, Operation<Boolean> original) {
        return SlotView.isVirtual(pos) || original.call(level, pos);
    }

    // Finds real entities at the slot's scale, for pressure plates and hoppers
    @Inject(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotEntities(@Nullable Entity except, AABB area, Predicate<? super Entity> filter,
            CallbackInfoReturnable<List<Entity>> cir) {
        if (SlotView.isVirtual(area.minX)) {
            Level level = (Level) (Object) this;
            AABB real = SlotView.toReal(level, area);
            cir.setReturnValue(real == null ? new ArrayList<>() : level.getEntities(except, real, filter));
        }
    }

    @Inject(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",
            at = @At("HEAD"), cancellable = true)
    private <T extends Entity> void creraces$slotEntitiesOfType(EntityTypeTest<Entity, T> test, AABB area,
            Predicate<? super T> filter, List<? super T> output, int limit, CallbackInfo ci) {
        if (SlotView.isVirtual(area.minX)) {
            ci.cancel();
            Level level = (Level) (Object) this;
            AABB real = SlotView.toReal(level, area);
            if (real != null) {
                level.getEntities(test, real, filter, output, limit);
            }
        }
    }

    @Inject(method = "getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotBlockEntity(BlockPos pos, CallbackInfoReturnable<BlockEntity> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(SlotView.getBlockEntity((Level) (Object) this, pos));
        }
    }

    @Inject(method = "setBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotSetBlockEntity(BlockEntity entity, CallbackInfo ci) {
        if (SlotView.isVirtual(entity.getBlockPos())) {
            ci.cancel();
            SlotView.setBlockEntity((Level) (Object) this, entity);
        }
    }

    @Inject(method = "removeBlockEntity(Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$slotRemoveBlockEntity(BlockPos pos, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
            SlotView.removeBlockEntity((Level) (Object) this, pos);
        }
    }

    @Inject(method = "blockEntityChanged(Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$slotBlockEntityChanged(BlockPos pos, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
            SlotView.slotEntityChanged((Level) (Object) this, pos, false);
        }
    }

    // Virtual positions count as loaded
    @Inject(method = "isLoaded(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$slotLoaded(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(true);
        }
    }

    // Return an empty chunk to not load a real one
    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotChunk(int chunkX, int chunkZ, ChunkStatus status, boolean require,
            CallbackInfoReturnable<ChunkAccess> cir) {
        if (SlotView.isVirtual(chunkX << 4)) {
            cir.setReturnValue(SlotView.emptyChunk((Level) (Object) this, chunkX, chunkZ));
        }
    }
}
