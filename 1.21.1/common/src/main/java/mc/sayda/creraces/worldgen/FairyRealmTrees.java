package mc.sayda.creraces.worldgen;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.SafeSpot;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.Scheduler;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockStateMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Places the fairy realm's five trees when a player first goes there. Chunks are generated in the
 * background, and players have to wait for the tree, or they would fall and get stuck in it.
 */
public final class FairyRealmTrees {
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("creraces_fairy_tree", Comparator.comparingLong(ChunkPos::toLong));
    /** How long the chunks stay loaded afterwards, to update the light. */
    private static final int LIGHT_TICKS = 600;

    /** Only the first one is being worked on. */
    private static final Deque<Growth> GROWING = new ArrayDeque<>();
    private static final Set<Tree> STANDING = EnumSet.noneOf(Tree.class);
    private static final List<Arrival> ARRIVALS = new ArrayList<>();

    private FairyRealmTrees() {
    }

    /** The giant tree on the island, and one in each season. */
    private enum Tree {
        // Its roots are inside the island
        GIANT("giant_tree_paulzero", new BlockPos(-66, 56, -57), new Vec3i(132, 154, 114)),
        SPRING("fairy_tree_cherry", 215, -282),
        SUMMER("fairy_tree_oak", 215, 218),
        WINTER("fairy_tree_spruce", -285, -282),
        AUTUMN("fairy_tree_oak", -285, 218);

        private final ResourceLocation template;
        private final BlockPos origin;
        private final BoundingBox box;
        /** Inside the trunk, to check if the tree is there. */
        private final BlockPos trunk;

        /** All season trees have the same size and height. */
        Tree(String template, int x, int z) {
            this(template, new BlockPos(x, 72, z), new Vec3i(71, 51, 65));
        }

        Tree(String template, BlockPos origin, Vec3i size) {
            this.template = CreRaces.id(template);
            this.origin = origin;
            this.box = BoundingBox.fromCorners(origin, origin.offset(size).offset(-1, -1, -1));
            this.trunk = box.getCenter().atY(90);
        }

        /** Also true above and below the tree. */
        private boolean covers(Vec3 spot) {
            return box.isInside(BlockPos.containing(spot).atY(origin.getY()));
        }

        @Nullable
        private static Tree at(Vec3 spot) {
            for (Tree tree : values()) {
                if (tree.covers(spot)) {
                    return tree;
                }
            }
            return null;
        }
    }

    /** A player waiting for a tree. */
    private record Arrival(ServerPlayer player, Tree tree, Runnable arrive) {
    }

    /** Whether there should be a tree here that isn't placed yet, as far as we know. */
    public static boolean isGrowing(ServerLevel level, Vec3 spot) {
        Tree tree = level.dimension().equals(ModWorldgen.FAIRY_REALM) ? Tree.at(spot) : null;
        return tree != null && !STANDING.contains(tree);
    }

    /** Places this tree next and runs {@code arrive} afterwards. Replaces what the player was waiting for before. */
    public static void whenGrown(ServerPlayer player, ServerLevel level, Vec3 spot, Runnable arrive) {
        cancelArrival(player);
        Tree tree = Tree.at(spot);
        if (tree == null || STANDING.contains(tree)) {
            arrive.run();
            return;
        }
        Growth growth = GROWING.stream().filter(queued -> queued.tree == tree).findFirst()
                .orElseGet(() -> new Growth(level, tree));
        GROWING.remove(growth);
        GROWING.addFirst(growth);
        ARRIVALS.add(new Arrival(player, tree, arrive));
    }

    public static boolean isWaiting(ServerPlayer player) {
        return ARRIVALS.stream().anyMatch(arrival -> arrival.player == player);
    }

    public static void cancelArrival(ServerPlayer player) {
        ARRIVALS.removeIf(arrival -> arrival.player == player);
    }

    /** Places all missing trees. */
    public static void growAll(ServerLevel level) {
        for (Tree tree : Tree.values()) {
            if (!STANDING.contains(tree) && GROWING.stream().noneMatch(queued -> queued.tree == tree)) {
                GROWING.add(new Growth(level, tree));
            }
        }
    }

    public static void tick() {
        Growth growth = GROWING.peek();
        if (growth == null) {
            return;
        }
        List<Arrival> arrivals = ARRIVALS.stream().filter(arrival -> arrival.tree == growth.tree).toList();
        if (!growth.advance()) {
            for (Arrival arrival : arrivals) {
                // Action bar messages fade after three seconds
                if (growth.template != null && arrival.player.tickCount % 20 == 0) {
                    arrival.player.displayClientMessage(Component.translatable("msg.creraces.fairy_realm.growing"),
                            true);
                }
            }
            return;
        }
        GROWING.remove(growth);
        STANDING.add(growth.tree);
        Scheduler.delay(LIGHT_TICKS, growth::releaseLand);

        ARRIVALS.removeAll(arrivals);
        for (Arrival arrival : arrivals) {
            // Dead players come back here when they respawn
            if (arrival.player.isAlive()) {
                arrival.arrive.run();
            }
        }
    }

