package mc.sayda.creraces.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import javax.annotation.Nullable;

@Mixin(BucketItem.class)
public interface BucketItemInvoker {
    @Invoker("playEmptySound")
    void creraces$playEmptySound(@Nullable LivingEntity user, LevelAccessor level, BlockPos pos);
}
