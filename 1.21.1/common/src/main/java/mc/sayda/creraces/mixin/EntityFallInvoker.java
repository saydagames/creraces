package mc.sayda.creraces.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For fall damage of possessed mobs (see Possession.receiveBodyMove). */
@Mixin(Entity.class)
public interface EntityFallInvoker {
    @Invoker("checkFallDamage")
    void creraces$checkFallDamage(double fallen, boolean onGround, BlockState landedOn, BlockPos pos);
}
