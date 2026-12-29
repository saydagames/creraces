package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.screen.DynamicMirrorScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * S2C: opens the mirror screen, with whether colours are locked by the server's config and whether
 * it is forced (see MirrorAccess).
 */
public class OpenMirrorScreenPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID,
            "open_mirror_screen");

    private final boolean colorsLocked;
    private final boolean forced;

    public OpenMirrorScreenPacket(boolean colorsLocked, boolean forced) {
        this.colorsLocked = colorsLocked;
        this.forced = forced;
    }

    public OpenMirrorScreenPacket(FriendlyByteBuf buf) {
        this.colorsLocked = buf.readBoolean();
        this.forced = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(colorsLocked);
        buf.writeBoolean(forced);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () ->
                DynamicMirrorScreen.open(colorsLocked, forced)));
    }
}
