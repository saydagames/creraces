package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.engine.TraitDispatch;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Stops blocks from being placed, for creraces:block_place with "cancel" (see BlockPlaceTrait)
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @ModifyReturnValue(method = "canPlace", at = @At("RETURN"))
    private boolean creraces$refusePlace(boolean canPlace, BlockPlaceContext context, BlockState state) {
        Player player = context.getPlayer();
        if (!canPlace || player == null) {
            return canPlace;
        }
        BlockPos pos = context.getClickedPos();
        return !TraitDispatch.runUntilTrue("refusesBlockPlace", player,
                trait -> trait.refusesBlockPlace(player, pos, state));
    }
}
