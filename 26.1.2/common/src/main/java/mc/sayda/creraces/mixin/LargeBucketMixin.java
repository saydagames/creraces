package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/** Pours buckets into large blocks, see LargeBuild.pour. NeoForge has its own overload (see LargeBucketLoaderMixin). */
@Mixin(BucketItem.class)
public abstract class LargeBucketMixin {

    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$pourLarge(@Nullable LivingEntity user, Level level, BlockPos pos,
            @Nullable BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
        Player player = user instanceof Player p ? p : null;
        Boolean poured = LargeBuild.pour((BucketItem) (Object) this, player, level, pos, hit);
        if (poured != null) {
            cir.setReturnValue(poured);
        }
    }
}
