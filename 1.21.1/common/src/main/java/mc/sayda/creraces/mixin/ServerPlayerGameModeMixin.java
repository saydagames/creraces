package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.race.LargeMining;
import mc.sayda.creraces.race.MiningRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/** Tells MiningRules which block is being broken, and breaks the rest of the cell for Large Mine. */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;
    @Unique
    @Nullable
    private BlockPos creraces$minedBefore;

    @Inject(method = "destroyBlock", at = @At("HEAD"))
    private void creraces$startBreaking(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        creraces$minedBefore = MiningRules.begin(pos);
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void creraces$stopBreaking(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        MiningRules.end(creraces$minedBefore);
    }

    // Only blocks the player mined, right away or delayed by lag, not ones that mods break for them
    @WrapOperation(method = {"destroyAndAck", "tick"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayerGameMode;destroyBlock(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean creraces$mineCell(ServerPlayerGameMode gameMode, BlockPos pos, Operation<Boolean> original) {
        boolean wholeCell = LargeMining.applies(player, level, pos);
        // Copied, since it may break
        ItemStack tool = player.getMainHandItem().isEmpty() ? null : player.getMainHandItem();
        boolean broken = original.call(gameMode, pos);
        if (broken && wholeCell) {
            LargeMining.breakRest(player, level, pos, tool);
        }
        return broken;
    }
}
