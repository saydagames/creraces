package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.registry.ModAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// creraces:block_break_speed, like player.block_break_speed in 1.21. Not on the player's dig speed,
// since Forge replaces that method
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockBreakSpeedMixin {

    @ModifyReturnValue(method = "getDestroyProgress", at = @At("RETURN"))
    private float creraces$blockBreakSpeed(float progress, Player player, BlockGetter level, BlockPos pos) {
        AttributeInstance speed = player.getAttribute(ModAttributes.BLOCK_BREAK_SPEED.get());
        return speed != null ? progress * (float) speed.getValue() : progress;
    }
}
