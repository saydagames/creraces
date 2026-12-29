package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.Possession;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** C2S: a possessed player tried to break free, and whether they hit the zone. */
public class StruggleAttemptPacket {
    public static final ResourceLocation ID = CreRaces.id("struggle_attempt");

    private final boolean hit;

    public StruggleAttemptPacket(boolean hit) {
        this.hit = hit;
    }

    public StruggleAttemptPacket(FriendlyByteBuf buf) {
        this.hit = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(hit);
    }

    public void handle(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> {
            if (context.get().getPlayer() instanceof ServerPlayer victim) {
                Possession.receiveStruggle(victim, hit);
            }
        });
    }
}
