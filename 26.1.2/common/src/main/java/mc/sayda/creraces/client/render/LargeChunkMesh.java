package mc.sayda.creraces.client.render;

import com.google.common.collect.MapMaker;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Draws large blocks as part of the chunk mesh. Each of the eight placeholders gets its share of
 * the model through a loader-specific LargeBlockModel.
 * <p>Tint colours can only be read on the main thread, so blockChanged works them out beforehand.
 */
public final class LargeChunkMesh {
    private static final int[] NO_TINTS = new int[0];
    // Tint colours with the block they belong to. Written on the main thread, read by the chunk builder
    private static final Map<LargeBlockEntity, Tints> TINTS = new MapMaker().weakKeys().makeMap();
    private static final ThreadLocal<Cells> CELLS = ThreadLocal.withInitial(Cells::new);
    // The shading settings the chunks were built with
    private static int builtWith = -1;

    private LargeChunkMesh() {
    }

    /** One placeholder's share of the model: its quads, their corner colours and whether they are lit smoothly. */
    public record Part(List<SlotQuad> quads, boolean smooth) {
        static final Part NOTHING = new Part(List.of(), false);
    }

    private record Tints(BlockState block, int[] colours) {
    }

    /** Each loader replaces the model of these. */
    public static boolean isPlaceholder(BlockState state) {
        return state.is(ModBlocks.LARGE_BLOCK.get());
    }

    /** The share of the placeholder at {@code pos}. */
    public static Part partAt(BlockAndTintGetter view, BlockPos pos) {
        return CELLS.get().cellAt(view, LargeBuild.cornerOf(pos))[LargeBuild.partIndex(pos)];
    }

    /** Works out the tint colours at the block's virtual position. Main thread only. */
    public static void blockChanged(LargeBlockEntity large) {
        BlockState block = large.block();
        int[] colours = NO_TINTS;
        if (large.getLevel() instanceof ClientLevel level && block.getRenderShape() == RenderShape.MODEL) {
            int highest = -1;
            for (List<BakedQuad> quads : quadsOf(block, large.getBlockPos()).faces()) {
                for (BakedQuad quad : quads) {
                    highest = Math.max(highest, quad.materialInfo().tintIndex());
                }
            }
            colours = new int[highest + 1];
            BlockPos at = SlotView.virtualPos(level, SlotView.Kind.LARGE, large.getBlockPos(), 0, 0, 0);
            for (int index = 0; index <= highest; index++) {
                colours[index] = SlotQuad.tintAt(block, level, at, index);
            }
        }
        TINTS.put(large, new Tints(block, colours));
    }

    /** Rebuilds all chunks after the shading settings change, like vanilla does for smooth lighting. */
    public static void tick(Minecraft minecraft) {
        int settings = (CreRacesConfig.LARGE_FACE_SHADING.get() ? 1 : 0)
                | (CreRacesConfig.LARGE_CORNER_SHADING.get() ? 2 : 0);
        if (builtWith >= 0 && settings != builtWith && minecraft.level != null) {
            minecraft.levelRenderer.allChanged();
        }
        builtWith = settings;
    }

    /** All eight shares, by place in the cell (x + 2y + 4z). */
    private static Part[] cell(BlockAndTintGetter view, BlockPos corner) {
        Part[] parts = new Part[8];
        Arrays.fill(parts, Part.NOTHING);
        if (!(view.getBlockEntity(corner) instanceof LargeBlockEntity large)) {
            return parts;
        }
        BlockState block = large.block();
        if (block.getRenderShape() != RenderShape.MODEL) {
            return parts;
        }
        SlotShading.ModelQuads model = quadsOf(block, corner);
        // Same choice as in ModelBlockRenderer.tesselateBlock
        boolean smooth = SlotShading.cornersShaded(SlotView.Kind.LARGE) && model.ambientOcclusion()
                && view.getBlockState(corner).getLightEmission() == 0;
        int[] tints = tintsFor(large, block, model.faces());
        boolean unshaded = !SlotShading.facesShaded(SlotView.Kind.LARGE);
        boolean solid = ModelBlockRenderer.forceOpaque(Minecraft.getInstance().options.cutoutLeaves().get(), block);
        List<List<SlotQuad>> faces = new ArrayList<>(model.faces().size());
        for (List<BakedQuad> quads : model.faces()) {
            faces.add(tinted(quads, tints, unshaded, solid));
        }
        boolean[][] shown = new boolean[8][Direction.values().length];
        for (int part = 0; part < 8; part++) {
            for (Direction side : Direction.values()) {
                shown[part][side.ordinal()] = shows(view, block, corner, part, side);
            }
        }
        List<List<SlotQuad>> pieces = SlotShading.largeChunkPieces(faces, shown, smooth, model.particle(), view,
                corner);
        for (int part = 0; part < 8; part++) {
            parts[part] = new Part(pieces.get(part), smooth);
        }
        return parts;
    }

