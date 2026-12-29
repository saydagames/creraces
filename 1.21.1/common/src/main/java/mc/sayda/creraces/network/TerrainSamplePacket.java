package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.screen.TerritoryMapScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.util.function.Supplier;

/**
 * S2C: terrain colours around the player for the territory map. SUB x SUB samples per chunk, as
 * packed MapColor bytes like in MapItemSavedData. 0 is an unloaded chunk or no surface.
 */
@SuppressWarnings("null")
public class TerrainSamplePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "terrain_sample");

    /** Samples per chunk axis, 2 pixels each on the map. */
    public static final int SUB = 5;
    public static final int SUB2 = SUB * SUB; // 25 bytes per chunk

    public static final int RADIUS = 64; // in chunks, 129 x 129 x 25 bytes are about 406 KB

    public final int originCX, originCZ;
    public final int width, height;
    /** Index: (rz * width + rx) * SUB2 + sy * SUB + sx */
    public final byte[] colors;

    public TerrainSamplePacket(int originCX, int originCZ, int width, int height, byte[] colors) {
        this.originCX = originCX;
        this.originCZ = originCZ;
        this.width = width;
        this.height = height;
        this.colors = colors;
    }

    public TerrainSamplePacket(FriendlyByteBuf buf) {
        this.originCX = buf.readInt();
        this.originCZ = buf.readInt();
        this.width = buf.readVarInt();
        this.height = buf.readVarInt();
        int len = buf.readVarInt();
        int maxLen = (RADIUS * 2 + 1) * (RADIUS * 2 + 1) * SUB2;
        if (len < 0 || len > maxLen) throw new IllegalStateException("Oversized terrain sample packet: " + len);
        this.colors = new byte[len];
        buf.readBytes(this.colors);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(originCX);
        buf.writeInt(originCZ);
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(colors.length);
        buf.writeBytes(colors);
    }

    public static TerrainSamplePacket buildFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int pcx = player.chunkPosition().x;
        int pcz = player.chunkPosition().z;
        int w = RADIUS * 2 + 1;
        byte[] colors = new byte[w * w * SUB2];

        for (int rz = 0; rz < w; rz++) {
            for (int rx = 0; rx < w; rx++) {
                int cx = pcx - RADIUS + rx;
                int cz = pcz - RADIUS + rz;

                // Only loaded chunks
                if (level.getChunkSource().getChunkNow(cx, cz) == null) continue;

                int baseIdx = (rz * w + rx) * SUB2;
                for (int sy = 0; sy < SUB; sy++) {
                    for (int sx = 0; sx < SUB; sx++) {
                        // 1, 4, 8, 11 and 14
                        int bx = cx * 16 + (sx * 16 + 8) / SUB;
                        int bz = cz * 16 + (sy * 16 + 8) / SUB;
                        colors[baseIdx + sy * SUB + sx] = sampleBlock(level, bx, bz);
                    }
                }
            }
        }
        return new TerrainSamplePacket(pcx - RADIUS, pcz - RADIUS, w, w, colors);
    }

    private static byte sampleBlock(ServerLevel level, int bx, int bz) {
        try {
            int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz);
            int northY = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz - 1);

            // First block from the surface down with a map colour
            MapColor color = MapColor.NONE;
            for (int dy = 0; dy <= 5; dy++) {
                int y = surfaceY - 1 - dy;
                if (y < level.getMinBuildHeight()) break;
                BlockPos pos = new BlockPos(bx, y, bz);
                color = level.getBlockState(pos).getMapColor(level, pos);
                if (color != MapColor.NONE) break;
            }
            if (color == MapColor.NONE) return 0;

            // Shaded by the height of the block to the north, like vanilla maps without the dithering
            MapColor.Brightness brightness;
            if (surfaceY > northY) brightness = MapColor.Brightness.HIGH;
            else if (surfaceY < northY) brightness = MapColor.Brightness.LOW;
            else brightness = MapColor.Brightness.NORMAL;

            return color.getPackedId(brightness);
        } catch (Exception e) {
            // Only leaves a blank pixel
            return 0;
        }
    }

    /** Opaque ABGR for NativeImage.setPixelRGBA, 0 stays 0. */
    public static int packedToArgb(byte packed) {
        return MapColor.getColorFromPackedId(packed & 0xFF);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        var context = contextSupplier.get();
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> TerritoryMapScreen.updateTerrain(this)));
    }
}