    /** Called when the server stops, to check again in the next world. */
    public static void onServerStop() {
        GROWING.forEach(Growth::finishLand);
        GROWING.clear();
        STANDING.clear();
        ARRIVALS.clear();
    }

    /** A tree being placed. */
    private static final class Growth {
        private final ServerLevel level;
        private final Tree tree;
        private List<ChunkPos> land = List.of();
        /** Loaded in the background if there is no trunk. */
        @Nullable
        private CompletableFuture<Optional<StructureTemplate>> template;

        private Growth(ServerLevel level, Tree tree) {
            this.level = level;
            this.tree = tree;
        }

        /** Checks for the trunk, loads the chunks, then places the tree. Returns true when it's done. */
        private boolean advance() {
            if (land.isEmpty()) {
                loadLand(tree.trunk, tree.trunk);
            }
            if (!isLandLoaded()) {
                return false;
            }
            if (template == null) {
                if (!level.getBlockState(tree.trunk).isAir()) {
                    return true;
                }
                // Including neighbour updates
                BoundingBox reach = tree.box.inflatedBy(1);
                loadLand(new BlockPos(reach.minX(), 0, reach.minZ()), new BlockPos(reach.maxX(), 0, reach.maxZ()));
                template = CompletableFuture.supplyAsync(() -> level.getStructureManager().get(tree.template),
                        Util.backgroundExecutor());
                return false;
            }
            if (!template.isDone()) {
                return false;
            }
            template.join().ifPresentOrElse(this::place, () -> CreRaces.LOGGER.error(
                    "CreRaces: structure template {} not found; the fairy realm goes without it.", tree.template));
            return true;
        }

        private void loadLand(BlockPos from, BlockPos to) {
            releaseLand();
            land = ChunkPos.rangeClosed(new ChunkPos(from), new ChunkPos(to)).toList();
            for (ChunkPos chunk : land) {
                level.getChunkSource().addRegionTicket(TICKET, chunk, 0, chunk);
            }
        }

        private boolean isLandLoaded() {
            return land.stream().allMatch(chunk -> level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null);
        }

        /** Waits for the chunks, since stopping the server while they generate can hang. */
        private void finishLand() {
            for (ChunkPos chunk : land) {
                level.getChunk(chunk.x, chunk.z);
            }
        }

        private void releaseLand() {
            for (ChunkPos chunk : land) {
                level.getChunkSource().removeRegionTicket(TICKET, chunk, 0, chunk);
            }
            land = List.of();
        }

        private void place(StructureTemplate blocks) {
            StructurePlaceSettings settings = new StructurePlaceSettings()
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
            if (tree == Tree.AUTUMN) {
                // Same tree as in summer, with autumn leaves
                settings.addProcessor(replacing(Blocks.OAK_LEAVES, ModBlocks.AUTUMN_LEAVES_ORANGE.get()));
            }
            blocks.placeInWorld(level, tree.origin, tree.origin, settings, level.random, Block.UPDATE_ALL);
            // It has over two million blocks, so don't keep it in memory
            level.getStructureManager().remove(tree.template);
            if (tree == Tree.WINTER) {
                coverInSnow();
            }
            CreRaces.LOGGER.info("CreRaces: Placed {} at {}.", tree.template, tree.origin);
            freeTrappedPlayers();
        }

        private void coverInSnow() {
            for (BlockPos column : BlockPos.betweenClosed(tree.box.minX(), 0, tree.box.minZ(),
                    tree.box.maxX(), 0, tree.box.maxZ())) {
                BlockPos.MutableBlockPos top = column.mutable().setY(tree.box.maxY() + 1);
                while (top.getY() > tree.box.minY() && level.getBlockState(top).isAir()) {
                    top.move(0, -1, 0);
                }
                BlockPos above = top.above();
                if (level.getBlockState(above).isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, above)) {
                    level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
                }
            }
        }

        /** Moves players who got here before the tree out of it. */
        private void freeTrappedPlayers() {
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || !tree.covers(player.position())) {
                    continue;
                }
                Vec3 free = SafeSpot.find(player, level, player.position(), SafeSpot.Search.UP, 0);
                if (free != null && !free.equals(player.position())) {
                    player.teleportTo(free.x, free.y, free.z);
                }
            }
        }
    }

    /** Replaces a block but keeps its properties, like the distance of leaves. */
    private static RuleProcessor replacing(Block from, Block to) {
        List<ProcessorRule> rules = from.getStateDefinition().getPossibleStates().stream()
                .map(state -> new ProcessorRule(
                        new BlockStateMatchTest(state), AlwaysTrueTest.INSTANCE, to.withPropertiesOf(state)))
                .toList();
        return new RuleProcessor(rules);
    }
}
