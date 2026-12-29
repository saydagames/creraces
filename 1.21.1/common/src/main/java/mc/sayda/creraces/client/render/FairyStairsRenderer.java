package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Draws the ramp of a fairy stair with the texture of its planks. */
public class FairyStairsRenderer implements BlockEntityRenderer<FairyStairsBlockEntity> {
    // Retextured faces by baked model and planks. Entries go away with the old models after a reload
    private final Map<BakedModel, Map<Block, List<BakedQuad>>> cache = new WeakHashMap<>();

    public FairyStairsRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FairyStairsBlockEntity stairs, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        BlockState state = stairs.getBlockState();
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = blocks.getBlockModel(state);
        List<BakedQuad> quads = cache.computeIfAbsent(model, m -> new HashMap<>())
                .computeIfAbsent(stairs.getMaterial(), planks -> retexture(model, state,
                        blocks.getBlockModel(planks.defaultBlockState()).getParticleIcon()));
        VertexConsumer consumer = buffers.getBuffer(Sheets.solidBlockSheet());
        PoseStack.Pose pose = poseStack.last();
        for (BakedQuad quad : quads) {
            consumer.putBulkData(pose, quad, 1.0f, 1.0f, 1.0f, 1.0f, light, overlay);
        }
    }

    // For FairyStairsItemRenderMixin
    private static final Map<BakedModel, Map<Block, BakedModel>> ITEM_MODELS = new WeakHashMap<>();

    public static BakedModel itemModel(BakedModel model, Block material) {
        return ITEM_MODELS.computeIfAbsent(model, m -> new HashMap<>()).computeIfAbsent(material,
                planks -> new RetexturedModel(model, Minecraft.getInstance().getBlockRenderer()
                        .getBlockModel(planks.defaultBlockState()).getParticleIcon()));
    }

    private static List<BakedQuad> retexture(BakedModel model, BlockState state, TextureAtlasSprite target) {
        List<BakedQuad> result = new ArrayList<>();
        RandomSource random = RandomSource.create(42L);
        for (Direction side : Direction.values()) {
            model.getQuads(state, side, random).forEach(quad -> result.add(retexture(quad, target)));
        }
        model.getQuads(state, null, random).forEach(quad -> result.add(retexture(quad, target)));
        return result;
    }

    /** Moves the texture coordinates to {@code target}. */
    private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite target) {
        TextureAtlasSprite source = quad.getSprite();
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            // u and v come after the position (3) and colour (1)
            int uv = i * stride + 4;
            float u = (Float.intBitsToFloat(vertices[uv]) - source.getU0()) / (source.getU1() - source.getU0());
            float v = (Float.intBitsToFloat(vertices[uv + 1]) - source.getV0()) / (source.getV1() - source.getV0());
            vertices[uv] = Float.floatToRawIntBits(target.getU0() + u * (target.getU1() - target.getU0()));
            vertices[uv + 1] = Float.floatToRawIntBits(target.getV0() + v * (target.getV1() - target.getV0()));
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), target, quad.isShade());
    }

    /** A model with all faces on one texture. Each side is made when first drawn. */
    private static final class RetexturedModel implements BakedModel {
        private final BakedModel base;
        private final TextureAtlasSprite sprite;
        // Null is for faces that are never culled
        private final Map<Direction, List<BakedQuad>> quads = new HashMap<>();

        RetexturedModel(BakedModel base, TextureAtlasSprite sprite) {
            this.base = base;
            this.sprite = sprite;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return quads.computeIfAbsent(side, s -> base.getQuads(state, s, random).stream()
                    .map(quad -> retexture(quad, sprite)).toList());
        }

        @Override
        public boolean useAmbientOcclusion() {
            return base.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return base.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return base.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return base.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return sprite;
        }

        @Override
        public ItemTransforms getTransforms() {
            return base.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return base.getOverrides();
        }
    }
}
