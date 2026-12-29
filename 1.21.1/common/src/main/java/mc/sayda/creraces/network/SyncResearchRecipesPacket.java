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

/** S2C: all research recipes, for written scrolls and JEI, in parts (see JsonDefinitions). */
public class SyncResearchRecipesPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID,
            "sync_research_recipes");

    private final JsonDefinitions.Part part;

    /** {@link #parts} is what gets sent. */
    public SyncResearchRecipesPacket(Map<ResourceLocation, String> definitions) {
        this.part = new JsonDefinitions.Part(definitions, true, true);
    }

    private SyncResearchRecipesPacket(JsonDefinitions.Part part) {
        this.part = part;
    }

    public SyncResearchRecipesPacket(FriendlyByteBuf buf) {
        this.part = JsonDefinitions.Part.read(buf);
    }

    public void encode(FriendlyByteBuf buf) {
        this.part.write(buf);
    }

    List<SyncResearchRecipesPacket> parts() {
        return JsonDefinitions.split(this.part.definitions()).stream().map(SyncResearchRecipesPacket::new).toList();
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        var context = contextSupplier.get();
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientAccess.handleResearchRecipeSync(
                this.part.definitions(), this.part.first(), this.part.last())));
    }
}
