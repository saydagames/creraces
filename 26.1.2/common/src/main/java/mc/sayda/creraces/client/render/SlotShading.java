package mc.sayda.creraces.client.render;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.QuadInstance;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import mc.sayda.creraces.block.MiniBlock;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lights the meshes of mini and large blocks with vanilla's own block lighting. Mini blocks are lit
 * per slot in virtual space, large blocks per real block they cover. The shade is stored in the
 * quads' colours.
 */
public final class SlotShading {
    private static final float EPSILON = 1.0E-4F;
    // For points that were cut and moved back, which adds rounding errors
    private static final float CORNER_EPSILON = 1.0E-3F;
    // The order vanilla asks a model part for its quads
    private static final Direction[] SIDES_THEN_NONE = { Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST, null };
    // Counts light changes per chunk section, so a mesh knows when to be lit again. Render thread only
    private static final Map<Level, Long2IntMap> LIGHT_CHANGES = new MapMaker().weakKeys().makeMap();

    private SlotShading() {
    }

    public static boolean facesShaded(SlotView.Kind kind) {
        return kind == SlotView.Kind.LARGE ? CreRacesConfig.LARGE_FACE_SHADING.get()
                : CreRacesConfig.MINI_FACE_SHADING.get();
    }

    /** Also needs smooth lighting to be on. */
    public static boolean cornersShaded(SlotView.Kind kind) {
        boolean shaded = kind == SlotView.Kind.LARGE ? CreRacesConfig.LARGE_CORNER_SHADING.get()
                : CreRacesConfig.MINI_CORNER_SHADING.get();
        return shaded && Minecraft.getInstance().options.ambientOcclusion().get();
    }

    /** The settings a mesh was shaded with, to notice changes. */
    public static int settings(SlotView.Kind kind) {
        return (facesShaded(kind) ? 1 : 0) | (cornersShaded(kind) ? 2 : 0);
    }

    /**
     * One variant of a block's model: its quads by culled side with the unculled ones last, and
     * whether its first part has smooth lighting.
     */
    public record ModelQuads(List<List<BakedQuad>> faces, boolean ambientOcclusion, Material.Baked particle) {
        public static ModelQuads of(BlockStateModel model, long seed) {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(RandomSource.create(seed), parts);
            List<List<BakedQuad>> faces = new ArrayList<>(SIDES_THEN_NONE.length);
            for (Direction side : SIDES_THEN_NONE) {
                List<BakedQuad> quads = new ArrayList<>();
                for (BlockStateModelPart part : parts) {
                    quads.addAll(part.getQuads(side));
                }
                faces.add(quads);
            }
            boolean ambientOcclusion = !parts.isEmpty() && parts.getFirst().useAmbientOcclusion();
            return new ModelQuads(faces, ambientOcclusion, model.particleMaterial());
        }
    }

    /**
     * Lights a mini slot's quads at its virtual position and returns copies. The quads are in block
     * space (0 to 1) with their tint in the colour.
     */
    public static List<SlotQuad> lit(List<SlotQuad> quads, BlockState state, ModelQuads model,
            BlockAndTintGetter level, BlockPos pos) {
        if (quads.isEmpty()) {
            return quads;
        }
        List<QuadInstance> shades = lightAsVanilla(quads, cornersShaded(SlotView.Kind.MINI) && model.ambientOcclusion(),
                model.particle(), state, level, pos);
        CardinalLighting sides = level.cardinalLighting();
        List<SlotQuad> lit = new ArrayList<>(quads.size());
        for (int q = 0; q < quads.size(); q++) {
            SlotQuad quad = quads.get(q);
            QuadInstance shade = shades.get(q);
            // Divide by the face shade to keep only the corners'
            float face = facesShaded(SlotView.Kind.MINI) ? 1.0F : faceShade(sides, quad.quad());
            QuadInstance drawn = new QuadInstance();
            for (int i = 0; i < 4; i++) {
                drawn.setColor(i, ARGB.multiply(quad.colour(i), scaled(shade.getColor(i), 1.0F / face)));
                drawn.setLightCoords(i, shade.getLightCoords(i));
            }
            lit.add(new SlotQuad(quad.quad(), drawn));
        }
        return lit;
    }

    /** See BlockModelLighter. */
    private static float faceShade(CardinalLighting sides, BakedQuad quad) {
        return quad.materialInfo().shade() ? sides.byFace(quad.direction()) : sides.up();
    }

