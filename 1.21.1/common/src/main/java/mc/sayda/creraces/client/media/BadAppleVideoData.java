package mc.sayda.creraces.client.media;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reads the Bad Apple video in data/creraces/media/badapple.rle. Format: big-endian header (width,
 * height, frameCount, fps), a table of frame offsets, then each frame as runs of (unsigned byte
 * count, boolean value) in row-major order.
 */
public class BadAppleVideoData {
    private static final String RESOURCE_PATH = "data/creraces/media/badapple.rle";

    public final int width;
    public final int height;
    public final int frameCount;
    public final float fps;

    private final ByteBuffer data;
    private final int[] frameOffsets;

    public BadAppleVideoData() throws IOException {
        try (InputStream in = BadAppleVideoData.class.getClassLoader().getResourceAsStream(RESOURCE_PATH)) {
            if (in == null) {
                throw new IOException("Bad Apple video resource not found: " + RESOURCE_PATH);
            }
            data = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.BIG_ENDIAN);
        }

        width = data.getInt();
        height = data.getInt();
        frameCount = data.getInt();
        fps = data.getFloat();

        frameOffsets = new int[frameCount];
        for (int i = 0; i < frameCount; i++) {
            frameOffsets[i] = data.getInt();
        }
    }

    public float getDuration() {
        return frameCount / fps;
    }

    /** Decodes a frame into {@code target}, white and black, both opaque. */
    public void decodeFrame(int frameIndex, NativeImage target) {
        int pos = frameOffsets[frameIndex];
        int end = (frameIndex < frameCount - 1) ? frameOffsets[frameIndex + 1] : data.capacity();
        int total = width * height;

        int pixelIndex = 0;
        while (pos < end && pixelIndex < total) {
            int count = data.get(pos++) & 0xFF;
            boolean white = data.get(pos++) != 0;
            int color = white ? 0xFFFFFFFF : 0xFF000000;

            int remaining = Math.min(count, total - pixelIndex);
            for (int i = 0; i < remaining; i++) {
                target.setPixelRGBA(pixelIndex % width, pixelIndex / width, color);
                pixelIndex++;
            }
        }
    }
}
