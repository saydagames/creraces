package mc.sayda.creraces.neoforge.mixin;

import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * The loader's overload of BucketItem.emptyContents, see LargeBuild.pour. The one for vanilla's is
 * LargeBucketMixin.
 */
@Mixin(BucketItem.class)
public abstract class LargeBucketLoaderMixin {

    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void creraces$pourLarge(@Nullable LivingEntity user, Level level, BlockPos pos,
            @Nullable BlockHitResult hit, @Nullable ItemStack bucket, CallbackInfoReturnable<Boolean> cir) {
        Player player = user instanceof Player p ? p : null;
        Boolean poured = LargeBuild.pour((BucketItem) (Object) this, player, level, pos, hit);
        if (poured != null) {
            cir.setReturnValue(poured);
        }
    }
}
