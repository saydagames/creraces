package mc.sayda.creraces.block.scaled;

import mc.sayda.creraces.block.LargeBlock;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.mixin.BucketItemInvoker;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.BlockProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The world is split into a fixed grid of 2×2×2 cells starting at 0, 0, 0, and every large block
 * fills one. All eight blocks are placeholders, the lowest corner has the block entity (see
 * LargeBlockEntity).
 */
public final class LargeBuild {
    private static final int SIDE = SlotView.Kind.LARGE.blocksPerSide;
    // Nesting depth of the survival checks on this thread
    private static final ThreadLocal<int[]> SURVIVAL_CHECKS = ThreadLocal.withInitial(() -> new int[1]);

    private LargeBuild() {
    }

    /** The lowest corner of the cell. */
    public static BlockPos cornerOf(BlockPos pos) {
        return new BlockPos(Math.floorDiv(pos.getX(), SIDE) * SIDE, Math.floorDiv(pos.getY(), SIDE) * SIDE,
                Math.floorDiv(pos.getZ(), SIDE) * SIDE);
    }

    public static boolean isCorner(BlockPos pos) {
        return cornerOf(pos).equals(pos);
    }

    /** 0 at the corner, 7 at the far end. */
    public static int partIndex(BlockPos pos) {
        return Math.floorMod(pos.getX(), SIDE) + SIDE * (Math.floorMod(pos.getY(), SIDE)
                + SIDE * Math.floorMod(pos.getZ(), SIDE));
    }

    /** The cell's eight blocks, starting with the corner. */
    public static List<BlockPos> parts(BlockPos corner) {
        List<BlockPos> parts = new ArrayList<>(SIDE * SIDE * SIDE);
        for (int z = 0; z < SIDE; z++) {
            for (int y = 0; y < SIDE; y++) {
                for (int x = 0; x < SIDE; x++) {
                    parts.add(corner.offset(x, y, z));
                }
            }
        }
        return parts;
    }

