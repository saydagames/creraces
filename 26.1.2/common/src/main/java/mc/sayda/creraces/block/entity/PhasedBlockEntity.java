package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("original", BlockState.CODEC, original);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        original = input.read("original", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
    }
}
