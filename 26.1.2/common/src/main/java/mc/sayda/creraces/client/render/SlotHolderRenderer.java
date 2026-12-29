package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.block.scaled.SlotLight;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.mixin.LevelRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3fc;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;

/**
 * Draws the slots of mini blocks from a cached mesh. For large blocks, which are drawn with the
 * chunk (LargeChunkMesh), it only draws fluids, block entities and cracks.
 */
public class SlotHolderRenderer<T extends SlotHolderEntity>
        implements BlockEntityRenderer<T, SlotHolderRenderer.SlotHolderRenderState> {
    // Unlit and untinted, as in vanilla
    private static final QuadInstance CRACKS = new QuadInstance();
    // ModelQuads lists a model's quads by side in this order, then the ones that are never culled
    private static final Direction[] SIDES = Direction.values();

    private final boolean offScreen;

    /** {@code offScreen} draws them from the global block entity list, see shouldRenderOffScreen. */
    public SlotHolderRenderer(BlockEntityRendererProvider.Context context, boolean offScreen) {
        this.offScreen = offScreen;
    }

    @Override
    public SlotHolderRenderState createRenderState() {
        return new SlotHolderRenderState();
    }

    @Override
    public void extractRenderState(T entity, SlotHolderRenderState state, float partialTick, Vec3 cameraPos,
            @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, cameraPos, breakProgress);
        state.mesh = Map.of();
        state.slotEntities.clear();
        state.cracks = null;
        if (entity.isEmpty() || !(entity.getLevel() instanceof ClientLevel level)) {
            return;
        }
        // First, since it can change the render version
        SlotLight.catchUp(level);

        CachedModel cached = cacheFor(entity);
        boolean inChunk = MiniChunkMesh.draws(entity);
        if (cached.version != entity.getRenderVersion() || cached.shading != SlotShading.settings(entity.kind())
                || cached.inChunk != inChunk || cached.models != blockModels()) {
            bakeModel(entity, cached, level);
        } else if (cached.lightVersion != entity.getLightVersion()
                || cached.lightChanges != lightChangesAround(level, entity)) {
            // Only the light changed, which can wait a few frames
            LightRebuilds.waitFor(entity, () -> bakeModel(entity, cached, level));
        }
        state.mesh = cached.mesh;
        state.meshInChunk = cached.inChunk;

        // Block entities with their own renderer, such as chests and signs
        float scale = (float) entity.kind().scale();
        int size = entity.kind().slotsPerSide;
        for (int i = 0; i < entity.slotCount(); i++) {
            BlockEntity slotEntity = entity.getSlotEntity(i);
            if (slotEntity != null) {
                Vec3 corner = new Vec3(i % size * scale, i / size % size * scale, i / (size * size) * scale);
                BlockEntityRenderState slotState = extractSlotEntity(slotEntity, partialTick,
                        cameraSeenFrom(cameraPos, entity.getBlockPos(), corner, slotEntity.getBlockPos(), scale));
                if (slotState != null) {
                    slotState.lightCoords = slotLight(level, entity, i);
                    state.slotEntities.add(new SlotEntityDraw(slotState, corner, scale));
                }
            }
        }
        if (entity instanceof MiniBlockEntity mini) {
            state.cracks = slotCracks(mini);
        } else if (entity instanceof LargeBlockEntity large) {
            // Vanilla draws these at normal size, large blocks draw their own
            state.breakProgress = null;
            state.cracks = largeCracks(large);
        }
    }

    @Override
    public void submit(SlotHolderRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        // While mini light is off the chunk draws it (see MiniChunkMesh)
        if (!state.meshInChunk) {
            state.mesh.forEach((layer, quads) -> collector.submitCustomGeometry(poseStack, movingBlockType(layer),
                    (pose, consumer) -> {
                        for (SlotQuad quad : quads) {
                            quad.draw(pose, consumer);
                        }
                    }));
        }
        ModelFeatureRenderer.CrumblingOverlay breakProgress = state.breakProgress;
        if (breakProgress != null && !state.mesh.isEmpty()) {
            collector.submitCustomGeometry(poseStack, ModelBakery.DESTROY_TYPES.get(breakProgress.progress()),
                    (pose, consumer) -> {
                        VertexConsumer decal = new SheetedDecalTextureGenerator(consumer, breakProgress.cameraPose(),
                                1.0F);
                        for (List<SlotQuad> quads : state.mesh.values()) {
                            for (SlotQuad quad : quads) {
                                decal.putBakedQuad(pose, quad.quad(), CRACKS);
                            }
                        }
                    });
        }
        BlockEntityRenderDispatcher dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        for (SlotEntityDraw slot : state.slotEntities) {
            poseStack.pushPose();
            poseStack.translate(slot.corner().x, slot.corner().y, slot.corner().z);
            poseStack.scale(slot.scale(), slot.scale(), slot.scale());
            dispatcher.submit(slot.state(), poseStack, collector, camera);
            poseStack.popPose();
        }
        Cracks cracks = state.cracks;
        if (cracks != null) {
            poseStack.pushPose();
            poseStack.translate(cracks.corner().x, cracks.corner().y, cracks.corner().z);
            poseStack.scale(cracks.scale(), cracks.scale(), cracks.scale());
            collector.submitBreakingBlockModel(poseStack, cracks.model(), cracks.seed(), cracks.stage());
            poseStack.popPose();
        }
    }

    /** The types vanilla uses for blocks moved by a piston. */
    private static RenderType movingBlockType(ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID -> RenderTypes.solidMovingBlock();
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
        };
    }

    /** Kept on the holder. A cache with a fixed size would rebuild everything each frame once too many are in view. */
    private static CachedModel cacheFor(SlotHolderEntity entity) {
        if (entity.getRenderCache() instanceof CachedModel kept) {
            return kept;
        }
        CachedModel made = new CachedModel();
        entity.setRenderCache(made);
        return made;
    }

    /** Null if it has no renderer. */
    @Nullable
    private static <E extends BlockEntity, S extends BlockEntityRenderState> S extractSlotEntity(E slotEntity,
            float partialTick, Vec3 cameraPos) {
        BlockEntityRenderer<E, S> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher()
                .getRenderer(slotEntity);
        if (renderer == null) {
            return null;
        }
        S state = renderer.createRenderState();
        renderer.extractRenderState(slotEntity, state, partialTick, cameraPos, null);
        return state;
    }

    /** The camera relative to a slot's virtual position, for renderers that change with distance. */
    private static Vec3 cameraSeenFrom(Vec3 cameraPos, BlockPos host, Vec3 corner, BlockPos virtual, float scale) {
        Vec3 slotCorner = Vec3.atLowerCornerOf(host).add(corner);
        return cameraPos.subtract(slotCorner).scale(1.0F / scale).add(Vec3.atLowerCornerOf(virtual));
    }

    /** Cracks on the slot this player is mining. */
    @Nullable
    private static Cracks slotCracks(MiniBlockEntity entity) {
        ScaledMining.Cracks cracks = ScaledMining.cracks();
        Level level = entity.getLevel();
        if (cracks == null || level == null || !cracks.host().equals(entity.getBlockPos())) {
            return null;
        }
        int size = MiniBlockEntity.SIZE;
        int x = cracks.slot() % size;
        int y = cracks.slot() / size % size;
        int z = cracks.slot() / (size * size);
        BlockState state = entity.getSlot(x, y, z);
        if (state.getRenderShape() != RenderShape.MODEL) {
            return null;
        }
        float scale = 1f / size;
        BlockPos virtual = SlotView.virtualPos(level, entity.getBlockPos(), x, y, z);
        return new Cracks(blockModels().get(state), state.getSeed(virtual), Math.min(cracks.stage(), 9),
                new Vec3(x * scale, y * scale, z * scale), scale);
    }

    /** Cracks on a large block. Vanilla would draw them on the placeholders, which have no model. */
    @Nullable
    private static Cracks largeCracks(LargeBlockEntity entity) {
        Level level = entity.getLevel();
        BlockState state = entity.block();
        int stage = largeCracksStage(entity);
        if (stage < 0 || level == null || state.getRenderShape() != RenderShape.MODEL) {
            return null;
        }
        BlockPos virtual = SlotView.virtualPos(level, SlotView.Kind.LARGE, entity.getBlockPos(), 0, 0, 0);
        return new Cracks(blockModels().get(state), state.getSeed(virtual), Math.min(stage, 9), Vec3.ZERO,
                (float) SlotView.Kind.LARGE.scale());
    }

    /** The furthest of its eight blocks, or -1. */
    private static int largeCracksStage(LargeBlockEntity entity) {
        Long2ObjectMap<SortedSet<BlockDestructionProgress>> progress =
                ((LevelRendererAccessor) Minecraft.getInstance().levelRenderer).creraces$destructionProgress();
        if (progress.isEmpty()) {
            return -1;
        }
        int stage = -1;
        for (BlockPos part : LargeBuild.parts(entity.getBlockPos())) {
            SortedSet<BlockDestructionProgress> cracks = progress.get(part.asLong());
            if (cracks != null && !cracks.isEmpty()) {
                stage = Math.max(stage, cracks.last().getProgress());
            }
        }
        return stage;
    }

    /** The slot's light, or the brightest in a large block. */
    private static int slotLight(Level level, SlotHolderEntity host, int slot) {
        SlotView.Kind kind = host.kind();
        if (kind == SlotView.Kind.LARGE) {
            return brightestIn(level, host.getBlockPos());
        }
        int size = kind.slotsPerSide;
        return LevelRenderer.getLightCoords(level, SlotView.virtualPos(level, kind, host.getBlockPos(),
                slot % size, slot / size % size, slot / (size * size)));
    }

    /** Block and sky light are compared separately. */
    private static int brightestIn(Level level, BlockPos corner) {
        int block = 0;
        int sky = 0;
        for (BlockPos part : LargeBuild.parts(corner)) {
            int light = LevelRenderer.getLightCoords(level, part);
            block = Math.max(block, LightCoordsUtil.block(light));
            sky = Math.max(sky, LightCoordsUtil.sky(light));
        }
        return LightCoordsUtil.pack(block, sky);
    }

    private static BlockStateModelSet blockModels() {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet();
    }

    void bakeModel(T entity, CachedModel cached, ClientLevel level) {
        Map<ChunkSectionLayer, List<SlotQuad>> mesh = new EnumMap<>(ChunkSectionLayer.class);
        cached.version = entity.getRenderVersion();
        cached.lightVersion = entity.getLightVersion();
        cached.shading = SlotShading.settings(entity.kind());
        cached.inChunk = MiniChunkMesh.draws(entity);
        cached.models = blockModels();
        cached.lightChanges = lightChangesAround(level, entity);

        SlotView.Kind kind = entity.kind();
        final float scale = (float) kind.scale();
        BlockStateModelSet models = blockModels();
        boolean cutoutLeaves = Minecraft.getInstance().options.cutoutLeaves().get();
        BlockPos pos = entity.getBlockPos().immutable();
        boolean asRealBlock = kind == SlotView.Kind.MINI && SlotShading.shadedAsRealBlock(level, pos);
        entity.forEachOccupied((x, y, z, state) -> {
            // Also the water of a waterlogged block
            if (!state.getFluidState().isEmpty()) {
                addFluid(mesh, level, kind, pos, x, y, z, state, scale);
            }

            if (kind == SlotView.Kind.LARGE || state.getRenderShape() != RenderShape.MODEL)
                return;

            boolean fullScale = entity.isFullScale(x, y, z);
            // Full-scale slots share the mini block's seed, so the texture lines up
            long seed = fullScale ? state.getSeed(pos) : state.getSeed(pos) + kind.toIndex(x, y, z);
            BlockStateModel blockModel = models.get(state);
            // Their chunk model reads the planks from the block entity
            if (entity.getSlotEntity(kind.toIndex(x, y, z)) instanceof FairyStairsBlockEntity stairs) {
                blockModel = FairyStairsModels.retextured(blockModel, stairs.getMaterial());
            }
            SlotShading.ModelQuads model = SlotShading.ModelQuads.of(blockModel, seed);

            // Read at the slot, for its block entity and biome
            BlockPos tintPos = SlotView.virtualPos(level, kind, pos, x, y, z);
            List<List<BakedQuad>> faces = model.faces();
            if (fullScale) {
                List<List<BakedQuad>> cropped = cropToSlot(faces, x, y, z);
                if (cropped != null) {
                    faces = cropped;
                }
            }
            boolean solid = ModelBlockRenderer.forceOpaque(cutoutLeaves, state);
            List<SlotQuad> tinted = new ArrayList<>();
            for (int i = 0; i < faces.size(); i++) {
                // The last list holds the quads the model never culls
                if (i < SIDES.length && !shows(level, state, pos, tintPos, x, y, z, SIDES[i])) {
                    continue;
                }
                for (BakedQuad quad : faces.get(i)) {
                    int tint = SlotQuad.tintAt(state, level, tintPos, quad.materialInfo().tintIndex());
                    tinted.add(SlotQuad.tinted(quad, tint, false, solid));
                }
            }
            // The random offset of flowers and grass
            Vec3 offset = state.getOffset(tintPos);
            float tx = (float) (x + offset.x) * scale;
            float ty = (float) (y + offset.y) * scale;
            float tz = (float) (z + offset.z) * scale;
            addTransformedQuads(mesh, tinted, tx, ty, tz, scale, state, model, level, tintPos, pos,
                    asRealBlock);
        });
        if (cached.inChunk) {
            // SlotShading.lit already shaded the faces
            mesh.replaceAll((layer, quads) -> quads.stream().map(SlotQuad::unshaded).toList());
        }
        // Only once it's done, as the chunk builder reads it
        cached.mesh = mesh;
        if (cached.inChunk) {
            BlockState host = entity.getBlockState();
            // Has the chunk drawn again
            level.sendBlockUpdated(pos, host, host, Block.UPDATE_CLIENTS);
        }
    }

    /** The mesh the chunk draws (see MiniChunkMesh), by layer. Read by the chunk builder. */
    static Map<ChunkSectionLayer, List<SlotQuad>> chunkMesh(SlotHolderEntity holder) {
        return holder.getRenderCache() instanceof CachedModel cached && cached.inChunk ? cached.mesh : Map.of();
    }

    /**
     * Whether a slot's face toward a side shows. Slots are the same size, so vanilla's check works between
     * them. A real block beside is four times larger and hides only the slots its face covers: a real slab
     * hides the lower ones. Large blocks hide nothing, as their real blocks don't occlude.
     */
    private static boolean shows(ClientLevel level, BlockState state, BlockPos holder, BlockPos slotPos, int x,
            int y, int z, Direction side) {
        int next = side.getAxis().choose(x, y, z) + side.getAxisDirection().getStep();
        boolean inside = next >= 0 && next < MiniBlockEntity.SIZE;
        BlockPos besidePos = holder.relative(side);
        if (inside || level.getBlockEntity(besidePos) instanceof MiniBlockEntity) {
            return Block.shouldRenderFace(state, level.getBlockState(slotPos.relative(side)), side);
        }
        BlockState beside = level.getBlockState(besidePos);
        if (!beside.canOcclude()) {
            return true;
        }
        VoxelShape covering = beside.getFaceOcclusionShape(side.getOpposite());
        if (Block.isShapeFullBlock(covering)) {
            return false;
        }
        VoxelShape face = state.getFaceOcclusionShape(side);
        return face.isEmpty() || Shapes.joinIsNotEmpty(inMiniBlock(face, x, y, z), covering, BooleanOp.ONLY_FIRST);
    }

    /** A slot's face, shrunk to the slot's place in its mini block. Vanilla's faces run through the whole block. */
    private static VoxelShape inMiniBlock(VoxelShape face, int x, int y, int z) {
        double scale = 1.0 / MiniBlockEntity.SIZE;
        VoxelShape placed = Shapes.empty();
        for (AABB box : face.toAabbs()) {
            placed = Shapes.or(placed, Shapes.box((x + box.minX) * scale, (y + box.minY) * scale,
                    (z + box.minZ) * scale, (x + box.maxX) * scale, (y + box.maxY) * scale,
                    (z + box.maxZ) * scale));
        }
        return placed;
    }

    /**
     * Crops a full-scale slot's quads to the part of the texture it covers. Null if the model isn't
     * made of whole block faces.
     */
    @Nullable
    private static List<List<BakedQuad>> cropToSlot(List<List<BakedQuad>> faces, int x, int y, int z) {
        List<List<BakedQuad>> cropped = new ArrayList<>();
        for (List<BakedQuad> face : faces) {
            List<BakedQuad> out = new ArrayList<>();
            for (BakedQuad quad : face) {
                BakedQuad part = cropQuad(quad, x, y, z);
                if (part == null) {
                    return null;
                }
                out.add(part);
            }
            cropped.add(out);
        }
        return cropped;
    }

    @Nullable
    private static BakedQuad cropQuad(BakedQuad quad, int x, int y, int z) {
        Direction.Axis normal = quad.direction().getAxis();
        // The face's two axes and the slot's place along them
        Direction.Axis across = normal == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        Direction.Axis up = normal == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
        int slotAcross = across.choose(x, y, z);
        int slotUp = up.choose(x, y, z);

        // By corner, across and up
        float[][] cornerUv = new float[4][];
        int[] cornerOf = new int[4];
        for (int i = 0; i < 4; i++) {
            int a = corner(quad, i, across);
            int b = corner(quad, i, up);
            int n = corner(quad, i, normal);
            if (a < 0 || b < 0 || n < 0) {
                return null; // Not a whole face
            }
            cornerOf[i] = a + 2 * b;
            long uv = quad.packedUV(i);
            cornerUv[cornerOf[i]] = new float[] { UVPair.unpackU(uv), UVPair.unpackV(uv) };
        }
        for (float[] uv : cornerUv) {
            if (uv == null) {
                return null;
            }
        }

        Vector3fc[] positions = new Vector3fc[4];
        long[] uvs = new long[4];
        int size = MiniBlockEntity.SIZE;
        for (int i = 0; i < 4; i++) {
            float a = (slotAcross + (cornerOf[i] & 1)) / (float) size;
            float b = (slotUp + (cornerOf[i] >> 1)) / (float) size;
            float[] value = new float[2];
            for (int k = 0; k < 2; k++) {
                value[k] = (1 - a) * (1 - b) * cornerUv[0][k] + a * (1 - b) * cornerUv[1][k]
                        + (1 - a) * b * cornerUv[2][k] + a * b * cornerUv[3][k];
            }
            positions[i] = quad.position(i);
            uvs[i] = UVPair.pack(value[0], value[1]);
        }
        return SlotQuad.reshaped(quad, positions, uvs);
    }

    /** 0 or 1, or -1 if it is somewhere between. */
    private static int corner(BakedQuad quad, int vertex, Direction.Axis axis) {
        float value = quad.position(vertex).get(axis.ordinal());
        if (Math.abs(value) < 1.0E-4F) {
            return 0;
        }
        return Math.abs(value - 1.0F) < 1.0E-4F ? 1 : -1;
    }

    /** Lights a slot's quads (see SlotShading) and moves them into place. */
    private static void addTransformedQuads(Map<ChunkSectionLayer, List<SlotQuad>> mesh, List<SlotQuad> tinted,
            float tx, float ty, float tz, float scale, BlockState state, SlotShading.ModelQuads model,
            ClientLevel level, BlockPos tintPos, BlockPos holderPos, boolean asRealBlock) {
        List<SlotQuad> lit = SlotShading.lit(tinted, state, model, level, tintPos);
        List<SlotQuad> placed = new ArrayList<>(lit.size());
        for (SlotQuad quad : lit) {
            placed.add(quad.moved(scale, tx, ty, tz));
        }
        if (asRealBlock) {
            SlotShading.shadeFlushSides(placed, tinted, state, model, level, holderPos);
        }
        for (SlotQuad quad : placed) {
            mesh.computeIfAbsent(quad.quad().materialInfo().layer(), layer -> new ArrayList<>()).add(quad);
        }
    }

    /** Light changes in and around a holder. */
    private static long lightChangesAround(Level level, SlotHolderEntity holder) {
        BlockPos pos = holder.getBlockPos();
        int reach = holder.kind().blocksPerSide;
        return SlotShading.lightChanges(level, pos.offset(-1, -1, -1), pos.offset(reach, reach, reach));
    }

    /** Draws a slot's fluid with vanilla's fluid renderer, reading its neighbours through SlotView. */
    private static void addFluid(Map<ChunkSectionLayer, List<SlotQuad>> mesh, ClientLevel level,
            SlotView.Kind kind, BlockPos host, int x, int y, int z, BlockState state, float scale) {
        FluidState fluid = state.getFluidState();
        FluidStateModelSet fluidModels = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        BlockPos virtual = SlotView.virtualPos(level, kind, host, x, y, z);
        List<SlotQuad> quads = new ArrayList<>();
        SlotFluidQuads capture = new SlotFluidQuads(quads, fluidModels.get(fluid).stillMaterial().sprite(), virtual,
                x * scale, y * scale, z * scale, scale);
        new FluidRenderer(fluidModels).tesselate(level, virtual, capture, state, fluid);
        capture.finish();
        for (SlotQuad quad : quads) {
            mesh.computeIfAbsent(quad.quad().materialInfo().layer(), layer -> new ArrayList<>()).add(quad);
        }
    }

    /**
     * Mini blocks would be culled with their section while the camera is inside one. Large blocks
     * never cross a section.
     */
    @Override
    public boolean shouldRenderOffScreen() {
        return offScreen;
    }

    /** No distance limit, unlike vanilla's 64 blocks. */
    @Override
    public int getViewDistance() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    }

    /** The chunk already draws a large block's model. */
    @Override
    public boolean shouldRender(T blockEntity, Vec3 cameraPos) {
        if (blockEntity instanceof LargeBlockEntity large && !drawsMore(large)) {
            return false;
        }
        if (offScreen && !inView(blockEntity.getBlockPos())) {
            return false;
        }
        return BlockEntityRenderer.super.shouldRender(blockEntity, cameraPos);
    }

    // Iris's shadow pass draws block entities with the same checks
    private static final MethodHandle IRIS_SHADOW_PASS = irisShadowPass();

    /**
     * Mini blocks are drawn from the global block entity list (see shouldRenderOffScreen), which vanilla and
     * Sodium don't check against the view. Not during Iris's shadow pass: minis out of view can cast shadows
     * into it.
     */
    private static boolean inView(BlockPos pos) {
        Frustum view = Minecraft.getInstance().gameRenderer.getMainCamera().getCullFrustum();
        // A little bigger for lids and signs that stick out
        return inShadowPass() || view.isVisible(new AABB(pos).inflate(0.5));
    }

    private static boolean inShadowPass() {
        try {
            return IRIS_SHADOW_PASS != null && (boolean) IRIS_SHADOW_PASS.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }

    /** IrisApi.isRenderingShadowPass from Iris or Oculus, or null without them. */
    @Nullable
    private static MethodHandle irisShadowPass() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            MethodType returnsBoolean = MethodType.methodType(boolean.class);
            return MethodHandles.publicLookup().findVirtual(api, "isRenderingShadowPass", returnsBoolean).bindTo(iris);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    /** Whether there is a fluid, block entity or cracks to draw. */
    private static boolean drawsMore(LargeBlockEntity large) {
        BlockEntity slotEntity = large.getSlotEntity(0);
        return !large.block().getFluidState().isEmpty() || largeCracksStage(large) >= 0 || slotEntity != null
                && Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(slotEntity) != null;
    }

    /**
     * For NeoForge's culling, with room for open chest lids. Takes any BlockEntity, or it wouldn't
     * override NeoForge's method.
     */
    public AABB getRenderBoundingBox(BlockEntity blockEntity) {
        int reach = blockEntity instanceof SlotHolderEntity holder ? holder.kind().blocksPerSide - 1 : 0;
        return new AABB(blockEntity.getBlockPos()).expandTowards(reach, reach, reach).inflate(1);
    }

    public static class SlotHolderRenderState extends BlockEntityRenderState {
        Map<ChunkSectionLayer, List<SlotQuad>> mesh = Map.of();
        boolean meshInChunk;
        final List<SlotEntityDraw> slotEntities = new ArrayList<>();
        @Nullable
        Cracks cracks;
    }

    /** {@code offset} is the slot's corner in the holder. */
    private record SlotEntityDraw(BlockEntityRenderState state, Vec3 corner, float scale) {
    }

    private record Cracks(BlockStateModel model, long seed, int stage, Vec3 corner, float scale) {
    }

    static class CachedModel {
        long version = -1;
        int shading = -1;
        // Replaced when baked again, never changed, since render states and the chunk builder hold on to it
        volatile Map<ChunkSectionLayer, List<SlotQuad>> mesh = Map.of();
        // Whether the chunk draws it, see MiniChunkMesh
        boolean inChunk;
        // The models it was baked from. Each resource reload replaces them, and can move every texture in the atlas
        BlockStateModelSet models;
        // See lightChangesAround
        long lightChanges = -1;
        long lightVersion = -1;
    }
}
