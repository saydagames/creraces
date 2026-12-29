package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Falling blocks stay in their slots. They still get an entity, but it isn't spawned. */
@Mixin(FallingBlockEntity.class)
public abstract class SlotViewFallingMixin {

    @Inject(method = "fall(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/entity/item/FallingBlockEntity;",
            at = @At("HEAD"), cancellable = true)
    private static void creraces$slotFall(Level level, BlockPos pos, BlockState state,
            CallbackInfoReturnable<FallingBlockEntity> cir) {
        if (SlotView.isVirtual(pos)) {
            cir.setReturnValue(new FallingBlockEntity(EntityType.FALLING_BLOCK, level));
        }
    }
}
