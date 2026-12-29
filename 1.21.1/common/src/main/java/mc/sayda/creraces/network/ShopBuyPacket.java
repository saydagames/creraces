package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.world.inventory.ShopMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** C2S: buys the offer at {@code index} of the open shop. */
public class ShopBuyPacket {
    public static final ResourceLocation ID = CreRaces.id("shop_buy");

    private final int containerId;
    private final int index;

    public ShopBuyPacket(int containerId, int index) {
        this.containerId = containerId;
        this.index = index;
    }

    public ShopBuyPacket(FriendlyByteBuf buf) {
        this.containerId = buf.readVarInt();
        this.index = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(index);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer player && player.containerMenu instanceof ShopMenu menu
                    && menu.containerId == containerId && menu.stillValid(player)) {
                menu.buy(index);
            }
        });
    }
}
