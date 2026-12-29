package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Places large blocks while Large Build is on, see LargeBuild.place. */
@Mixin(BlockItem.class)
public abstract class LargeBuildPlaceMixin {

    @Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$placeLarge(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (LargeBuild.placesLarge(context)) {
            cir.setReturnValue(LargeBuild.place((BlockItem) (Object) this, context));
        }
    }
}
