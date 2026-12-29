package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.block.entity.RunicAltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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

/** Crafts runes and other Runic Altar recipes. Needs a fuelled Runic Pillar on each of its four diagonals. */
@SuppressWarnings("null")
public class RunicAltarBlock extends BaseEntityBlock {
    public static final MapCodec<RunicAltarBlock> CODEC = simpleCodec(RunicAltarBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public RunicAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends RunicAltarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(ACTIVE, RunicStructures.altarReady(context.getLevel(), context.getClickedPos()));
    }

    /** Updates ACTIVE of the altar at {@code pos}, if there is one. */
    public static void refresh(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof RunicAltarBlock) {
            boolean ready = RunicStructures.altarReady(level, pos);
            if (state.getValue(ACTIVE) != ready) {
                level.setBlock(pos, state.setValue(ACTIVE, ready), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof RunicAltarBlockEntity altar) {
            MenuRegistry.openExtendedMenu(serverPlayer, altar);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RunicAltarBlockEntity altar) {
            Containers.dropContents(level, pos, altar);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /**
     * Enchanting runes drift from the pillars to the altar. These particles fly from position +
     * speed back to position.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        for (BlockPos offset : RunicStructures.ALTAR_PILLARS) {
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                        offset.getX() + random.nextFloat() * 0.4 - 0.2, 1.0 + random.nextFloat() * 0.5,
                        offset.getZ() + random.nextFloat() * 0.4 - 0.2);
            }
        }
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RunicAltarBlockEntity(pos, state);
    }
}
