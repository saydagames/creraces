package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import mc.sayda.creraces.shop.ShopOfferView;
import mc.sayda.creraces.world.inventory.ShopMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** S2C: the shop's offers for this player, with price, stock and whether they can afford them. */
public class ShopOffersPacket {
    public static final ResourceLocation ID = CreRaces.id("shop_offers");

    private final int containerId;
    private final List<ShopOfferView> offers;

    public ShopOffersPacket(int containerId, List<ShopOfferView> offers) {
        this.containerId = containerId;
        this.offers = offers;
    }

    public ShopOffersPacket(FriendlyByteBuf buf) {
        this.containerId = buf.readVarInt();
        int size = buf.readVarInt();
        this.offers = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            offers.add(ShopOfferView.read(buf));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(offers.size());
        offers.forEach(offer -> offer.write(buf));
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> {
            Player player = ClientAccess.getPlayer();
            Level level = ClientAccess.getLevel();
            if (player != null && level != null && player.containerMenu instanceof ShopMenu menu
                    && menu.containerId == containerId) {
                menu.setOffers(offers, level.getGameTime());
            }
        }));
    }
}
