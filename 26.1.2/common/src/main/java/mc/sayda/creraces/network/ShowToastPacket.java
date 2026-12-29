package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/** S2C: shows a creraces:message toast. */
public class ShowToastPacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CreRaces.MODID, "show_toast");

    private final Component title;
    private final Component description;
    private final Identifier icon;
    private final int duration;

    public ShowToastPacket(Component title, Component description, Identifier icon, int duration) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.duration = duration;
    }

    public ShowToastPacket(FriendlyByteBuf buf) {
        this.title = ComponentSerialization.TRUSTED_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
        this.description = ComponentSerialization.TRUSTED_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
        this.icon = buf.readIdentifier();
        this.duration = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, title);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, description);
        buf.writeIdentifier(icon);
        buf.writeVarInt(duration);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT,
                () -> () -> ClientAccess.showToast(title, description, icon, duration)));
    }
}
