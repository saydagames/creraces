package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** S2C: all item powers as JSON, in parts (see JsonDefinitions). */
public class SyncItemPowersPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "sync_item_powers");

    private final JsonDefinitions.Part part;

    /** {@link #parts} is what gets sent. */
    public SyncItemPowersPacket(Map<ResourceLocation, String> definitions) {
        this.part = new JsonDefinitions.Part(definitions, true, true);
    }

    private SyncItemPowersPacket(JsonDefinitions.Part part) {
        this.part = part;
    }

    public SyncItemPowersPacket(FriendlyByteBuf buf) {
        this.part = JsonDefinitions.Part.read(buf);
    }

    public void encode(FriendlyByteBuf buf) {
        this.part.write(buf);
    }

    List<SyncItemPowersPacket> parts() {
        return JsonDefinitions.split(this.part.definitions()).stream().map(SyncItemPowersPacket::new).toList();
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        var context = contextSupplier.get();
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientAccess.handleItemPowerSync(
                this.part.definitions(), this.part.first(), this.part.last())));
    }
}
