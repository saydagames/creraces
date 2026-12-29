package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.block.scaled.SlotLight;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.mixin.LevelRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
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

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;

/**
 * Draws the slots of mini blocks from a cached mesh. For large blocks, which are drawn with the
 * chunk (LargeChunkMesh), it only draws fluids, block entities and cracks.
 */
public class SlotHolderRenderer<T extends SlotHolderEntity> implements BlockEntityRenderer<T> {
    // bakeModel lists a model's quads by side in this order, then the ones that are never culled
    private static final Direction[] SIDES = Direction.values();

    public SlotHolderRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(@Nonnull T entity, float partialTick,
            @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
            int packedLight, int packedOverlay) {

        Level level = entity.getLevel();
        if (entity.isEmpty() || level == null)
            return;
        // First, since it can change the render version
        SlotLight.catchUp(level);

        CachedModel cached = cacheFor(entity);
        boolean inChunk = MiniChunkMesh.draws(entity);
        if (cached.version != entity.getRenderVersion() || cached.shading != SlotShading.settings(entity.kind())
                || cached.inChunk != inChunk || cached.missingModel != missingModel()) {
            bakeModel(entity, cached);
        } else if (cached.lightVersion != entity.getLightVersion()
                || cached.lightChanges != lightChangesAround(level, entity)) {
            // Only the light changed, which can wait a few frames
            LightRebuilds.waitFor(entity, () -> bakeModel(entity, cached));
        }
        boolean large = entity.kind() == SlotView.Kind.LARGE;
        // Vanilla draws cracks over block entities at normal size, large blocks draw their own
        MultiBufferSource buffers = large ? Minecraft.getInstance().renderBuffers().bufferSource() : bufferSource;

        // While mini light is off the chunk draws it (see MiniChunkMesh)
        if (!cached.inChunk) {
            PoseStack.Pose lastPose = poseStack.last();
            for (var entry : cached.quadsByRenderType.entrySet()) {
                VertexConsumer consumer = buffers.getBuffer(entry.getKey());
                for (BakedQuad quad : entry.getValue()) {
                    // readExistingColor=true keeps the baked tint
                    consumer.putBulkData(lastPose, quad,
                            new float[] { 1.0f, 1.0f, 1.0f, 1.0f },
                            1.0f, 1.0f, 1.0f, 1.0f,
                            lightsOf(quad),
                            packedOverlay, true);
                }
            }
        }

        // Block entities with their own renderer, such as chests and signs
        for (int i = 0; i < entity.slotCount(); i++) {
            BlockEntity slotEntity = entity.getSlotEntity(i);
            if (slotEntity != null) {
                renderSlotEntity(entity, slotEntity, i, poseStack, buffers, slotLight(level, entity, i),
                        packedOverlay, partialTick);
            }
        }
        if (entity instanceof MiniBlockEntity mini) {
            renderCracks(mini, poseStack, bufferSource);
        } else if (entity instanceof LargeBlockEntity largeBlock) {
            renderLargeCracks(largeBlock, poseStack, buffers);
        }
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

    /** A new one comes with each resource reload, which can move every texture in the atlas. */
    private static BakedModel missingModel() {
        return Minecraft.getInstance().getModelManager().getMissingModel();
    }

    /** Cracks on the slot this player is mining. */
    private static void renderCracks(MiniBlockEntity entity, PoseStack poseStack, MultiBufferSource bufferSource) {
        ScaledMining.Cracks cracks = ScaledMining.cracks();
        Level level = entity.getLevel();
        if (cracks == null || level == null || !cracks.host().equals(entity.getBlockPos())) {
            return;
        }
        int size = MiniBlockEntity.SIZE;
        int x = cracks.slot() % size;
        int y = cracks.slot() / size % size;
        int z = cracks.slot() / (size * size);
        BlockState state = entity.getSlot(x, y, z);
        if (state.isAir()) {
            return;
        }
        float scale = 1f / size;
        poseStack.pushPose();
        poseStack.translate(x * scale, y * scale, z * scale);
        poseStack.scale(scale, scale, scale);
        RenderType crumbling = ModelBakery.DESTROY_TYPES.get(Math.min(cracks.stage(), 9));
        VertexConsumer consumer = new SheetedDecalTextureGenerator(bufferSource.getBuffer(crumbling), poseStack.last(),
                1.0f);
        Minecraft.getInstance().getBlockRenderer().renderBreakingTexture(state,
                SlotView.virtualPos(level, entity.getBlockPos(), x, y, z), level, poseStack, consumer);
        poseStack.popPose();
    }

    /** Cracks on a large block. Vanilla would draw them on the placeholders, which have no model. */
    private static void renderLargeCracks(LargeBlockEntity entity, PoseStack poseStack,
            MultiBufferSource bufferSource) {
        Level level = entity.getLevel();
        BlockState state = entity.block();
        int stage = largeCracksStage(entity);
        if (stage < 0 || level == null || state.isAir()) {
            return;
        }
        float scale = (float) SlotView.Kind.LARGE.scale();
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        RenderType crumbling = ModelBakery.DESTROY_TYPES.get(Math.min(stage, 9));
        VertexConsumer consumer = new SheetedDecalTextureGenerator(bufferSource.getBuffer(crumbling), poseStack.last(),
                1.0f);
        Minecraft.getInstance().getBlockRenderer().renderBreakingTexture(state,
                SlotView.virtualPos(level, SlotView.Kind.LARGE, entity.getBlockPos(), 0, 0, 0), level, poseStack,
                consumer);
        poseStack.popPose();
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
        return LevelRenderer.getLightColor(level, SlotView.virtualPos(level, kind, host.getBlockPos(),
                slot % size, slot / size % size, slot / (size * size)));
    }

    /** Block and sky light are compared separately. */
    private static int brightestIn(Level level, BlockPos corner) {
        int block = 0;
        int sky = 0;
        for (BlockPos part : LargeBuild.parts(corner)) {
            int light = LevelRenderer.getLightColor(level, part);
            block = Math.max(block, LightTexture.block(light));
            sky = Math.max(sky, LightTexture.sky(light));
        }
        return LightTexture.pack(block, sky);
    }

    @SuppressWarnings("unchecked")
    private static <E extends BlockEntity> void renderSlotEntity(SlotHolderEntity host, E slotEntity, int slot,
            PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay,
            float partialTick) {
        BlockEntityRenderer<E> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher()
                .getRenderer(slotEntity);
        if (renderer == null) {
            return;
        }
        poseStack.pushPose();
        float scale = (float) host.kind().scale();
        int size = host.kind().slotsPerSide;
        poseStack.translate(slot % size * scale, slot / size % size * scale, slot / (size * size) * scale);
        poseStack.scale(scale, scale, scale);
        renderer.render(slotEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
        poseStack.popPose();
    }

    void bakeModel(T entity, CachedModel cached) {
        cached.quadsByRenderType.clear();
        cached.version = entity.getRenderVersion();
        cached.lightVersion = entity.getLightVersion();
        cached.shading = SlotShading.settings(entity.kind());
        cached.inChunk = MiniChunkMesh.draws(entity);
        cached.missingModel = missingModel();

        SlotView.Kind kind = entity.kind();
        final float scale = (float) kind.scale();
        var blockRenderer = Minecraft.getInstance().getBlockRenderer();
        var level = entity.getLevel();
        if (level == null)
            return;
        cached.lightChanges = lightChangesAround(level, entity);

        BlockPos pos = entity.getBlockPos().immutable();
        boolean asRealBlock = kind == SlotView.Kind.MINI && SlotShading.shadedAsRealBlock(level, pos);
        entity.forEachOccupied((x, y, z, state) -> {
            // Also the water of a waterlogged block
            if (!state.getFluidState().isEmpty()) {
                addFluid(cached.quadsByRenderType, level, kind, pos, x, y, z, state, scale, cached.inChunk);
            }

            if (kind == SlotView.Kind.LARGE || state.getRenderShape() != RenderShape.MODEL)
                return;

            BakedModel model = blockRenderer.getBlockModel(state);
            boolean fullScale = entity.isFullScale(x, y, z);
            // Full-scale slots share the mini block's seed, so the texture lines up
            long seed = fullScale ? state.getSeed(pos) : state.getSeed(pos) + kind.toIndex(x, y, z);
            RandomSource random = RandomSource.create(seed);

            RenderType rt = cached.inChunk ? ItemBlockRenderTypes.getChunkRenderType(state)
                    : getEntityCompatibleRenderType(state);
            List<BakedQuad> quads = cached.quadsByRenderType.computeIfAbsent(rt, k -> new ArrayList<>());

            // Read at the slot, for its block entity and biome
            BlockPos tintPos = SlotView.virtualPos(level, kind, pos, x, y, z);
            List<List<BakedQuad>> faces = new ArrayList<>();
            for (Direction dir : SIDES) {
                faces.add(model.getQuads(state, dir, random));
            }
            faces.add(model.getQuads(state, null, random));
            if (fullScale) {
                List<List<BakedQuad>> cropped = cropToSlot(faces, x, y, z);
                if (cropped != null) {
                    faces = cropped;
                }
            }
            // The random offset of flowers and grass
            Vec3 offset = state.getOffset(level, tintPos);
            float tx = (float) (x + offset.x) * scale;
            float ty = (float) (y + offset.y) * scale;
            float tz = (float) (z + offset.z) * scale;
            for (int i = 0; i < faces.size(); i++) {
                // The last list holds the quads the model never culls
                if (i < SIDES.length && !shows(level, state, pos, tintPos, x, y, z, SIDES[i])) {
                    continue;
                }
                addTransformedQuads(quads, faces.get(i), tx, ty, tz, scale, state, model, level, tintPos, pos,
                        asRealBlock);
            }
        });
        if (cached.inChunk) {
            sendToChunk(entity, cached);
        } else {
            cached.chunkMesh = Map.of();
            if (SlotShading.facesShaded(kind)) {
                for (List<BakedQuad> quads : cached.quadsByRenderType.values()) {
                    quads.replaceAll(SlotShading::facingUp);
                }
            }
        }
    }

    /** Hands the mesh to the chunk (see MiniChunkMesh) and has the chunk drawn again. */
    private static void sendToChunk(SlotHolderEntity holder, CachedModel cached) {
        Map<RenderType, List<BakedQuad>> mesh = new HashMap<>();
        cached.quadsByRenderType.forEach((layer, quads) -> {
            // SlotShading.lit already shaded the faces
            quads.replaceAll(quad -> new BakedQuad(quad.getVertices(), quad.getTintIndex(), quad.getDirection(),
                    quad.getSprite(), false));
            mesh.put(layer, List.copyOf(quads));
        });
        cached.chunkMesh = Map.copyOf(mesh);
        BlockState state = holder.getBlockState();
        holder.getLevel().sendBlockUpdated(holder.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
    }

    /** The mesh the chunk draws (see MiniChunkMesh), by chunk layer. Read by the chunk builder. */
    static Map<RenderType, List<BakedQuad>> chunkMesh(SlotHolderEntity holder) {
        return holder.getRenderCache() instanceof CachedModel cached ? cached.chunkMesh : Map.of();
    }

    /**
     * Whether a slot's face toward a side shows. Slots are the same size, so vanilla's check works between
     * them. A real block beside is four times larger and hides only the slots its face covers: a real slab
     * hides the lower ones. Large blocks hide nothing, as their real blocks don't occlude.
     */
    private static boolean shows(Level level, BlockState state, BlockPos holder, BlockPos slotPos, int x, int y,
            int z, Direction side) {
        int next = side.getAxis().choose(x, y, z) + side.getAxisDirection().getStep();
        boolean inside = next >= 0 && next < MiniBlockEntity.SIZE;
        BlockPos besidePos = holder.relative(side);
        if (inside || level.getBlockEntity(besidePos) instanceof MiniBlockEntity) {
            return Block.shouldRenderFace(state, level, slotPos, side, slotPos.relative(side));
        }
        BlockState beside = level.getBlockState(besidePos);
        if (!beside.canOcclude()) {
            return true;
        }
        VoxelShape covering = beside.getFaceOcclusionShape(level, besidePos, side.getOpposite());
        if (Block.isShapeFullBlock(covering)) {
            return false;
        }
        VoxelShape face = state.getFaceOcclusionShape(level, slotPos, side);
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

    // Ints per vertex: position (3), colour, u, v, light, normal
    private static final int STRIDE = 8;
    private static final int U = 4;
    private static final int LIGHT = 6;

    @Nullable
    private static BakedQuad cropQuad(BakedQuad quad, int x, int y, int z) {
        int[] vertices = quad.getVertices();
        Direction.Axis normal = quad.getDirection().getAxis();
        // The face's two axes and the slot's place along them
        Direction.Axis across = normal == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        Direction.Axis up = normal == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
        int slotAcross = across.choose(x, y, z);
        int slotUp = up.choose(x, y, z);

        // By corner, across and up
        float[][] cornerUv = new float[4][];
        int[] cornerOf = new int[4];
        for (int i = 0; i < 4; i++) {
            int a = corner(vertices, i, across);
            int b = corner(vertices, i, up);
            int n = corner(vertices, i, normal);
            if (a < 0 || b < 0 || n < 0) {
                return null; // Not a whole face
            }
            cornerOf[i] = a + 2 * b;
            int at = i * STRIDE + U;
            float u = Float.intBitsToFloat(vertices[at]);
            float v = Float.intBitsToFloat(vertices[at + 1]);
            cornerUv[cornerOf[i]] = new float[] { u, v };
        }
        for (float[] uv : cornerUv) {
            if (uv == null) {
                return null;
            }
        }

        int[] cropped = vertices.clone();
        int size = MiniBlockEntity.SIZE;
        for (int i = 0; i < 4; i++) {
            float a = (slotAcross + (cornerOf[i] & 1)) / (float) size;
            float b = (slotUp + (cornerOf[i] >> 1)) / (float) size;
            for (int k = 0; k < 2; k++) {
                float value = (1 - a) * (1 - b) * cornerUv[0][k] + a * (1 - b) * cornerUv[1][k]
                        + (1 - a) * b * cornerUv[2][k] + a * b * cornerUv[3][k];
                cropped[i * STRIDE + U + k] = Float.floatToRawIntBits(value);
            }
        }
        return new BakedQuad(cropped, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    /** Per corner. */
    private static int[] lightsOf(BakedQuad quad) {
        int[] vertices = quad.getVertices();
        return new int[] { vertices[LIGHT], vertices[STRIDE + LIGHT], vertices[2 * STRIDE + LIGHT],
                vertices[3 * STRIDE + LIGHT] };
    }

    /** 0 or 1, or -1 if it is somewhere between. */
    private static int corner(int[] vertices, int vertex, Direction.Axis axis) {
        float value = Float.intBitsToFloat(vertices[vertex * STRIDE + axis.ordinal()]);
        if (Math.abs(value) < 1.0E-4f) {
            return 0;
        }
        return Math.abs(value - 1.0f) < 1.0E-4f ? 1 : -1;
    }

    /** Tints and lights a slot's quads (see SlotShading) and moves them into place. */
    private void addTransformedQuads(List<BakedQuad> out, List<BakedQuad> in, float tx, float ty, float tz,
            float scale, BlockState state, BakedModel model, Level level, BlockPos tintPos, BlockPos holderPos,
            boolean asRealBlock) {
        var blockColors = Minecraft.getInstance().getBlockColors();
        List<BakedQuad> tinted = new ArrayList<>(in.size());
        for (BakedQuad quad : in) {
            int[] vertices = quad.getVertices().clone();
            if (quad.isTinted()) {
                // Swap red and blue, vertex colours are stored the other way round
                int color = blockColors.getColor(state, level, tintPos, quad.getTintIndex());
                int r = (color >> 16) & 0xFF;
                int g = (color >> 8) & 0xFF;
                int b = color & 0xFF;
                for (int i = 0; i < 4; i++) {
                    vertices[i * STRIDE + 3] = 0xFF000000 | (b << 16) | (g << 8) | r;
                }
            }
            // -1 because the tint is already in the vertices
            tinted.add(new BakedQuad(vertices, -1, quad.getDirection(), quad.getSprite(), quad.isShade()));
        }
        List<BakedQuad> lit = SlotShading.lit(tinted, state, model, level, tintPos);

        for (BakedQuad quad : lit) {
            int[] vertices = quad.getVertices();
            for (int i = 0; i < 4; i++) {
                int offset = i * STRIDE;
                vertices[offset] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset]) * scale + tx);
                vertices[offset + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset + 1]) * scale + ty);
                vertices[offset + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset + 2]) * scale + tz);
            }
        }
        if (asRealBlock) {
            SlotShading.shadeFlushSides(lit, tinted, state, model, level, holderPos);
        }
        out.addAll(lit);
    }

    /** Light changes in and around a holder. */
    private static long lightChangesAround(Level level, SlotHolderEntity holder) {
        BlockPos pos = holder.getBlockPos();
        int reach = holder.kind().blocksPerSide;
        return SlotShading.lightChanges(level, pos.offset(-1, -1, -1), pos.offset(reach, reach, reach));
    }

    /**
     * The entity render type for a block's layer. Chunk render types draw nothing from a block
     * entity renderer on Fabric.
     */
    private static RenderType getEntityCompatibleRenderType(BlockState state) {
        RenderType chunk = ItemBlockRenderTypes.getChunkRenderType(state);
        if (chunk == RenderType.translucent()) {
            return RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS);
        }
        // Works for solid blocks too
        return RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS);
    }

    /** Draws a slot's fluid with vanilla's fluid renderer, reading its neighbours through SlotView. */
    private static void addFluid(Map<RenderType, List<BakedQuad>> quadsByRenderType, Level level,
            SlotView.Kind kind, BlockPos host, int x, int y, int z, BlockState state, float scale,
            boolean inChunk) {
        FluidState fluid = state.getFluidState();
        RenderType layer = ItemBlockRenderTypes.getRenderLayer(fluid);
        RenderType rt = inChunk ? layer : layer == RenderType.translucent()
                ? RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)
                : RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS);
        List<BakedQuad> quads = quadsByRenderType.computeIfAbsent(rt, k -> new ArrayList<>());
        var blockRenderer = Minecraft.getInstance().getBlockRenderer();
        BlockPos virtual = SlotView.virtualPos(level, kind, host, x, y, z);
        SlotFluidQuads capture = new SlotFluidQuads(quads, blockRenderer.getBlockModelShaper().getParticleIcon(state),
                virtual, x * scale, y * scale, z * scale, scale);
        blockRenderer.renderLiquid(virtual, level, capture, state, fluid);
        capture.finish();
    }

    /**
     * Mini blocks would be culled with their section while the camera is inside one. Large blocks
     * never cross a section.
     */
    @Override
    public boolean shouldRenderOffScreen(@Nonnull T blockEntity) {
        return blockEntity.kind() == SlotView.Kind.MINI;
    }

    /** No distance limit, unlike vanilla's 64 blocks for block entities. */
    @Override
    public boolean shouldRender(@Nonnull T blockEntity, @Nonnull Vec3 cameraPos) {
        if (blockEntity instanceof LargeBlockEntity large && !drawsMore(large)) {
            return false;
        }
        if (shouldRenderOffScreen(blockEntity) && !inView(blockEntity.getBlockPos())) {
            return false;
        }
        int distance = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
        return Vec3.atCenterOf(blockEntity.getBlockPos()).closerThan(cameraPos, distance);
    }

    // Iris's shadow pass draws block entities with the same checks
    private static final MethodHandle IRIS_SHADOW_PASS = irisShadowPass();

    /**
     * Mini blocks are drawn from the global block entity list (see shouldRenderOffScreen), which vanilla and
     * Sodium don't check against the view. Not during Iris's shadow pass: minis out of view can cast shadows
     * into it.
     */
    private static boolean inView(BlockPos pos) {
        Frustum view = ((LevelRendererAccessor) Minecraft.getInstance().levelRenderer).creraces$cullingFrustum();
        // A little bigger for lids and signs that stick out
        return view == null || inShadowPass() || view.isVisible(new AABB(pos).inflate(0.5));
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

    static class CachedModel {
        long version = -1;
        int shading = -1;
        final Map<RenderType, List<BakedQuad>> quadsByRenderType = new HashMap<>();
        // Whether the chunk draws it, see MiniChunkMesh
        boolean inChunk;
        // What the chunk draws, read by the chunk builder
        volatile Map<RenderType, List<BakedQuad>> chunkMesh = Map.of();
        // Stands for the models it was baked from, see missingModel
        BakedModel missingModel;
        // See lightChangesAround
        long lightChanges = -1;
        long lightVersion = -1;
    }
}
