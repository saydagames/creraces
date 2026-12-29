package mc.sayda.creraces.client.render;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import mc.sayda.creraces.block.MiniBlock;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lights the meshes of mini and large blocks with vanilla's own block lighting. Mini blocks are lit
 * per slot in virtual space, large blocks per real block they cover.
 * <p>Block entities use entity lighting, which would darken every side a second time. With face
 * shading on, these meshes are drawn as if facing up, where entity lighting is at full brightness,
 * and have their shade in the vertex colours.
 */
public final class SlotShading {
    // Ints per vertex: position (3), colour, u, v, light, normal
    private static final int STRIDE = 8;
    private static final int COLOUR = 3;
    private static final int U = 4;
    private static final int LIGHT = 6;
    private static final int NORMAL = 7;
    private static final float EPSILON = 1.0E-4F;
    // For points that were cut and moved back, which adds rounding errors
    private static final float CORNER_EPSILON = 1.0E-3F;
    // (0, 127, 0) as signed bytes
    private static final int UP_NORMAL = 127 << 8;
    // Counts light changes per chunk section, so a mesh knows when to be lit again. Render thread only
    private static final Map<Level, Long2IntMap> LIGHT_CHANGES = new MapMaker().weakKeys().makeMap();

    /**
     * Runs vanilla's block lighting on a model. Replaced on Forge, which has its own lighting
     * methods (see CreRacesForgeClient).
     */
    public static Tesselator tesselator = (renderer, smooth, level, model, state, pos, pose, out, random) -> {
        if (smooth) {
            renderer.tesselateWithAO(level, model, state, pos, pose, out, false, random, 0L, OverlayTexture.NO_OVERLAY);
        } else {
            renderer.tesselateWithoutAO(level, model, state, pos, pose, out, false, random, 0L,
                    OverlayTexture.NO_OVERLAY);
        }
    };

    private SlotShading() {
    }

    @FunctionalInterface
    public interface Tesselator {
        void tesselate(ModelBlockRenderer renderer, boolean smooth, BlockAndTintGetter level, BakedModel model,
                BlockState state, BlockPos pos, PoseStack pose, VertexConsumer out, RandomSource random);
    }

    public static boolean facesShaded(SlotView.Kind kind) {
        return kind == SlotView.Kind.LARGE ? CreRacesConfig.LARGE_FACE_SHADING.get()
                : CreRacesConfig.MINI_FACE_SHADING.get();
    }

    /** Also needs smooth lighting to be on. */
    public static boolean cornersShaded(SlotView.Kind kind) {
        boolean shaded = kind == SlotView.Kind.LARGE ? CreRacesConfig.LARGE_CORNER_SHADING.get()
                : CreRacesConfig.MINI_CORNER_SHADING.get();
        return shaded && Minecraft.useAmbientOcclusion();
    }

    /** The settings a mesh was shaded with, to notice changes. */
    public static int settings(SlotView.Kind kind) {
        return (facesShaded(kind) ? 1 : 0) | (cornersShaded(kind) ? 2 : 0);
    }

