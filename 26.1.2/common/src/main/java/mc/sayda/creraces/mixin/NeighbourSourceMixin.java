package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mc.sayda.creraces.block.scaled.NeighbourSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// See NeighbourSource
@Mixin(targets = "net.minecraft.world.level.redstone.CollectingNeighborUpdater$MultiNeighborUpdate")
public abstract class NeighbourSourceMixin {
    @Shadow
    @Final
    private BlockPos sourcePos;

    @WrapMethod(method = "runNext")
    private boolean creraces$noteSource(Level level, Operation<Boolean> original) {
        NeighbourSource.set(sourcePos);
        try {
            return original.call(level);
        } finally {
            NeighbourSource.set(null);
        }
    }
}