    /** Same variant vanilla would pick. */
    private static SlotShading.ModelQuads quadsOf(BlockState block, BlockPos corner) {
        return SlotShading.ModelQuads.of(Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(block),
                block.getSeed(corner));
    }

    /**
     * If a chunk is built before the colours are known, the block is drawn untinted once and the
     * chunk is built again.
     */
    private static int[] tintsFor(LargeBlockEntity large, BlockState block, List<List<BakedQuad>> faces) {
        Tints tints = TINTS.get(large);
        if (tints != null && tints.block() == block) {
            return tints.colours();
        }
        if (faces.stream().flatMap(List::stream).anyMatch(quad -> quad.materialInfo().isTinted())) {
            Minecraft.getInstance().execute(() -> {
                Level level = large.getLevel();
                if (level != null && !large.isRemoved()) {
                    blockChanged(large);
                    BlockState placeholder = large.getBlockState();
                    level.sendBlockUpdated(large.getBlockPos(), placeholder, placeholder, Block.UPDATE_CLIENTS);
                }
            });
        }
        return NO_TINTS;
    }

    /** Copies the quads with their tint. Without face shading the copies are unshaded. */
    private static List<SlotQuad> tinted(List<BakedQuad> quads, int[] tints, boolean unshaded, boolean solid) {
        List<SlotQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            int index = quad.materialInfo().tintIndex();
            int tint = index >= 0 && index < tints.length ? tints[index] : -1;
            out.add(SlotQuad.tinted(quad, tint, unshaded, solid));
        }
        return out;
    }

    /** Block.shouldRenderFace for one share of a large block. */
    private static boolean shows(BlockAndTintGetter view, BlockState block, BlockPos corner, int part,
            Direction side) {
        BlockPos beside = corner.offset(part & 1, part >> 1 & 1, part >> 2).relative(side);
        if (LargeBuild.cornerOf(beside).equals(corner)) {
            beside = beside.relative(side);
        }
        BlockState neighbour = view.getBlockState(beside);
        boolean large = neighbour.is(ModBlocks.LARGE_BLOCK.get());
        BlockState against = neighbour;
        if (large) {
            if (!(view.getBlockEntity(LargeBuild.cornerOf(beside)) instanceof LargeBlockEntity other)) {
                return true;
            }
            against = other.block();
        }
        if (block.skipRendering(against, side)) {
            return false;
        }
        VoxelShape covering = against.getFaceOcclusionShape(side.getOpposite());
        if (covering.isEmpty()) {
            return true;
        }
        VoxelShape face = large ? block.getFaceOcclusionShape(side) : shareOfFace(block, part, side);
        if (face.isEmpty()) {
            return true;
        }
        return Shapes.joinIsNotEmpty(face, covering, BooleanOp.ONLY_FIRST);
    }

    /** The part of a face on one real block, in that block's own space. */
    private static VoxelShape shareOfFace(BlockState block, int part, Direction side) {
        VoxelShape face = block.getFaceOcclusionShape(side);
        if (face.isEmpty()) {
            return face;
        }
        int axis = side.getAxis().ordinal();
        int[] offset = { part & 1, part >> 1 & 1, part >> 2 };
        VoxelShape share = Shapes.empty();
        for (AABB box : face.toAabbs()) {
            double[] min = { box.minX, box.minY, box.minZ };
            double[] max = { box.maxX, box.maxY, box.maxZ };
            boolean onIt = true;
            for (int k = 0; k < 3; k++) {
                if (k != axis) {
                    min[k] = Math.max(0.0, min[k] * 2 - offset[k]);
                    max[k] = Math.min(1.0, max[k] * 2 - offset[k]);
                    onIt &= min[k] < max[k];
                }
            }
            if (onIt) {
                share = Shapes.or(share, Shapes.box(min[0], min[1], min[2], max[0], max[1], max[2]));
            }
        }
        return share;
    }

    /**
     * Caches a large block's eight shares while a thread builds a section. Sodium reuses its
     * regions, so there each share is made on its own.
     */
    private static final class Cells {
        private WeakReference<BlockAndTintGetter> region = new WeakReference<>(null);
        private final Long2ObjectMap<Part[]> byCorner = new Long2ObjectOpenHashMap<>();

        Part[] cellAt(BlockAndTintGetter view, BlockPos corner) {
            if (!(view instanceof RenderSectionRegion)) {
                return cell(view, corner);
            }
            if (region.get() != view) {
                region = new WeakReference<>(view);
                byCorner.clear();
            }
            return byCorner.computeIfAbsent(corner.asLong(), key -> cell(view, corner));
        }
    }
}
