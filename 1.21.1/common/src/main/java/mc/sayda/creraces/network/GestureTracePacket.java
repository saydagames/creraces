package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.spellcraft.GestureTrail;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * C2S: new points of a gesture, for others to see. {@code start} begins a new one from {@code yaw}
 * and {@code pitch}. Empty updates mean the player is still drawing.
 */
public class GestureTracePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "gesture_trace");
    private static final int MAX_POINTS = 256;

    private final boolean start;
    private final float yaw;
    private final float pitch;
    private final List<Spell.Point> points;

    public GestureTracePacket(boolean start, float yaw, float pitch, List<Spell.Point> points) {
        this.start = start;
        this.yaw = yaw;
        this.pitch = pitch;
        this.points = points;
    }

    public GestureTracePacket(FriendlyByteBuf buf) {
        this.start = buf.readBoolean();
        this.yaw = buf.readFloat();
        this.pitch = buf.readFloat();
        int count = Math.min(buf.readVarInt(), MAX_POINTS);
        this.points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(new Spell.Point(buf.readFloat(), buf.readFloat()));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(start);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        int count = Math.min(points.size(), MAX_POINTS);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeFloat(points.get(i).x());
            buf.writeFloat(points.get(i).y());
        }
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer player) {
                GestureTrail.extend(player, start, yaw, pitch, points);
            }
        });
    }
}
