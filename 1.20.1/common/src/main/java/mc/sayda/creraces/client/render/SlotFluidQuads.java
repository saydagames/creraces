package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.List;

/**
 * Turns the output of vanilla's fluid renderer into quads for one slot. Undoes the section offset
 * and scales the block into its slot.
 */
final class SlotFluidQuads implements VertexConsumer {

    private final List<BakedQuad> out;
    private final TextureAtlasSprite sprite;
    private final int sectionX;
    private final int sectionY;
    private final int sectionZ;
    private final float slotX;
    private final float slotY;
    private final float slotZ;
    private final float scale;
    private int[] vertices = new int[32];
    private int count;
    private int current;

    SlotFluidQuads(List<BakedQuad> out, TextureAtlasSprite sprite, BlockPos virtual, float slotX, float slotY,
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
    public VertexConsumer vertex(double x, double y, double z) {
        current = count * 8;
        putPosition((float) x, (float) y, (float) z);
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        putColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        putUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    // The slot's light, see SlotLight
    @Override
    public VertexConsumer uv2(int u, int v) {
        vertices[current + 6] = v << 16 | u;
        return this;
    }

    // Worked out from the corners instead
    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {
        if (++count == 4) {
            emit();
        }
    }

    // Every vertex has its own colour
    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
    }

    @Override
    public void unsetDefaultColor() {
    }

    /** Quads are finished after every fourth vertex. */
    void finish() {
    }

    private void putPosition(float x, float y, float z) {
        vertices[current] = Float.floatToRawIntBits((x - sectionX) * scale + slotX);
        vertices[current + 1] = Float.floatToRawIntBits((y - sectionY) * scale + slotY);
        vertices[current + 2] = Float.floatToRawIntBits((z - sectionZ) * scale + slotZ);
        vertices[current + 3] = -1;
    }

    // R, G, B, A byte order
    private void putColor(int red, int green, int blue, int alpha) {
        vertices[current + 3] = alpha << 24 | blue << 16 | green << 8 | red;
    }

    private void putUv(float u, float v) {
        vertices[current + 4] = Float.floatToRawIntBits(u);
        vertices[current + 5] = Float.floatToRawIntBits(v);
    }

    private void emit() {
        out.add(new BakedQuad(vertices, -1, facing(), sprite, false));
        vertices = new int[32];
        count = 0;
    }

    /** From the winding of the first three corners. */
    private Direction facing() {
        float ax = coordinate(1, 0) - coordinate(0, 0);
        float ay = coordinate(1, 1) - coordinate(0, 1);
        float az = coordinate(1, 2) - coordinate(0, 2);
        float bx = coordinate(2, 0) - coordinate(1, 0);
        float by = coordinate(2, 1) - coordinate(1, 1);
        float bz = coordinate(2, 2) - coordinate(1, 2);
        return Direction.getNearest(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx);
    }

    private float coordinate(int vertex, int axis) {
        return Float.intBitsToFloat(vertices[vertex * 8 + axis]);
    }
}
