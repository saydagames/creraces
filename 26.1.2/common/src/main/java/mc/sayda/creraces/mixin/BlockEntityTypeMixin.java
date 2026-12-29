package mc.sayda.creraces.mixin;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Only operators can place an Item Shop with data, like command blocks
@Mixin(BlockEntityType.class)
public abstract class BlockEntityTypeMixin {

    @Inject(method = "onlyOpCanSetNbt", at = @At("HEAD"), cancellable = true)
    private void creraces$opOnlyItemShop(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == ModBlocks.ITEM_SHOP_ENTITY.get()) {
            cir.setReturnValue(true);
        }
    }
}
