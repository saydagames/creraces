package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

/**
 * Turns the output of vanilla's fluid renderer into quads for one slot. Undoes the section offset
 * and scales the block into its slot.
 */
final class SlotFluidQuads implements FluidRenderer.Output, VertexConsumer {

    private final List<SlotQuad> out;
    private final TextureAtlasSprite sprite;
    private final int sectionX;
    private final int sectionY;
    private final int sectionZ;
    private final float slotX;
    private final float slotY;
    private final float slotZ;
    private final float scale;
    private ChunkSectionLayer layer = ChunkSectionLayer.TRANSLUCENT;
    private final Vector3fc[] positions = new Vector3fc[4];
    private final long[] uvs = new long[4];
    private QuadInstance instance = new QuadInstance();
    private int count;
    private int current;

    SlotFluidQuads(List<SlotQuad> out, TextureAtlasSprite sprite, BlockPos virtual, float slotX, float slotY,
            float slotZ, float scale) {
        this.out = out;
        this.sprite = sprite;
        this.sectionX = virtual.getX() & 15;
        this.sectionY = virtual.getY() & 15;
        this.sectionZ = virtual.getZ() & 15;
        this.slotX = slotX;
        this.slotY = slotY;
        this.slotZ = slotZ;
        this.scale = scale;
    }

    @Override
    public VertexConsumer getBuilder(ChunkSectionLayer layer) {
        this.layer = layer;
        return this;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (count == 4) {
            finish();
        }
        current = count++;
        positions[current] = new Vector3f((x - sectionX) * scale + slotX, (y - sectionY) * scale + slotY,
                (z - sectionZ) * scale + slotZ);
        instance.setColor(current, -1);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return setColor(ARGB.color(alpha, red, green, blue));
    }

    @Override
    public VertexConsumer setColor(int color) {
        instance.setColor(current, color);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        uvs[current] = UVPair.pack(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    // The slot's light, see SlotLight
    @Override
    public VertexConsumer setUv2(int u, int v) {
        instance.setLightCoords(current, v << 16 | u);
        return this;
    }

    // Worked out from the corners instead
    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    /** Call once after the fluid renderer is done. */
    void finish() {
        if (count == 4) {
            emit();
        }
    }

    private void emit() {
        BakedQuad.MaterialInfo material = new BakedQuad.MaterialInfo(sprite, layer,
                layer.translucent() ? Sheets.translucentBlockItemSheet() : Sheets.cutoutBlockItemSheet(), -1, false,
                0);
        out.add(new SlotQuad(new BakedQuad(positions[0], positions[1], positions[2], positions[3], uvs[0], uvs[1],
                uvs[2], uvs[3], facing(), material), instance));
        instance = new QuadInstance();
        count = 0;
    }

    /** From the winding of the first three corners. */
    private Direction facing() {
        float ax = positions[1].x() - positions[0].x();
        float ay = positions[1].y() - positions[0].y();
        float az = positions[1].z() - positions[0].z();
        float bx = positions[2].x() - positions[1].x();
        float by = positions[2].y() - positions[1].y();
        float bz = positions[2].z() - positions[1].z();
        return Direction.getApproximateNearest(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx);
    }
}
