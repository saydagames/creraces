package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.block.entity.RunicEnhancerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * One of the eight stones around a Runic Stepping Stone. Needs a fuelled Runic Pillar on top and
 * holds one item of the ritual's recipe.
 */
@SuppressWarnings("null")
public class RunicEnhancerBlock extends BaseEntityBlock {
    public static final MapCodec<RunicEnhancerBlock> CODEC = simpleCodec(RunicEnhancerBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public RunicEnhancerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends RunicEnhancerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        return defaultBlockState().setValue(ACTIVE, RunicStructures.isFuelledPillar(context.getLevel(), pos.above()));
    }

    /** Updates ACTIVE of the enhancer at {@code pos}, if there is one. */
    public static void refresh(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof RunicEnhancerBlock) {
            boolean awake = RunicStructures.isFuelledPillar(level, pos.above());
            if (state.getValue(ACTIVE) != awake) {
                level.setBlock(pos, state.setValue(ACTIVE, awake), Block.UPDATE_ALL);
                if (awake) {
                    level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack inHand, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (inHand.isEmpty() || !(level.getBlockEntity(pos) instanceof RunicEnhancerBlockEntity enhancer)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (ItemStack.isSameItemSameComponents(inHand, enhancer.held())) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            // Creative players keep the item, as with item frames
            handBack(player, enhancer.swap(player.getAbilities().instabuild ? inHand.copy() : inHand), level, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RunicEnhancerBlockEntity enhancer) || enhancer.held().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            handBack(player, enhancer.takeHeld(), level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Gives the player what was in the enhancer. */
    private static void handBack(Player player, ItemStack stack, Level level, BlockPos pos) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RunicEnhancerBlockEntity enhancer) {
            Containers.dropContents(level, pos, enhancer);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RunicEnhancerBlockEntity(pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + random.nextDouble(), pos.getY() + 1.05,
                    pos.getZ() + random.nextDouble(), 0, 0.3, 0);
        }
    }
}
