package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** A quad with a colour (ARGB) and light for each corner. The tint is already part of the colour. */
public record SlotQuad(BakedQuad quad, QuadInstance instance) {

    /** Moves the tint (ARGB, or -1) into the quad's colour. */
    public static SlotQuad tinted(BakedQuad quad, int tint, boolean unshaded, boolean solid) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        BakedQuad.MaterialInfo drawn = new BakedQuad.MaterialInfo(info.sprite(),
                solid ? ChunkSectionLayer.SOLID : info.layer(), info.itemRenderType(), -1,
                info.shade() && !unshaded, info.lightEmission());
        QuadInstance instance = new QuadInstance();
        instance.setColor(tint);
        return new SlotQuad(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), drawn),
                instance);
    }

    /** Same as in ModelBlockRenderer, -1 for none. */
    public static int tintAt(BlockState state, BlockAndTintGetter level, BlockPos pos, int tintIndex) {
        BlockTintSource source = tintIndex < 0 ? null
                : Minecraft.getInstance().getBlockColors().getTintSource(state, tintIndex);
        return source == null ? -1 : source.colorInWorld(state, level, pos);
    }

    /** Copies a quad with other corners and texture coordinates. */
    public static BakedQuad reshaped(BakedQuad quad, Vector3fc[] positions, long[] uvs) {
        return new BakedQuad(positions[0], positions[1], positions[2], positions[3], uvs[0], uvs[1], uvs[2],
                uvs[3], quad.direction(), quad.materialInfo());
    }

    public static QuadInstance copyOf(QuadInstance from) {
        QuadInstance copy = new QuadInstance();
        for (int i = 0; i < 4; i++) {
            copy.setColor(i, from.getColor(i));
            copy.setLightCoords(i, from.getLightCoords(i));
        }
        return copy;
    }

    /** {@code axis} is 0 for x, 1 for y and 2 for z. */
    public float coordinate(int vertex, int axis) {
        return quad.position(vertex).get(axis);
    }

    public int colour(int vertex) {
        return instance.getColor(vertex);
    }

    /**
     * For the chunk, without vanilla's face shade, as the colours already hold it. The chunk works out its own
     * light, so the dimmest corner's is kept as emission. Magma stays full bright this way.
     */
    public SlotQuad unshaded() {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        BakedQuad.MaterialInfo flat = new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(),
                info.tintIndex(), false, Math.max(info.lightEmission(), dimmestLight()));
        return new SlotQuad(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), flat),
                instance);
    }

    /** The lowest block or sky light of the four corners. */
    private int dimmestLight() {
        int dimmest = Integer.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            int light = instance.getLightCoords(i);
            dimmest = Math.min(dimmest, Math.min(LightCoordsUtil.block(light), LightCoordsUtil.sky(light)));
        }
        return dimmest;
    }

    /** Copies the quad, scaled and then moved. */
    public SlotQuad moved(float scale, float x, float y, float z) {
        Vector3fc[] positions = new Vector3fc[4];
        long[] uvs = new long[4];
        for (int i = 0; i < 4; i++) {
            Vector3fc at = quad.position(i);
            positions[i] = new Vector3f(at.x() * scale + x, at.y() * scale + y, at.z() * scale + z);
            uvs[i] = quad.packedUV(i);
        }
        return new SlotQuad(reshaped(quad, positions, uvs), copyOf(instance));
    }

    /** Same as vanilla does for blocks outside of chunks. */
    public void draw(PoseStack.Pose pose, VertexConsumer consumer) {
        consumer.putBakedQuad(pose, quad, instance);
    }
}