    /** Whether the cell is empty or its large block can be replaced (see LargeBlock.givesWay). */
    public static boolean fits(Level level, BlockPos corner) {
        if (givingWay(level, corner) != null) {
            return true;
        }
        for (BlockPos part : parts(corner)) {
            BlockState real = level.getBlockState(part);
            if (level.isOutsideBuildHeight(part) || !level.getWorldBorder().isWithinBounds(part)
                    || !(real.isAir() || real.canBeReplaced())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Puts the placeholders in an empty cell, or returns the large block to replace. Null if it
     * doesn't fit. Left empty, it removes itself next tick.
     */
    @Nullable
    public static LargeBlockEntity makeHolder(Level level, BlockPos corner) {
        LargeBlockEntity givingWay = givingWay(level, corner);
        if (givingWay != null) {
            return givingWay;
        }
        if (!fits(level, corner)) {
            return null;
        }
        BlockState placeholder = ModBlocks.LARGE_BLOCK.get().defaultBlockState();
        for (BlockPos part : parts(corner)) {
            level.setBlock(part, placeholder, Block.UPDATE_ALL);
        }
        return level.getBlockEntity(corner) instanceof LargeBlockEntity large ? large : null;
    }

    /** The cell's large block, if it can be replaced. */
    @Nullable
    private static LargeBlockEntity givingWay(Level level, BlockPos corner) {
        return level.getBlockEntity(corner) instanceof LargeBlockEntity large && LargeBlock.givesWay(large.block())
                ? large : null;
    }

    /** Whether this placement becomes a large block, by the player's build mode, permission and the config. */
    public static boolean placesLarge(BlockPlaceContext context) {
        Player player = context.getPlayer();
        return player != null && CreRacesConfig.LARGE_BUILD_ENABLED.get()
                && !SlotView.isVirtual(context.getClickedPos())
                && DataUtils.getVariables(player).map(IPlayerVariables::isLargeBuild).orElse(false)
                && DataUtils.canInteractWithLargeBuild(player);
    }

    private static boolean allowed(Level level, BlockItem item) {
        String block = BuiltInRegistries.BLOCK.getKey(item.getBlock()).toString();
        String dimension = level.dimension().location().toString();
        return !CreRacesConfig.LARGE_PLACE_BLACKLIST.get().contains(block)
                && !CreRacesConfig.LARGE_BUILD_DIMENSION_BLACKLIST.get().contains(dimension);
    }

    /** The large block's own block, for sounds. Other blocks are returned as they are. */
    public static BlockState standIn(Level level, BlockPos pos, BlockState state) {
        if (state.is(ModBlocks.LARGE_BLOCK.get())
                && level.getBlockEntity(cornerOf(pos)) instanceof LargeBlockEntity large && !large.block().isAir()) {
            return large.block();
        }
        return state;
    }

    /** The higher of the block's and the placeholder's own resistance, with LARGE_RESPECT_HARDNESS on. */
    public static float blastResistance(BlockGetter getter, BlockPos pos, BlockState state, float own) {
        if (!state.is(ModBlocks.LARGE_BLOCK.get()) || !CreRacesConfig.LARGE_RESPECT_HARDNESS.get()
                || !(getter.getBlockEntity(cornerOf(pos)) instanceof LargeBlockEntity large)) {
            return own;
        }
        return Math.max(own, large.block().getBlock().getExplosionResistance());
    }

    /**
     * The large block's fluid. Called while the chunk builds (LargeFluidChunkMixin), so it must not
     * create block entities.
     */
    public static FluidState fluidIn(LevelChunk chunk, BlockPos pos) {
        return chunk.getBlockEntities().get(cornerOf(pos)) instanceof LargeBlockEntity large
                ? large.block().getFluidState() : Fluids.EMPTY.defaultFluidState();
    }

    /**
     * Empties a bucket at large size, into the clicked cell or the one next to it. Null leaves it
     * to vanilla, for example when a real slab takes the water. The client only predicts it.
     */
    @Nullable
    public static Boolean pour(BucketItem bucket, @Nullable Player player, Level level, BlockPos pos,
            @Nullable BlockHitResult hit) {
        String dimension = level.dimension().location().toString();
        if (player == null || SlotView.isVirtual(pos) || !CreRacesConfig.LARGE_BUILD_ENABLED.get()
                || !DataUtils.getVariables(player).map(IPlayerVariables::isLargeBuild).orElse(false)
                || !DataUtils.canInteractWithLargeBuild(player)
                || CreRacesConfig.LARGE_BUILD_DIMENSION_BLACKLIST.get().contains(dimension)) {
            return null;
        }
        BlockPos corner = cornerOf(pos);
        LargeBlockEntity holder = level.getBlockEntity(corner) instanceof LargeBlockEntity large ? large : null;
        if (holder == null && level.getBlockState(pos).getBlock() instanceof LiquidBlockContainer) {
            return null;
        }
        if (holder == null && !fits(level, corner)) {
            return false;
        }
        if (level.isClientSide()) {
            // The server doesn't send the sound to the player who caused it
            ((BucketItemInvoker) bucket).creraces$playEmptySound(player, level, pos);
            return true;
        }
        if (!mayChange(player, corner)) {
            // The client has already swapped in the empty bucket
            player.containerMenu.sendAllDataToRemote();
            return false;
        }
        if (holder == null) {
            holder = makeHolder(level, corner);
            if (holder == null) {
                return false;
            }
        }
        boolean poured = SlotView.run(level, SlotView.Kind.LARGE, corner, 0, 0, 0, at -> bucket.emptyContents(player,
                level, at, hit == null ? null : new BlockHitResult(SlotView.toVirtual(level, corner,
                        hit.getLocation()), hit.getDirection(), at, hit.isInside())));
        if (holder.isEmpty()) {
            holder.removeWhole();
        }
        return poured;
    }

    /**
     * Places a block in the cell of the spot vanilla picked, or the next cell if the clicked block
     * is in the way. The block's own placement code runs in virtual space. The client only checks
     * that the cell is free.
     */
    public static InteractionResult place(BlockItem item, BlockPlaceContext real) {
        Level level = real.getLevel();
        BlockPos corner = cellFor(real);
        if (!allowed(level, item) || !fits(level, corner)) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!mayChange(real.getPlayer(), corner)) {
            return InteractionResult.FAIL;
        }
        LargeBlockEntity holder = makeHolder(level, corner);
        if (holder == null) {
            return InteractionResult.FAIL;
        }
        InteractionResult result = SlotView.run(level, SlotView.Kind.LARGE, corner, 0, 0, 0,
                pos -> item.place(SlotView.placementContext(real.getPlayer(), real.getHand(), real.getItemInHand(),
                        corner, real.getClickLocation(), real.getClickedFace(), pos)));
        if (holder.isEmpty()) {
            holder.removeWhole();
        }
        return result;
    }

    /**
     * Spawn protection and FTB Chunks claims on the cell. Claims go by where a block is placed, and
     * its own code runs in virtual space, so they'd never see it. A cell never crosses a chunk
     * border, so its corner stands for all of it.
     */
    private static boolean mayChange(Player player, BlockPos corner) {
        BlockProtection protection = new BlockProtection(player);
        boolean allowed = protection.allows(corner);
        protection.tellIfRefused();
        return allowed;
    }

    /** See place. */
    private static BlockPos cellFor(BlockPlaceContext real) {
        BlockPos spot = real.getClickedPos();
        BlockPos corner = cornerOf(spot);
        Direction face = real.getClickedFace();
        BlockPos clicked = real.replacingClickedOnBlock() ? spot : spot.relative(face.getOpposite());
        if (!fits(real.getLevel(), corner) && cornerOf(clicked).equals(corner)) {
            return corner.relative(face, SIDE);
        }
        return corner;
    }

    // ---- Real blocks around ----

    /** See seenFromReal. */
    public static void startSurvivalCheck() {
        SURVIVAL_CHECKS.get()[0]++;
    }

    public static void endSurvivalCheck() {
        SURVIVAL_CHECKS.get()[0]--;
    }

    /**
     * What a real block sees while it checks if it can stay, so a sapling survives on large dirt.
     * Outside of such checks this is the placeholder.
     */
    public static BlockState seenFromReal(Level level, BlockPos pos, BlockState placeholder) {
        int[] checks = SURVIVAL_CHECKS.get();
        if (checks[0] == 0) {
            return placeholder;
        }
        // This reads blocks too and must see the placeholders
        int depth = checks[0];
        checks[0] = 0;
        try {
            return level.getBlockEntity(cornerOf(pos)) instanceof LargeBlockEntity large
                    && large.looksLikeItsBlock(pos) ? large.block() : placeholder;
        } finally {
            checks[0] = depth;
        }
    }

    /** Turns the large block under a tree into dirt, as vanilla does with grass. False if there is no large block. */
    public static boolean growTreeOn(Level level, BlockPos pos, TreeConfiguration tree, RandomSource random) {
        if (!level.getBlockState(pos).is(ModBlocks.LARGE_BLOCK.get())
                || !(level.getBlockEntity(cornerOf(pos)) instanceof LargeBlockEntity large)) {
            return false;
        }
        BlockState ground = large.block();
        boolean dirt = Feature.isDirt(ground) && !ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.MYCELIUM);
        if (tree.forceDirt || !dirt) {
            BlockState soil = tree.dirtProvider.getState(random, pos);
            SlotView.run(level, SlotView.Kind.LARGE, large.getBlockPos(), 0, 0, 0,
                    at -> level.setBlock(at, soil, Block.UPDATE_ALL));
        }
        return true;
    }
}
