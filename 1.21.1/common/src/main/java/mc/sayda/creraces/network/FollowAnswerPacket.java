package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.faith.Followers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.function.Supplier;

/** C2S: the answer to a FollowOfferPacket. */
public class FollowAnswerPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "follow_answer");

    private final UUID owner;
    private final boolean accepted;

    public FollowAnswerPacket(UUID owner, boolean accepted) {
        this.owner = owner;
        this.accepted = accepted;
    }

    public FollowAnswerPacket(FriendlyByteBuf buf) {
        this.owner = buf.readUUID();
        this.accepted = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(owner);
        buf.writeBoolean(accepted);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                Followers.answer(player, owner, accepted);
            }
        });
    }
}
