package mc.sayda.creraces.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For setting how the mod's wood and leaves burn. Public in 1.21. */
@Mixin(FireBlock.class)
public interface FireBlockAccessor {
    @Invoker("setFlammable")
    void creraces$callSetFlammable(Block block, int encouragement, int flammability);
}
