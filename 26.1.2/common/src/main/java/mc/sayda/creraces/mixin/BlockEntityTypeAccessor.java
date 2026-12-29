package mc.sayda.creraces.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Set;

/** For creating block entity types, and adding modded signs to SIGN and HANGING_SIGN. */
@Mixin(BlockEntityType.class)
public interface BlockEntityTypeAccessor {
    @Invoker("<init>")
    static <T extends BlockEntity> BlockEntityType<T> creraces$create(
            BlockEntityType.BlockEntitySupplier<? extends T> factory, Set<Block> validBlocks) {
        throw new UnsupportedOperationException("Mixin not applied");
    }

    @Accessor("validBlocks")
    Set<Block> creraces$getValidBlocks();

    @Accessor("validBlocks")
    @Mutable
    void creraces$setValidBlocks(Set<Block> validBlocks);
}
