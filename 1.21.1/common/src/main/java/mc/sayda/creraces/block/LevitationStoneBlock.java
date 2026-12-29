package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.block.entity.LevitationStoneBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * An elevator. Jumping moves players in the shaft up and sneaking moves them down. Runs on Arcane
 * and Air Essence Bottles, and a redstone signal turns it off.
 */
@SuppressWarnings("null")
public class LevitationStoneBlock extends BaseEntityBlock {
    public static final MapCodec<LevitationStoneBlock> CODEC = simpleCodec(LevitationStoneBlock::new);
    /** The height setting, in steps of LevitationShaft.HEIGHT_STEP blocks. */
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 1,
            LevitationShaft.MAX_HEIGHT / LevitationShaft.HEIGHT_STEP);
    /** Whether both bottles have a use left. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final int DEFAULT_HEIGHT = 48;
    /** How close a player must be to see the sparks. */
    private static final double SPARK_VIEW_RANGE = 32;
    /** One spark per this many blocks each tick. */
    private static final int BLOCKS_PER_SPARK = 16;
    private static final double SPARK_RISE = 0.15;

    public LevitationStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(HEIGHT, DEFAULT_HEIGHT / LevitationShaft.HEIGHT_STEP)
                .setValue(ACTIVE, false)
                .setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends LevitationStoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEIGHT, ACTIVE, POWERED);
    }

    public static boolean lifts(BlockState state) {
        return state.getValue(ACTIVE) && !state.getValue(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
            boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof LevitationStoneBlockEntity stone) {
            MenuRegistry.openExtendedMenu(serverPlayer, stone);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Only ticks on the client, for the sparks. */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlocks.LEVITATION_STONE_ENTITY.get(),
                (tickLevel, pos, tickState, stone) -> sparksUp(tickLevel, pos, tickState)) : null;
    }

    /** Sparks rise through a working shaft, like bubbles in a bubble column. */
    private static void sparksUp(Level level, BlockPos pos, BlockState state) {
        if (!lifts(state)) {
            return;
        }
        int reach = LevitationShaft.reach(level, pos, state);
        if (reach <= 0 || !playerNear(level, pos, reach)) {
            return;
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i <= reach / BLOCKS_PER_SPARK; i++) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.2 + random.nextDouble() * 0.6,
                    pos.getY() + 1 + random.nextDouble() * reach, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                    0, SPARK_RISE, 0);
        }
    }

    private static boolean playerNear(Level level, BlockPos pos, int reach) {
        for (Player player : level.players()) {
            double dx = player.getX() - (pos.getX() + 0.5);
            double dz = player.getZ() - (pos.getZ() + 0.5);
            double dy = Math.max(0, Math.max(pos.getY() - player.getY(), player.getY() - (pos.getY() + 1 + reach)));
            if (dx * dx + dy * dy + dz * dz <= SPARK_VIEW_RANGE * SPARK_VIEW_RANGE) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LevitationStoneBlockEntity stone) {
            Containers.dropContents(level, pos, stone);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LevitationStoneBlockEntity(pos, state);
    }
}