    /** The shade (as grey) and light vanilla would give these untinted quads. */
    private static List<QuadInstance> lightAsVanilla(List<SlotQuad> quads, boolean ambientOcclusion,
            Material.Baked particle, BlockState state, BlockAndTintGetter level, BlockPos pos) {
        QuadCollection.Builder unculled = new QuadCollection.Builder();
        for (SlotQuad quad : quads) {
            unculled.addUnculledFace(quad.quad());
        }
        BlockStateModel only = new SingleVariant(new SimpleModelWrapper(unculled.build(), ambientOcclusion, particle));
        List<QuadInstance> shades = new ArrayList<>(quads.size());
        new ModelBlockRenderer(ambientOcclusion, false, Minecraft.getInstance().getBlockColors()).tesselateBlock(
                (x, y, z, quad, instance) -> shades.add(SlotQuad.copyOf(instance)), 0, 0, 0, level, pos, state, only,
                0L);
        return shades;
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
    public static List<List<SlotQuad>> largeChunkPieces(List<List<SlotQuad>> faces, boolean[][] shown,
            boolean smooth, Material.Baked particle, BlockAndTintGetter level, BlockPos corner) {
        List<SlotQuad> quads = new ArrayList<>();
        IntArrayList sides = new IntArrayList();
        for (int side = 0; side < faces.size(); side++) {
            for (SlotQuad quad : faces.get(side)) {
                quads.add(quad);
                sides.add(side);
            }
        }
        List<List<SlotQuad>> byPart = new ArrayList<>();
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
        List<List<SlotQuad>> drawn = new ArrayList<>(8);
        if (!anyShown) {
            for (int part = 0; part < 8; part++) {
                drawn.add(List.of());
            }
            return drawn;
        }
        // Vanilla's shade for each piece, and grey copies of the pieces by the quad they came from.
        // Hidden pieces count too, since a visible quad may have a corner in one
        List<int[]> greys = new ArrayList<>(8);
        List<List<SlotQuad>> spread = new ArrayList<>(8);
        if (smooth) {
            List<List<SlotQuad>> spreadOf = new ArrayList<>(quads.size());
            for (int q = 0; q < quads.size(); q++) {
                spreadOf.add(new ArrayList<>());
            }
            for (int part = 0; part < 8; part++) {
                List<SlotQuad> pieces = byPart.get(part);
                BlockPos at = partAt(corner, part);
                List<QuadInstance> shades = lightAsVanilla(pieces, true, particle, level.getBlockState(at), level, at);
                int[] partGreys = new int[pieces.size() * 4];
                List<SlotQuad> partSpread = new ArrayList<>(pieces.size());
                for (int i = 0; i < pieces.size(); i++) {
                    QuadInstance shade = shades.get(i);
                    for (int v = 0; v < 4; v++) {
                        partGreys[i * 4 + v] = shade.getColor(v) & 0xFF;
                    }
                    SlotQuad grey = new SlotQuad(pieces.get(i).quad(), shade).moved(0.5F, (part & 1) * 0.5F,
                            (part >> 1 & 1) * 0.5F, (part >> 2) * 0.5F);
                    partSpread.add(grey);
                    spreadOf.get(sourcesByPart.get(part).getInt(i)).add(grey);
                }
                greys.add(partGreys);
                spread.add(partSpread);
            }
            for (int q = 0; q < quads.size(); q++) {
                shadeAcross(quads.get(q), spreadOf.get(q));
            }
        }
        for (int part = 0; part < 8; part++) {
            List<SlotQuad> pieces = byPart.get(part);
            List<SlotQuad> shows = new ArrayList<>(pieces.size());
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

    /** Darkens a piece where {@code spread} is darker than vanilla's shade ({@code greys} from index at * 4). */
    private static SlotQuad darkened(SlotQuad piece, int[] greys, int at, SlotQuad spread) {
        QuadInstance colours = SlotQuad.copyOf(piece.instance());
        for (int i = 0; i < 4; i++) {
            int was = greys[at * 4 + i];
            int shade = spread.colour(i) & 0xFF;
            if (shade < was) {
                colours.setColor(i, scaled(piece.colour(i), shade / (float) was));
            }
        }
        return new SlotQuad(piece.quad(), colours);
    }

    /** Multiplies red, green and blue. */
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
    private static void shadeAcross(SlotQuad quad, List<SlotQuad> pieces) {
        int normal = quad.quad().direction().getAxis().ordinal();
        // The two axes across the quad
        int[] axes = { normal == 0 ? 1 : 0, normal == 2 ? 1 : 2 };
        float[] low = { Float.MAX_VALUE, Float.MAX_VALUE };
        float[] high = { -Float.MAX_VALUE, -Float.MAX_VALUE };
        for (int i = 0; i < 4; i++) {
            if (Math.abs(quad.coordinate(i, normal) - quad.coordinate(0, normal)) > EPSILON) {
                return;
            }
            for (int k = 0; k < 2; k++) {
                low[k] = Math.min(low[k], quad.coordinate(i, axes[k]));
                high[k] = Math.max(high[k], quad.coordinate(i, axes[k]));
            }
        }
        if (high[0] - low[0] < EPSILON || high[1] - low[1] < EPSILON) {
            return;
        }
        int cornersSeen = 0;
        for (int i = 0; i < 4; i++) {
            int corner = cornerAt(quad, i, axes, low, high);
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
        for (SlotQuad piece : pieces) {
            for (int i = 0; i < 4; i++) {
                int corner = cornerAt(piece, i, axes, low, high);
                if (corner >= 0) {
                    cornerColours[corner] = piece.colour(i);
                    coloursFound |= 1 << corner;
                }
            }
        }
        if (coloursFound != 0b1111) {
            return;
        }
        for (SlotQuad piece : pieces) {
            for (int i = 0; i < 4; i++) {
                float across = (piece.coordinate(i, axes[0]) - low[0]) / (high[0] - low[0]);
                float up = (piece.coordinate(i, axes[1]) - low[1]) / (high[1] - low[1]);
                piece.instance().setColor(i, blended(cornerColours, Mth.clamp(across, 0.0F, 1.0F),
                        Mth.clamp(up, 0.0F, 1.0F), piece.colour(i)));
            }
        }
    }

    /** 1 for the far side along the first axis, plus 2 for the second. -1 if it isn't a corner. */
    private static int cornerAt(SlotQuad quad, int vertex, int[] axes, float[] low, float[] high) {
        int corner = 0;
        for (int k = 0; k < 2; k++) {
            float value = quad.coordinate(vertex, axes[k]);
            if (Math.abs(value - high[k]) < CORNER_EPSILON) {
                corner |= 1 << k;
            } else if (Math.abs(value - low[k]) >= CORNER_EPSILON) {
                return -1;
            }
        }
        return corner;
    }

    /** Mixes four corner colours at a point from 0 to 1. Keeps the old alpha. */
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
    public static void shadeFlushSides(List<SlotQuad> quads, List<SlotQuad> unlit, BlockState state,
            ModelQuads model, BlockAndTintGetter level, BlockPos pos) {
        List<SlotQuad> flush = new ArrayList<>();
        List<SlotQuad> asDrawn = new ArrayList<>();
        for (int q = 0; q < quads.size(); q++) {
            SlotQuad quad = quads.get(q);
            if (onOwnSide(quad)) {
                flush.add(new SlotQuad(quad.quad(), unlit.get(q).instance()));
                asDrawn.add(quad);
            }
        }
        if (flush.isEmpty()) {
            return;
        }
        List<SlotQuad> shaded = lit(flush, state, model, level, pos);
        for (int q = 0; q < asDrawn.size(); q++) {
            for (int i = 0; i < 4; i++) {
                asDrawn.get(q).instance().setColor(i, shaded.get(q).colour(i));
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

    private static boolean onOwnSide(SlotQuad quad) {
        Direction facing = quad.quad().direction();
        int axis = facing.getAxis().ordinal();
        float side = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
        for (int i = 0; i < 4; i++) {
            if (Math.abs(quad.coordinate(i, axis) - side) > EPSILON) {
                return false;
            }
        }
        return true;
    }

    /**
     * Cuts a quad at the borders between real blocks. The pieces are moved into their block's space
     * and listed with the index of their quad.
     */
    private static void splitIntoParts(SlotQuad quad, int source, List<List<SlotQuad>> byPart,
            List<IntArrayList> sourcesByPart) {
        // Corners as x, y, z, alpha, red, green, blue, u, v
        List<float[]> polygon = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            int colour = quad.colour(i);
            long uv = quad.quad().packedUV(i);
            polygon.add(new float[] {
                    quad.coordinate(i, 0) * 2, quad.coordinate(i, 1) * 2, quad.coordinate(i, 2) * 2,
                    colour >>> 24, colour >> 16 & 0xFF, colour >> 8 & 0xFF, colour & 0xFF,
                    UVPair.unpackU(uv), UVPair.unpackV(uv) });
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
                part[axis] = partAlong(piece, axis, quad.quad().direction());
            }
            int index = part[0] + 2 * part[1] + 4 * part[2];
            List<SlotQuad> into = byPart.get(index);
            // Rectangles stay whole, other shapes become a fan
            for (int first = 1; first < piece.size() - 1; first += 2) {
                Vector3fc[] positions = new Vector3fc[4];
                long[] uvs = new long[4];
                QuadInstance colours = new QuadInstance();
                int[] corners = cornerOrder(piece, polygon, quad.quad().direction(), first);
                for (int i = 0; i < 4; i++) {
                    float[] v = piece.get(corners[i]);
                    positions[i] = new Vector3f(v[0] - part[0], v[1] - part[1], v[2] - part[2]);
                    colours.setColor(i, Math.round(v[3]) << 24 | Math.round(v[4]) << 16 | Math.round(v[5]) << 8
                            | Math.round(v[6]));
                    uvs[i] = UVPair.pack(v[7], v[8]);
                }
                into.add(new SlotQuad(SlotQuad.reshaped(quad.quad(), positions, uvs), colours));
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
}
