package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.race.MirrorAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/**
 * C2S: asks to open the Mirror. Either from the race menu, or because the player has a mirror item
 * (onlyIfCarried). See MirrorAccess.request.
 */
public class RequestMirrorPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "request_mirror");

    private final boolean onlyIfCarried;

    public RequestMirrorPacket(boolean onlyIfCarried) {
        this.onlyIfCarried = onlyIfCarried;
    }

    public RequestMirrorPacket(FriendlyByteBuf buf) {
        this.onlyIfCarried = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(onlyIfCarried);
    }

    public void handle(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> {
            if (context.get().getPlayer() instanceof ServerPlayer player) {
                MirrorAccess.request(player, onlyIfCarried);
            }
        });
    }
}
