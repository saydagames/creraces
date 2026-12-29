package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** S2C: plays the item animation of totems. */
public class ShowItemAnimationPacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CreRaces.MODID, "show_item_animation");

    private final Identifier itemId;

    public ShowItemAnimationPacket(Identifier itemId) {
        this.itemId = itemId;
    }

    public ShowItemAnimationPacket(FriendlyByteBuf buf) {
        this.itemId = buf.readIdentifier();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeIdentifier(this.itemId);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        var context = contextSupplier.get();
        context.queue(() -> {
            EnvExecutor.runInEnv(Env.CLIENT, () -> () -> {
                if (ClientAccess.getLevel() != null) {
                    ClientAccess.displayItemActivation(new ItemStack(BuiltInRegistries.ITEM.getValue(this.itemId)));
                }
            });
        });
    }
}
