package mc.sayda.creraces.client.render;

import com.google.common.collect.MapMaker;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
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
    // Ints per vertex: position (3), colour, u, v, light, normal
    private static final int STRIDE = 8;
    private static final int COLOUR = 3;
    // The order vanilla asks a model for its quads
    private static final Direction[] SIDES_THEN_NONE = { Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST, null };
    private static final int[] NO_TINTS = new int[0];
    // Tint colours with the block they belong to. Written on the main thread, read by the chunk builder
    private static final Map<LargeBlockEntity, Tints> TINTS = new MapMaker().weakKeys().makeMap();
    private static final ThreadLocal<Cells> CELLS = ThreadLocal.withInitial(Cells::new);
    // The shading settings the chunks were built with
    private static int builtWith = -1;

    private LargeChunkMesh() {
    }

    /** One placeholder's share of the model. */
    public record Part(List<BakedQuad> quads, @Nullable RenderType layer, boolean smooth) {
        static final Part NOTHING = new Part(List.of(), null, false);
    }

    private record Tints(BlockState block, int[] colours) {
    }

    /** Each loader replaces this model. */
    public static boolean isPlaceholderModel(ResourceLocation model) {
        return model instanceof ModelResourceLocation stateModel && stateModel.getNamespace().equals(CreRaces.MODID)
                && stateModel.getPath().equals("large_block");
    }

    /** The share of the placeholder at {@code pos}. */
    public static Part partAt(BlockAndTintGetter view, BlockPos pos) {
        return CELLS.get().cellAt(view, LargeBuild.cornerOf(pos))[LargeBuild.partIndex(pos)];
    }

    /** Works out the tint colours at the block's virtual position. Main thread only. */
    public static void blockChanged(LargeBlockEntity large) {
        BlockState block = large.block();
        Level level = large.getLevel();
        int[] colours = NO_TINTS;
        if (level != null && block.getRenderShape() == RenderShape.MODEL) {
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(block);
            int highest = -1;
            for (List<BakedQuad> quads : quadsOf(model, block, large.getBlockPos())) {
                for (BakedQuad quad : quads) {
                    highest = Math.max(highest, quad.getTintIndex());
                }
            }
            colours = new int[highest + 1];
            BlockColors blockColors = Minecraft.getInstance().getBlockColors();
            BlockPos at = SlotView.virtualPos(level, SlotView.Kind.LARGE, large.getBlockPos(), 0, 0, 0);
            for (int index = 0; index <= highest; index++) {
                colours[index] = blockColors.getColor(block, level, at, index);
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
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(block);
        // Same choice as in ModelBlockRenderer.tesselateBlock
        boolean smooth = SlotShading.cornersShaded(SlotView.Kind.LARGE) && model.useAmbientOcclusion()
                && view.getBlockState(corner).getLightEmission() == 0;
        List<List<BakedQuad>> faces = quadsOf(model, block, corner);
        int[] tints = tintsFor(large, block, faces);
        boolean unshaded = !SlotShading.facesShaded(SlotView.Kind.LARGE);
        faces.replaceAll(quads -> tinted(quads, tints, unshaded));
        boolean[][] shown = new boolean[8][Direction.values().length];
        for (int part = 0; part < 8; part++) {
            for (Direction side : Direction.values()) {
                shown[part][side.ordinal()] = shows(view, block, corner, part, side);
            }
        }
        List<List<BakedQuad>> pieces = SlotShading.largeChunkPieces(faces, shown, smooth, model, view, corner);
        RenderType layer = ItemBlockRenderTypes.getChunkRenderType(block);
        for (int part = 0; part < 8; part++) {
            parts[part] = new Part(pieces.get(part), layer, smooth);
        }
        return parts;
    }

    /** By side, then the ones that are never culled. */
    private static List<List<BakedQuad>> quadsOf(BakedModel model, BlockState block, BlockPos corner) {
        List<List<BakedQuad>> faces = new ArrayList<>(SIDES_THEN_NONE.length);
        RandomSource random = RandomSource.create();
        for (Direction side : SIDES_THEN_NONE) {
            // Same seed for each side, or weighted models would mix variants
            random.setSeed(block.getSeed(corner));
            faces.add(model.getQuads(block, side, random));
        }
        return faces;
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
        if (faces.stream().flatMap(List::stream).anyMatch(BakedQuad::isTinted)) {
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

    /** Copies the quads with the tint in their vertex colours. Without face shading the copies are unshaded. */
    private static List<BakedQuad> tinted(List<BakedQuad> quads, int[] tints, boolean unshaded) {
        List<BakedQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            if (quad.isTinted()) {
                vertices = vertices.clone();
                int tint = quad.getTintIndex() < tints.length ? tints[quad.getTintIndex()] : -1;
                for (int i = 0; i < 4; i++) {
                    vertices[i * STRIDE + COLOUR] = multiplied(vertices[i * STRIDE + COLOUR], tint);
                }
            }
            out.add(new BakedQuad(vertices, -1, quad.getDirection(), quad.getSprite(), quad.isShade() && !unshaded));
        }
        return out;
    }

    /** {@code colour} is in R, G, B, A byte order, {@code tint} is 0xRRGGBB. */
    private static int multiplied(int colour, int tint) {
        int red = (colour & 0xFF) * (tint >> 16 & 0xFF) / 255;
        int green = (colour >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255;
        int blue = (colour >> 16 & 0xFF) * (tint & 0xFF) / 255;
        return colour & 0xFF000000 | blue << 16 | green << 8 | red;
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
        if (!against.canOcclude()) {
            return true;
        }
        VoxelShape face = large ? faceOf(block, side) : shareOfFace(block, part, side);
        if (face.isEmpty()) {
            return true;
        }
        VoxelShape covering = large ? faceOf(against, side.getOpposite())
                : neighbour.getFaceOcclusionShape(view, beside, side.getOpposite());
        return Shapes.joinIsNotEmpty(face, covering, BooleanOp.ONLY_FIRST);
    }

    /** Vanilla's face shape for culling. */
    private static VoxelShape faceOf(BlockState block, Direction side) {
        return block.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side);
    }

    /** The part of a face on one real block, in that block's own space. */
    private static VoxelShape shareOfFace(BlockState block, int part, Direction side) {
        VoxelShape face = faceOf(block, side);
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
            if (!(view instanceof RenderChunkRegion)) {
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
