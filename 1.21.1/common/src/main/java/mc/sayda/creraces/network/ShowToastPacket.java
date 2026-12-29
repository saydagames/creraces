package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** S2C: shows a creraces:message toast. Texts are sent as JSON to keep styles and translations. */
public class ShowToastPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "show_toast");

    private final String title;
    private final String description;
    private final ResourceLocation icon;
    private final int duration;

    public ShowToastPacket(String title, String description, ResourceLocation icon, int duration) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.duration = duration;
    }

    public ShowToastPacket(FriendlyByteBuf buf) {
        this.title = buf.readUtf();
        this.description = buf.readUtf();
        this.icon = buf.readResourceLocation();
        this.duration = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(title);
        buf.writeUtf(description);
        buf.writeResourceLocation(icon);
        buf.writeVarInt(duration);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT,
                () -> () -> ClientAccess.showToast(title, description, icon, duration)));
    }
}
