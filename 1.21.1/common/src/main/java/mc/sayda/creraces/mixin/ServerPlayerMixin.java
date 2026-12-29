package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.IKeptInventory;
import mc.sayda.creraces.util.ISleepSlotTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    // Pretends there is a bed for mini and large beds and SleepAction, since startSleepInBed checks
    // for a BedBlock. NeoForge moves that code to a lambda for its event, so only one of the two
    // targets matches
    @WrapOperation(method = { "startSleepInBed",
            "lambda$startSleepInBed$13" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 1)
    private BlockState creraces$spoofMiniblockBedState(Level level, BlockPos pos, Operation<BlockState> original) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.getTags().contains("creraces_force_sleep")) {
            return Blocks.RED_BED.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, player.getDirection())
                    .setValue(BedBlock.PART, BedPart.HEAD);
        }

        BlockState state = original.call(level, pos);
        boolean holds = state.is(ModBlocks.MINI_BLOCK.get()) || state.is(ModBlocks.LARGE_BLOCK.get());
        if (holds && level.getBlockEntity(pos) instanceof SlotHolderEntity holder) {
            int slot = (Object) this instanceof ISleepSlotTracker tracker ? tracker.creraces$getSleepSlot() : -1;
            if (slot < 0 || slot >= holder.slotCount()) {
                slot = holder.findBedSlot();
            }

            if (slot >= 0) {
                BlockState bedState = holder.getSlot(slot);
                if (bedState.getBlock() instanceof BedBlock) {
                    return Blocks.RED_BED.defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING,
                                    bedState.getValue(HorizontalDirectionalBlock.FACING))
                            .setValue(BedBlock.PART, BedPart.HEAD);
                }
            }
        }
        return state;
    }

    // Vanilla's reach of 3 blocks to the side and 2 up or down, doubled for large beds
    @Inject(method = "bedInRange(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"),
            cancellable = true)
    private void creraces$reachLargeBed(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (!player.level().getBlockState(pos).is(ModBlocks.LARGE_BLOCK.get())) {
            return;
        }
        int size = SlotView.Kind.LARGE.blocksPerSide;
        Vec3 head = Vec3.atLowerCornerOf(pos).add(size / 2.0, 0.0, size / 2.0);
        Vec3 foot = head.add(Vec3.atLowerCornerOf(direction.getOpposite().getNormal()).scale(size));
        cir.setReturnValue(creraces$inBedReach(player, head, size) || creraces$inBedReach(player, foot, size));
    }

    @Unique
    private static boolean creraces$inBedReach(ServerPlayer player, Vec3 bed, int scale) {
        return Math.abs(player.getX() - bed.x) <= 3.0 * scale && Math.abs(player.getY() - bed.y) <= 2.0 * scale
                && Math.abs(player.getZ() - bed.z) <= 3.0 * scale;
    }

    @Inject(method = "bedBlocked", at = @At("HEAD"), cancellable = true)
    private void creraces$bypassMiniblockSolidCheck(BlockPos pos, Direction direction,
            CallbackInfoReturnable<Boolean> cir) {
        BlockState state = ((ServerPlayer) (Object) this).level().getBlockState(pos);
        if (state.is(ModBlocks.MINI_BLOCK.get()) || state.is(ModBlocks.LARGE_BLOCK.get())) {
            cir.setReturnValue(false);
        }
    }

    // creraces:keep_inventory, copies items and experience like the gamerule (see PlayerDeathMixin)
    @ModifyExpressionValue(method = "restoreFrom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean creraces$restoreKeptInventory(boolean keepInventory,
            @Local(argsOnly = true) ServerPlayer oldPlayer) {
        return keepInventory || ((IKeptInventory) oldPlayer).creraces$keptInventory();
    }

    @Inject(method = "setRespawnPosition", at = @At("HEAD"), cancellable = true)
    private void creraces$cancelForcedSleepRespawn(ResourceKey<Level> dimension,
            @Nullable BlockPos pos, float angle, boolean forced, boolean sendMessage,
            CallbackInfo ci) {
        if (((ServerPlayer) (Object) this).getTags().contains("creraces_force_sleep")) {
            ci.cancel();
        }
    }
}
