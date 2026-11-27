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

/** S2C: every ability definition, as JSON, so the client can mirror the server's AbilityRegistry. Sent in parts, see JsonDefinitions. */
public class SyncAbilitiesPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "sync_abilities");

    private final JsonDefinitions.Part part;

    /** Every definition, as the server holds them; {@link #parts} is what goes on the wire. */
    public SyncAbilitiesPacket(Map<ResourceLocation, String> definitions) {
        this.part = new JsonDefinitions.Part(definitions, true, true);
    }

    private SyncAbilitiesPacket(JsonDefinitions.Part part) {
        this.part = part;
    }

    public SyncAbilitiesPacket(FriendlyByteBuf buf) {
        this.part = JsonDefinitions.Part.read(buf);
    }

    public void encode(FriendlyByteBuf buf) {
        this.part.write(buf);
    }

    List<SyncAbilitiesPacket> parts() {
        return JsonDefinitions.split(this.part.definitions()).stream().map(SyncAbilitiesPacket::new).toList();
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        var context = contextSupplier.get();
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientAccess.handleAbilitySync(
                this.part.definitions(), this.part.first(), this.part.last())));
    }
}
