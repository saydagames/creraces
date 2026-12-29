package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.block.scaled.LargeBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Uses the block's blast resistance, see LargeBuild.blastResistance. */
@Mixin(ExplosionDamageCalculator.class)
public abstract class LargeBlockExplosionMixin {
    @ModifyReturnValue(method = "getBlockExplosionResistance(Lnet/minecraft/world/level/Explosion;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Ljava/util/Optional;",
            at = @At("RETURN"))
    private Optional<Float> creraces$largeBlockResistance(Optional<Float> resistance, Explosion explosion,
            BlockGetter getter, BlockPos pos, BlockState state, FluidState fluid) {
        return resistance.map(own -> LargeBuild.blastResistance(getter, pos, state, own));
    }
}
