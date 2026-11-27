package mc.sayda.creraces.network;

import com.google.common.collect.MapMaker;
import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.IncidentResolver;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.function.Supplier;

/**
 * C2S: the client asks for its initial data sync once it is ready for it. Syncing from
 * PLAYER_JOIN alone races the client's setup on dedicated servers.
 */
public class RequestSyncPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "request_sync");

    private static final int MIN_TICKS_BETWEEN = 100;
    /** The server tick of each player's last request. A client asks once per join, and a rejoin is a new player object. */
    private static final Map<ServerPlayer, Integer> LAST_REQUEST = new MapMaker().weakKeys().makeMap();

    public RequestSyncPacket() {
    }

    public RequestSyncPacket(FriendlyByteBuf buf) {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        var context = contextSupplier.get();
        context.queue(() -> {
            if (!(context.getPlayer() instanceof ServerPlayer sp)) {
                return;
            }
            // The reply is every race, ability and quest, so a client that keeps asking is ignored.
            int now = sp.server.getTickCount();
            Integer last = LAST_REQUEST.put(sp, now);
            if (last == null || now - last >= MIN_TICKS_BETWEEN) {
                IncidentResolver.onClientRequestedSync(sp);
            }
        });
    }
}
