package mc.sayda.creraces.block;

import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** A flowering drape that grows veil-willow berries. Stops ticking while it has berries. */
@SuppressWarnings("null")
public class VeilWillowDrapeFloweringBlock extends VeilWillowDrapeBlock {
    // Per random tick, about every 68 seconds by default
    private static final float GROW_CHANCE = 0.2f;

    public VeilWillowDrapeFloweringBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ModBlocks.FRUITING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ModBlocks.FRUITING);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(ModBlocks.FRUITING);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < GROW_CHANCE) {
            level.setBlockAndUpdate(pos, state.setValue(ModBlocks.FRUITING, true));
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!state.getValue(ModBlocks.FRUITING)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                    new ItemStack(ModItems.VEIL_WILLOW_BERRIES.get()));
            drop.setPickUpDelay(10);
            level.addFreshEntity(drop);
            level.setBlockAndUpdate(pos, state.setValue(ModBlocks.FRUITING, false));
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
