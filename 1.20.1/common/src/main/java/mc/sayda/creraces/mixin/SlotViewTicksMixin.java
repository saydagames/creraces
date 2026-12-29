package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.ticks.LevelTicks;
import net.minecraft.world.ticks.ScheduledTick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Passes ticks at virtual positions on to the mini or large block. */
@Mixin(LevelTicks.class)
public abstract class SlotViewTicksMixin implements SlotView.TicksLevel {

    // Set by SlotViewServerLevelMixin, null for other tick lists
    @Unique
    private Level creraces$level;

    @Override
    public void creraces$setLevel(Level level) {
        creraces$level = level;
    }

    @Inject(method = "schedule(Lnet/minecraft/world/ticks/ScheduledTick;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$slotSchedule(ScheduledTick<?> tick, CallbackInfo ci) {
        if (SlotView.isVirtual(tick.pos())) {
            ci.cancel();
            if (creraces$level != null) {
                SlotView.scheduleTick(creraces$level, tick);
            }
        }
    }

    @Inject(method = "hasScheduledTick(Lnet/minecraft/core/BlockPos;Ljava/lang/Object;)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotHasTick(BlockPos pos, Object type, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(creraces$level != null && SlotView.hasScheduledTick(creraces$level, pos, type));
        }
    }

    @Inject(method = "willTickThisTick(Lnet/minecraft/core/BlockPos;Ljava/lang/Object;)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotTicksNow(BlockPos pos, Object type, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(false);
        }
    }
}
