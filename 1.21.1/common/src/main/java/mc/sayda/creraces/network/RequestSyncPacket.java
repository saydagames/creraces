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
 * C2S: asks for the first sync. On dedicated servers one sent from PLAYER_JOIN can arrive before
 * the client is ready.
 */
public class RequestSyncPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "request_sync");

    private static final int MIN_TICKS_BETWEEN = 100;
    /** Tick of each player's last request. Rejoining creates a new player, so that isn't limited. */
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
            // Limited, since the reply has every JSON definition
            int now = sp.server.getTickCount();
            Integer last = LAST_REQUEST.put(sp, now);
            if (last == null || now - last >= MIN_TICKS_BETWEEN) {
                IncidentResolver.onClientRequestedSync(sp);
            }
        });
    }
}
