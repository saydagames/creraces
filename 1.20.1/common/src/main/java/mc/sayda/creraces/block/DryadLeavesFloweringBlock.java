package mc.sayda.creraces.block;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;

/** Flowering dryad leaves. They grow dryad apples now and then, which only dryads can pick. */
public class DryadLeavesFloweringBlock extends LeavesBlock {
    private static final ResourceLocation DRYAD_RACE = new ResourceLocation("creraces", "dryad");
    // Per random tick
    private static final float FRUIT_CHANCE = 0.04f;

    public DryadLeavesFloweringBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ModBlocks.FRUITING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ModBlocks.FRUITING);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void randomTick(@Nonnull BlockState state, @Nonnull ServerLevel level, @Nonnull BlockPos pos,
            @Nonnull RandomSource random) {
        super.randomTick(state, level, pos, random);
        // super may have decayed this block
        if (!level.getBlockState(pos).is(this) || state.getValue(ModBlocks.FRUITING)) {
            return;
        }
        if (random.nextFloat() < FRUIT_CHANCE) {
            level.setBlockAndUpdate(pos, state.setValue(ModBlocks.FRUITING, true));
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!state.getValue(ModBlocks.FRUITING)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        boolean isDryad = DataUtils.getVariables(player)
                .map(vars -> DRYAD_RACE.equals(vars.getRace()))
                .orElse(false);
        if (!isDryad) {
            player.displayClientMessage(Component.translatable("msg.creraces.cant_harvest_fruit"), true);
            return InteractionResult.PASS;
        }

        ItemStack apple = new ItemStack(ModItems.DRYAD_APPLE.get());
        ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5, apple);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);
        level.setBlockAndUpdate(pos, state.setValue(ModBlocks.FRUITING, false));
        return InteractionResult.CONSUME;
    }
}
