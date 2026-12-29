package mc.sayda.creraces.shop;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** An offer as shown to a player, with haggled prices. {@code index} is its place in the shop, for buying it. */
@SuppressWarnings("null")
public record ShopOfferView(int index, ItemStack icon, Component name, @Nullable Component description, int coins,
        int baseCoins, List<CostView> costs, int stockLeft, int stockMax, long restockIn, int percentOff,
        List<Component> reasons, boolean affordable) {

    /** Items for a price, cycled if it's a tag, and whether the player has enough. */
    public record CostView(List<ItemStack> displays, int count, boolean enough) {
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(index);
        ShopWire.writeStack(buf, icon);
        ShopWire.writeText(buf, name);
        buf.writeBoolean(description != null);
        if (description != null) {
            ShopWire.writeText(buf, description);
        }
        buf.writeVarInt(coins);
        buf.writeVarInt(baseCoins);
        buf.writeVarInt(costs.size());
        for (CostView cost : costs) {
            buf.writeVarInt(cost.displays().size());
            cost.displays().forEach(stack -> ShopWire.writeStack(buf, stack));
            buf.writeVarInt(cost.count());
            buf.writeBoolean(cost.enough());
        }
        buf.writeInt(stockLeft);
        buf.writeInt(stockMax);
        buf.writeLong(restockIn);
        buf.writeInt(percentOff);
        buf.writeVarInt(reasons.size());
        reasons.forEach(reason -> ShopWire.writeText(buf, reason));
        buf.writeBoolean(affordable);
    }

    public static ShopOfferView read(FriendlyByteBuf buf) {
        int index = buf.readVarInt();
        ItemStack icon = ShopWire.readStack(buf);
        Component name = ShopWire.readText(buf);
        Component description = buf.readBoolean() ? ShopWire.readText(buf) : null;
        int coins = buf.readVarInt();
        int baseCoins = buf.readVarInt();
        int costCount = buf.readVarInt();
        List<CostView> costs = new ArrayList<>(costCount);
        for (int i = 0; i < costCount; i++) {
            int displayCount = buf.readVarInt();
            List<ItemStack> displays = new ArrayList<>(displayCount);
            for (int j = 0; j < displayCount; j++) {
                displays.add(ShopWire.readStack(buf));
            }
            costs.add(new CostView(displays, buf.readVarInt(), buf.readBoolean()));
        }
        int stockLeft = buf.readInt();
        int stockMax = buf.readInt();
        long restockIn = buf.readLong();
        int percentOff = buf.readInt();
        int reasonCount = buf.readVarInt();
        List<Component> reasons = new ArrayList<>(reasonCount);
        for (int i = 0; i < reasonCount; i++) {
            reasons.add(ShopWire.readText(buf));
        }
        return new ShopOfferView(index, icon, name, description, coins, baseCoins, costs, stockLeft, stockMax,
                restockIn, percentOff, reasons, buf.readBoolean());
    }
}
