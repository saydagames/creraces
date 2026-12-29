package mc.sayda.creraces.shop;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Reads and writes items and text of offers. */
@SuppressWarnings("null")
public final class ShopWire {
    private ShopWire() {
    }

    public static void writeStack(FriendlyByteBuf buf, ItemStack stack) {
        buf.writeItem(stack);
    }

    public static ItemStack readStack(FriendlyByteBuf buf) {
        return buf.readItem();
    }

    public static void writeText(FriendlyByteBuf buf, Component text) {
        buf.writeComponent(text);
    }

    public static Component readText(FriendlyByteBuf buf) {
        return buf.readComponent();
    }
}
