package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.item.ChalkItem;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** C2S: a chalk line, starting at (x, floor, z) with offsets for its points, and the ritual being traced, if any. */
public class ChalkStrokePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "chalk_stroke");

    private final double x;
    private final double floor;
    private final double z;
    private final List<Spell.Point> points;
    @Nullable
    private final UUID guide;

    public ChalkStrokePacket(double x, double floor, double z, List<Spell.Point> points, @Nullable UUID guide) {
        this.x = x;
        this.floor = floor;
        this.z = z;
        this.points = points;
        this.guide = guide;
    }

    public ChalkStrokePacket(FriendlyByteBuf buf) {
        this.x = buf.readDouble();
        this.floor = buf.readDouble();
        this.z = buf.readDouble();
        int count = Math.min(buf.readVarInt(), ChalkStrokeEntity.MAX_POINTS);
        this.points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(new Spell.Point(buf.readFloat(), buf.readFloat()));
        }
        this.guide = buf.readBoolean() ? buf.readUUID() : null;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeDouble(x);
        buf.writeDouble(floor);
        buf.writeDouble(z);
        int count = Math.min(points.size(), ChalkStrokeEntity.MAX_POINTS);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeFloat(points.get(i).x());
            buf.writeFloat(points.get(i).y());
        }
        buf.writeBoolean(guide != null);
        if (guide != null) {
            buf.writeUUID(guide);
        }
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer player) {
                ChalkItem.drawLine(player, x, floor, z, points, guide);
            }
        });
    }
}
