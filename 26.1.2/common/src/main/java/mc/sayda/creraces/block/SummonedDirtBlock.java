package mc.sayda.creraces.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Throwaway dirt from CreRaces Classic. No built-in ability places it. */
@SuppressWarnings("null")
public class SummonedDirtBlock extends Block {
    public SummonedDirtBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static BlockBehaviour.Properties getDefaultProperties() {
        return BlockBehaviour.Properties.of().sound(SoundType.GRAVEL).instabreak().replaceable();
    }

    @Override
    public int getLightDampening(BlockState state) {
        return 15;
    }
}
