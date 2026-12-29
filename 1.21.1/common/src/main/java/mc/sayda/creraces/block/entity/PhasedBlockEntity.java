package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers the original block of a phased block. */
@SuppressWarnings("null")
public class PhasedBlockEntity extends BlockEntity {
    private BlockState original = Blocks.AIR.defaultBlockState();

    public PhasedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PHASED_BLOCK_ENTITY.get(), pos, state);
    }

    public BlockState original() {
        return original;
    }

    public void setOriginal(BlockState original) {
        this.original = original;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("original", NbtUtils.writeBlockState(original));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        original = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("original"));
    }
}