    /** Lights a mini slot's quads at its virtual position and returns copies. The quads are in block space (0 to 1). */
    public static List<BakedQuad> lit(List<BakedQuad> quads, BlockState state, BakedModel model, Level level,
            BlockPos pos) {
        if (quads.isEmpty()) {
            return quads;
        }
        // Same choice as in ModelBlockRenderer.tesselateBlock
        boolean smooth = cornersShaded(SlotView.Kind.MINI) && state.getLightEmission() == 0
                && model.useAmbientOcclusion();
        Capture capture = lightAsVanilla(quads, smooth, state, model, level, pos);
        List<BakedQuad> lit = new ArrayList<>(quads.size());
        for (int q = 0; q < quads.size(); q++) {
            BakedQuad quad = quads.get(q);
            int[] vertices = quad.getVertices().clone();
            float shade = level.getShade(quad.getDirection(), quad.isShade());
            for (int i = 0; i < 4; i++) {
                int at = i * STRIDE;
                int drawn = capture.colours.getInt(q * 4 + i);
                if (facesShaded(SlotView.Kind.MINI)) {
                    vertices[at + COLOUR] = withRgbOf(vertices[at + COLOUR], drawn, 1.0F);
                } else if (smooth) {
                    // Divide by the face shade to keep only the corners'
                    vertices[at + COLOUR] = withRgbOf(vertices[at + COLOUR], drawn, 1.0F / shade);
                }
                vertices[at + LIGHT] = capture.lights.getInt(q * 4 + i);
            }
            lit.add(new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(),
                    quad.isShade()));
        }
        return lit;
    }

    /** Records the colours and light vanilla would draw these quads with. */
    private static Capture lightAsVanilla(List<BakedQuad> quads, boolean smooth, BlockState state, BakedModel model,
            BlockAndTintGetter level, BlockPos pos) {
        Capture capture = new Capture();
        ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        tesselator.tesselate(renderer, smooth, level, new QuadsOf(quads, model), state, pos, new PoseStack(), capture,
                RandomSource.create());
        return capture;
    }

    /**
     * Splits a large block's quads into pieces for the real blocks they cover (see LargeChunkMesh).
     * The quads are in the large block's space (0 to 1), listed by the side they cull against, with
     * the unculled ones last. {@code shown} says which sides each real block (x + 2y + 4z) shows.
     * The pieces are returned in their real block's space.
     * <p>Vanilla lights each piece on its own, which would leave visible edges between them. To
     * hide these, each piece is darkened towards the shade the whole face would have (see
     * shadeAcross).
     */
    public static List<List<BakedQuad>> largeChunkPieces(List<List<BakedQuad>> faces, boolean[][] shown,
            boolean smooth, BakedModel model, BlockAndTintGetter level, BlockPos corner) {
        List<BakedQuad> quads = new ArrayList<>();
        IntArrayList sides = new IntArrayList();
        for (int side = 0; side < faces.size(); side++) {
            for (BakedQuad quad : faces.get(side)) {
                quads.add(quad);
                sides.add(side);
            }
        }
        List<List<BakedQuad>> byPart = new ArrayList<>();
        List<IntArrayList> sourcesByPart = new ArrayList<>();
        for (int part = 0; part < 8; part++) {
            byPart.add(new ArrayList<>());
            sourcesByPart.add(new IntArrayList());
        }
        for (int q = 0; q < quads.size(); q++) {
            splitIntoParts(quads.get(q), q, byPart, sourcesByPart);
        }
        // By real block and index in its list
        boolean[][] pieceShown = new boolean[8][];
        boolean anyShown = false;
        for (int part = 0; part < 8; part++) {
            IntArrayList sources = sourcesByPart.get(part);
            pieceShown[part] = new boolean[sources.size()];
            for (int i = 0; i < sources.size(); i++) {
                int side = sides.getInt(sources.getInt(i));
                pieceShown[part][i] = side >= shown[part].length || shown[part][side];
                anyShown |= pieceShown[part][i];
            }
        }
        List<List<BakedQuad>> drawn = new ArrayList<>(8);
        if (!anyShown) {
            for (int part = 0; part < 8; part++) {
                drawn.add(List.of());
            }
            return drawn;
        }
        // Vanilla's shade for each piece, and grey copies of the pieces by the quad they came from.
        // Hidden pieces count too, since a visible quad may have a corner in one
        List<int[]> greys = new ArrayList<>(8);
        List<List<BakedQuad>> spread = new ArrayList<>(8);
        if (smooth) {
            List<List<BakedQuad>> spreadOf = new ArrayList<>(quads.size());
            for (int q = 0; q < quads.size(); q++) {
                spreadOf.add(new ArrayList<>());
            }
            for (int part = 0; part < 8; part++) {
                List<BakedQuad> pieces = byPart.get(part);
                BlockPos at = partAt(corner, part);
                Capture capture = lightAsVanilla(whitened(pieces), true, level.getBlockState(at), model, level, at);
                int[] partGreys = new int[pieces.size() * 4];
                List<BakedQuad> partSpread = new ArrayList<>(pieces.size());
                for (int i = 0; i < pieces.size(); i++) {
                    BakedQuad piece = pieces.get(i);
                    int[] vertices = piece.getVertices().clone();
                    for (int v = 0; v < 4; v++) {
                        int grey = capture.colours.getInt(i * 4 + v) >> 8 & 0xFF;
                        partGreys[i * 4 + v] = grey;
                        vertices[v * STRIDE + COLOUR] = 0xFF000000 | grey << 16 | grey << 8 | grey;
                    }
                    BakedQuad shade = moved(new BakedQuad(vertices, -1, piece.getDirection(), piece.getSprite(),
                            piece.isShade()), part & 1, part >> 1 & 1, part >> 2, 0.5F);
                    partSpread.add(shade);
                    spreadOf.get(sourcesByPart.get(part).getInt(i)).add(shade);
                }
                greys.add(partGreys);
                spread.add(partSpread);
            }
            for (int q = 0; q < quads.size(); q++) {
                shadeAcross(quads.get(q), spreadOf.get(q));
            }
        }
        for (int part = 0; part < 8; part++) {
            List<BakedQuad> pieces = byPart.get(part);
            List<BakedQuad> shows = new ArrayList<>(pieces.size());
            for (int i = 0; i < pieces.size(); i++) {
                if (pieceShown[part][i]) {
                    shows.add(smooth ? darkened(pieces.get(i), greys.get(part), i, spread.get(part).get(i))
                            : pieces.get(i));
                }
            }
            drawn.add(shows);
        }
        return drawn;
    }

    /** White copies, so that lighting them gives only the shade. */
    private static List<BakedQuad> whitened(List<BakedQuad> quads) {
        List<BakedQuad> white = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices().clone();
            for (int i = 0; i < 4; i++) {
                vertices[i * STRIDE + COLOUR] = -1;
            }
            white.add(new BakedQuad(vertices, -1, quad.getDirection(), quad.getSprite(), quad.isShade()));
        }
        return white;
    }

    /** Darkens a piece where {@code spread} is darker than vanilla's shade ({@code greys} from index at * 4). */
    private static BakedQuad darkened(BakedQuad piece, int[] greys, int at, BakedQuad spread) {
        int[] vertices = piece.getVertices().clone();
        int[] wanted = spread.getVertices();
        for (int i = 0; i < 4; i++) {
            int was = greys[at * 4 + i];
            int shade = wanted[i * STRIDE + COLOUR] & 0xFF;
            if (shade < was) {
                vertices[i * STRIDE + COLOUR] = scaled(vertices[i * STRIDE + COLOUR], shade / (float) was);
            }
        }
        return new BakedQuad(vertices, piece.getTintIndex(), piece.getDirection(), piece.getSprite(), piece.isShade());
    }

    /** Multiplies red, green and blue. The colour is in R, G, B, A byte order. */
    private static int scaled(int colour, float factor) {
        int scaled = colour & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            scaled |= Math.min(255, Math.round((colour >> shift & 0xFF) * factor)) << shift;
        }
        return scaled;
    }

    /** {@code part} is x + 2y + 4z. */
    private static BlockPos partAt(BlockPos corner, int part) {
        return corner.offset(part & 1, part >> 1 & 1, part >> 2);
    }

    /**
     * Blends the shade of a quad's four corners across all its pieces, as vanilla does within one
     * face. Only for rectangles along the grid.
     */
    private static void shadeAcross(BakedQuad quad, List<BakedQuad> pieces) {
        int normal = quad.getDirection().getAxis().ordinal();
        // The two axes across the quad
        int[] axes = { normal == 0 ? 1 : 0, normal == 2 ? 1 : 2 };
        int[] vertices = quad.getVertices();
        float[] low = { Float.MAX_VALUE, Float.MAX_VALUE };
        float[] high = { -Float.MAX_VALUE, -Float.MAX_VALUE };
        for (int i = 0; i < 4; i++) {
            if (Math.abs(coordinate(vertices, i, normal) - coordinate(vertices, 0, normal)) > EPSILON) {
                return;
            }
            for (int k = 0; k < 2; k++) {
                low[k] = Math.min(low[k], coordinate(vertices, i, axes[k]));
                high[k] = Math.max(high[k], coordinate(vertices, i, axes[k]));
            }
        }
        if (high[0] - low[0] < EPSILON || high[1] - low[1] < EPSILON) {
            return;
        }
        int cornersSeen = 0;
        for (int i = 0; i < 4; i++) {
            int corner = cornerAt(vertices, i, axes, low, high);
            if (corner < 0) {
                return;
            }
            cornersSeen |= 1 << corner;
        }
        if (cornersSeen != 0b1111) {
            return;
        }
        // From the pieces with a vertex in that corner
        int[] cornerColours = new int[4];
        int coloursFound = 0;
        for (BakedQuad piece : pieces) {
            int[] at = piece.getVertices();
            for (int i = 0; i < 4; i++) {
                int corner = cornerAt(at, i, axes, low, high);
                if (corner >= 0) {
                    cornerColours[corner] = at[i * STRIDE + COLOUR];
                    coloursFound |= 1 << corner;
                }
            }
        }
        if (coloursFound != 0b1111) {
            return;
        }
        for (BakedQuad piece : pieces) {
            int[] at = piece.getVertices();
            for (int i = 0; i < 4; i++) {
                float across = (coordinate(at, i, axes[0]) - low[0]) / (high[0] - low[0]);
                float up = (coordinate(at, i, axes[1]) - low[1]) / (high[1] - low[1]);
                at[i * STRIDE + COLOUR] = blended(cornerColours, Mth.clamp(across, 0.0F, 1.0F),
                        Mth.clamp(up, 0.0F, 1.0F), at[i * STRIDE + COLOUR]);
            }
        }
    }

    private static float coordinate(int[] vertices, int vertex, int axis) {
        return Float.intBitsToFloat(vertices[vertex * STRIDE + axis]);
    }

    /** 1 for the far side along the first axis, plus 2 for the second. -1 if it isn't a corner. */
    private static int cornerAt(int[] vertices, int vertex, int[] axes, float[] low, float[] high) {
        int corner = 0;
        for (int k = 0; k < 2; k++) {
            float value = coordinate(vertices, vertex, axes[k]);
            if (Math.abs(value - high[k]) < CORNER_EPSILON) {
                corner |= 1 << k;
            } else if (Math.abs(value - low[k]) >= CORNER_EPSILON) {
                return -1;
            }
        }
        return corner;
    }

    /** Mixes four corner colours (R, G, B, A byte order) at a point from 0 to 1. Keeps the old alpha. */
    private static int blended(int[] corners, float across, float up, int replaced) {
        float[] weights = { (1 - across) * (1 - up), across * (1 - up), (1 - across) * up, across * up };
        int mixed = replaced & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            float channel = 0.0F;
            for (int corner = 0; corner < 4; corner++) {
                channel += (corners[corner] >> shift & 0xFF) * weights[corner];
            }
            mixed |= Math.min(255, Math.round(channel)) << shift;
        }
        return mixed;
    }

    /**
     * Shades the outer sides of a single mini block like those of a real block, instead of slot by
     * slot. The quads are lit and in the real block's space, {@code unlit} has their colours from
     * before. See shadedAsRealBlock.
     */
    public static void shadeFlushSides(List<BakedQuad> quads, List<BakedQuad> unlit, BlockState state,
            BakedModel model, Level level, BlockPos pos) {
        List<BakedQuad> flush = new ArrayList<>();
        List<BakedQuad> asDrawn = new ArrayList<>();
        for (int q = 0; q < quads.size(); q++) {
            BakedQuad quad = quads.get(q);
            if (onOwnSide(quad)) {
                int[] vertices = quad.getVertices().clone();
                int[] before = unlit.get(q).getVertices();
                for (int i = 0; i < 4; i++) {
                    vertices[i * STRIDE + COLOUR] = before[i * STRIDE + COLOUR];
                }
                flush.add(new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(),
                        quad.isShade()));
                asDrawn.add(quad);
            }
        }
        if (flush.isEmpty()) {
            return;
        }
        List<BakedQuad> shaded = lit(flush, state, model, level, pos);
        for (int q = 0; q < asDrawn.size(); q++) {
            int[] into = asDrawn.get(q).getVertices();
            int[] from = shaded.get(q).getVertices();
            for (int i = 0; i < 4; i++) {
                into[i * STRIDE + COLOUR] = from[i * STRIDE + COLOUR];
            }
        }
    }

    /** Only if no other mini block touches this one, or a mini room's floor would be darkened by real walls. */
    public static boolean shadedAsRealBlock(Level level, BlockPos pos) {
        if (!cornersShaded(SlotView.Kind.MINI)) {
            return false;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (!near.equals(pos) && level.getBlockState(near).getBlock() instanceof MiniBlock) {
                return false;
            }
        }
        return true;
    }

    private static boolean onOwnSide(BakedQuad quad) {
        Direction facing = quad.getDirection();
        int axis = facing.getAxis().ordinal();
        float side = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
        for (int i = 0; i < 4; i++) {
            if (Math.abs(coordinate(quad.getVertices(), i, axis) - side) > EPSILON) {
                return false;
            }
        }
        return true;
    }

    /**
     * Cuts a quad at the borders between real blocks. The pieces are moved into their block's space
     * and listed with the index of their quad.
     */
    private static void splitIntoParts(BakedQuad quad, int source, List<List<BakedQuad>> byPart,
            List<IntArrayList> sourcesByPart) {
        int[] vertices = quad.getVertices();
        // Corners as x, y, z, red, green, blue, alpha, u, v
        List<float[]> polygon = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            int at = i * STRIDE;
            int colour = vertices[at + COLOUR];
            polygon.add(new float[] {
                    Float.intBitsToFloat(vertices[at]) * 2,
                    Float.intBitsToFloat(vertices[at + 1]) * 2,
                    Float.intBitsToFloat(vertices[at + 2]) * 2,
                    colour & 0xFF, colour >> 8 & 0xFF, colour >> 16 & 0xFF, colour >>> 24,
                    Float.intBitsToFloat(vertices[at + U]), Float.intBitsToFloat(vertices[at + U + 1]) });
        }
        List<List<float[]>> pieces = List.of(polygon);
        for (int axis = 0; axis < 3; axis++) {
            List<List<float[]>> cut = new ArrayList<>();
            for (List<float[]> piece : pieces) {
                if (crosses(piece, axis)) {
                    cut.add(clip(piece, axis, true));
                    cut.add(clip(piece, axis, false));
                } else {
                    cut.add(piece);
                }
            }
            pieces = cut;
        }
        for (List<float[]> piece : pieces) {
            if (piece.size() < 3) {
                continue;
            }
            int[] part = new int[3];
            for (int axis = 0; axis < 3; axis++) {
                part[axis] = partAlong(piece, axis, quad.getDirection());
            }
            int index = part[0] + 2 * part[1] + 4 * part[2];
            List<BakedQuad> into = byPart.get(index);
            // Rectangles stay whole, other shapes become a fan
            for (int first = 1; first < piece.size() - 1; first += 2) {
                int[] cut = new int[4 * STRIDE];
                int[] corners = cornerOrder(piece, polygon, quad.getDirection(), first);
                for (int i = 0; i < 4; i++) {
                    float[] v = piece.get(corners[i]);
                    int at = i * STRIDE;
                    for (int axis = 0; axis < 3; axis++) {
                        cut[at + axis] = Float.floatToRawIntBits(v[axis] - part[axis]);
                    }
                    cut[at + COLOUR] = Math.round(v[3]) | Math.round(v[4]) << 8 | Math.round(v[5]) << 16
                            | Math.round(v[6]) << 24;
                    cut[at + U] = Float.floatToRawIntBits(v[7]);
                    cut[at + U + 1] = Float.floatToRawIntBits(v[8]);
                    cut[at + NORMAL] = vertices[NORMAL];
                }
                into.add(new BakedQuad(cut, quad.getTintIndex(), quad.getDirection(), quad.getSprite(),
                        quad.isShade()));
                sourcesByPart.get(index).add(source);
            }
        }
    }

    /**
     * The order to take a piece's corners in. Rectangles must start at the same corner as the
     * original quad, since vanilla shades corners by their index.
     */
    private static int[] cornerOrder(List<float[]> piece, List<float[]> whole, Direction facing, int first) {
        int[] fan = { 0, first, first + 1, Math.min(first + 2, piece.size() - 1) };
        if (piece.size() != 4 || whole.size() != 4) {
            return fan;
        }
        int normal = facing.getAxis().ordinal();
        int[] axes = { normal == 0 ? 1 : 0, normal == 2 ? 1 : 2 };
        int[] pieceCorners = new int[4];
        int[] wholeCorners = new int[4];
        int pieceSeen = 0;
        int wholeSeen = 0;
        for (int i = 0; i < 4; i++) {
            pieceCorners[i] = cornerOf(piece, i, axes);
            wholeCorners[i] = cornerOf(whole, i, axes);
            pieceSeen |= 1 << pieceCorners[i];
            wholeSeen |= 1 << wholeCorners[i];
        }
        // Only for rectangles, which have each corner once
        if (pieceSeen != 0b1111 || wholeSeen != 0b1111) {
            return fan;
        }
        int[] pieceAt = new int[4];
        for (int i = 0; i < 4; i++) {
            pieceAt[pieceCorners[i]] = i;
        }
        int[] order = new int[4];
        for (int i = 0; i < 4; i++) {
            order[i] = pieceAt[wholeCorners[i]];
        }
        return order;
    }

    /** The nearest corner of the polygon's bounds: 1 for the far side along the first axis, plus 2 for the second. */
    private static int cornerOf(List<float[]> polygon, int point, int[] axes) {
        int corner = 0;
        for (int k = 0; k < 2; k++) {
            float low = Float.MAX_VALUE;
            float high = -Float.MAX_VALUE;
            for (float[] v : polygon) {
                low = Math.min(low, v[axes[k]]);
                high = Math.max(high, v[axes[k]]);
            }
            if (polygon.get(point)[axes[k]] > (low + high) / 2) {
                corner |= 1 << k;
            }
        }
        return corner;
    }

    /** Whether a piece is on both sides of the middle. */
    private static boolean crosses(List<float[]> piece, int axis) {
        boolean below = false;
        boolean above = false;
        for (float[] v : piece) {
            below |= v[axis] < 1.0F - EPSILON;
            above |= v[axis] > 1.0F + EPSILON;
        }
        return below && above;
    }

    /** Cuts off everything past the middle. */
    private static List<float[]> clip(List<float[]> piece, int axis, boolean keepBelow) {
        List<float[]> kept = new ArrayList<>(piece.size() + 1);
        for (int i = 0; i < piece.size(); i++) {
            float[] from = piece.get(i == 0 ? piece.size() - 1 : i - 1);
            float[] to = piece.get(i);
            boolean fromIn = keepBelow ? from[axis] <= 1.0F : from[axis] >= 1.0F;
            boolean toIn = keepBelow ? to[axis] <= 1.0F : to[axis] >= 1.0F;
            if (fromIn != toIn) {
                float t = (1.0F - from[axis]) / (to[axis] - from[axis]);
                float[] between = new float[from.length];
                for (int k = 0; k < from.length; k++) {
                    between[k] = from[k] + (to[k] - from[k]) * t;
                }
                kept.add(between);
            }
            if (toIn) {
                kept.add(to);
            }
        }
        return kept;
    }

    /** 0 or 1. A piece exactly in the middle belongs to the block it faces out of. */
    private static int partAlong(List<float[]> piece, int axis, Direction facing) {
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        for (float[] v : piece) {
            low = Math.min(low, v[axis]);
            high = Math.max(high, v[axis]);
        }
        if (low > 1.0F - EPSILON && high < 1.0F + EPSILON) {
            boolean outward = facing.getAxis().ordinal() == axis
                    && facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            return outward ? 0 : 1;
        }
        return high < 1.0F + EPSILON ? 0 : 1;
    }

    /** Moves a piece back to the large block's space. */
    private static BakedQuad moved(BakedQuad quad, int x, int y, int z, float scale) {
        int[] vertices = quad.getVertices().clone();
        int[] by = { x, y, z };
        for (int i = 0; i < 4; i++) {
            for (int axis = 0; axis < 3; axis++) {
                int at = i * STRIDE + axis;
                vertices[at] = Float.floatToRawIntBits((Float.intBitsToFloat(vertices[at]) + by[axis]) * scale);
            }
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    /**
     * Takes over the RGB of {@code drawn} (ARGB) times {@code factor}. {@code colour} is in R, G,
     * B, A byte order and keeps its alpha.
     */
    private static int withRgbOf(int colour, int drawn, float factor) {
        int red = Math.min(255, Math.round((drawn >> 16 & 0xFF) * factor));
        int green = Math.min(255, Math.round((drawn >> 8 & 0xFF) * factor));
        int blue = Math.min(255, Math.round((drawn & 0xFF) * factor));
        return colour & 0xFF000000 | blue << 16 | green << 8 | red;
    }

    /** Makes entity lighting use full brightness. Forge reads the normals of the vertices, so those change too. */
    public static BakedQuad facingUp(BakedQuad quad) {
        int[] vertices = quad.getVertices().clone();
        for (int i = 0; i < 4; i++) {
            vertices[i * STRIDE + NORMAL] = UP_NORMAL;
        }
        return new BakedQuad(vertices, quad.getTintIndex(), Direction.UP, quad.getSprite(), quad.isShade());
    }

    /** Redraws the mini and large blocks within one block of a changed block. */
    public static void realBlockChanged(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (level.getBlockEntity(near) instanceof SlotHolderEntity holder) {
                holder.redraw();
            } else if (!near.equals(LargeBuild.cornerOf(near))
                    && level.getBlockEntity(LargeBuild.cornerOf(near)) instanceof SlotHolderEntity large) {
                large.redraw();
            }
        }
    }

    /** Called by ClientChunkCacheLightMixin. */
    public static void lightChanged(Level level, SectionPos section) {
        LIGHT_CHANGES.computeIfAbsent(level, key -> new Long2IntOpenHashMap()).mergeInt(section.asLong(), 1,
                Integer::sum);
    }

    /** Changes in all sections touching this box. A mesh is lit again when this goes up. */
    public static long lightChanges(Level level, BlockPos min, BlockPos max) {
        Long2IntMap changes = LIGHT_CHANGES.get(level);
        if (changes == null) {
            return 0;
        }
        SectionPos from = SectionPos.of(min);
        SectionPos to = SectionPos.of(max);
        long count = 0;
        for (int x = from.x(); x <= to.x(); x++) {
            for (int y = from.y(); y <= to.y(); y++) {
                for (int z = from.z(); z <= to.z(); z++) {
                    count += changes.get(SectionPos.asLong(x, y, z));
                }
            }
        }
        return count;
    }

    /** Records the colour (as ARGB) and light of each vertex. */
    private static final class Capture implements VertexConsumer {
        final IntArrayList colours = new IntArrayList();
        final IntArrayList lights = new IntArrayList();
        private int pendingColour = -1;
        private int pendingLight;

        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u,
                float v, int overlay, int light, float normalX, float normalY, float normalZ) {
            colours.add(argb((int) (red * 255.0F), (int) (green * 255.0F), (int) (blue * 255.0F),
                    (int) (alpha * 255.0F)));
            lights.add(light);
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            pendingColour = argb(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            pendingLight = u | v << 16;
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
            colours.add(pendingColour);
            lights.add(pendingLight);
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
        }

        @Override
        public void unsetDefaultColor() {
        }

        private static int argb(int red, int green, int blue, int alpha) {
            return alpha << 24 | red << 16 | green << 8 | blue;
        }
    }

    /** A model with only these quads, none of them culled. */
    private record QuadsOf(List<BakedQuad> quads, BakedModel model) implements BakedModel {
        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return model.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return model.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return model.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return model.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return model.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return model.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return model.getOverrides();
        }
    }
}
