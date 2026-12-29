package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.Possession;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** S2C: a possession started or ended. */
public class SyncPossessionPacket {
    public static final ResourceLocation ID = CreRaces.id("sync_possession");

    private final int spiritId;
    private final int hostId;
    private final boolean active;

    public SyncPossessionPacket(int spiritId, int hostId, boolean active) {
        this.spiritId = spiritId;
        this.hostId = hostId;
        this.active = active;
    }

    public SyncPossessionPacket(FriendlyByteBuf buf) {
        this.spiritId = buf.readVarInt();
        this.hostId = buf.readVarInt();
        this.active = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(spiritId);
        buf.writeVarInt(hostId);
        buf.writeBoolean(active);
    }

    public void handle(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> Possession.receiveSync(spiritId, hostId, active));
    }
}
