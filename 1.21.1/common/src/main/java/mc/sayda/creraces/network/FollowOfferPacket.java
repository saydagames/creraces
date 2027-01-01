package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;
import java.util.function.Supplier;

/** S2C: asks the player to follow the one who gave them an Omamori. */
public class FollowOfferPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "follow_offer");

    private static final int NAME_MAX_LEN = 64;

    private final UUID owner;
    private final String ownerName;
    /** Whom they follow now, empty if no one. */
    private final String followingName;

    public FollowOfferPacket(UUID owner, String ownerName, String followingName) {
        this.owner = owner;
        this.ownerName = ownerName;
        this.followingName = followingName;
    }

    public FollowOfferPacket(FriendlyByteBuf buf) {
        this.owner = buf.readUUID();
        this.ownerName = buf.readUtf(NAME_MAX_LEN);
        this.followingName = buf.readUtf(NAME_MAX_LEN);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(owner);
        buf.writeUtf(ownerName, NAME_MAX_LEN);
        buf.writeUtf(followingName, NAME_MAX_LEN);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctxSupplier) {
        var ctx = ctxSupplier.get();
        ctx.queue(() -> EnvExecutor.runInEnv(Env.CLIENT,
                () -> () -> ClientAccess.openFollowOffer(owner, ownerName, followingName)));
    }
}
