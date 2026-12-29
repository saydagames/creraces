package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops drops while something takes out a slot, including from the block's other parts. That code
 * handles the drops itself (see SlotView.runWithoutDrops).
 */
@Mixin(Block.class)
public abstract class SlotViewDropsMixin {
    @Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$holdBackLoot(BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
        if (SlotView.isVirtual(pos) && SlotView.holdBackLoot(state, level, pos, null, null, ItemStack.EMPTY)) {
            ci.cancel();
        }
    }

    @Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$holdBackLootWithEntity(BlockState state, LevelAccessor level, BlockPos pos,
            BlockEntity blockEntity, CallbackInfo ci) {
        if (SlotView.isVirtual(pos) && SlotView.holdBackLoot(state, level, pos, blockEntity, null, ItemStack.EMPTY)) {
            ci.cancel();
        }
    }

    @Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$holdBackLootWithTool(BlockState state, Level level, BlockPos pos,
            BlockEntity blockEntity, Entity breaker, ItemStack tool, CallbackInfo ci) {
        if (SlotView.isVirtual(pos) && SlotView.holdBackLoot(state, level, pos, blockEntity, breaker, tool)) {
            ci.cancel();
        }
    }
}
