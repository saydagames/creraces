package mc.sayda.creraces.shop;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ActionRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Visible offers, haggling, stock and buying. {@code shopPos} is the Shop block, or null if an
 * action opened it. Conditions get it as the interacted block.
 */
@SuppressWarnings("null")
public final class ShopTrade {

    public enum Outcome {
        BOUGHT, UNAVAILABLE, SOLD_OUT, TOO_EXPENSIVE
    }

    private ShopTrade() {
    }

    public static boolean isShown(Shop.Offer offer, Player player, @Nullable BlockPos shopPos) {
        return offer.condition() == null || offer.condition().evaluate(player, null, null, shopPos);
    }

    /** Rules of the shop and the offer that apply to the player. */
    public static List<Shop.Haggle> haggles(Shop shop, Shop.Offer offer, Player player, @Nullable BlockPos shopPos) {
        List<Shop.Haggle> applying = new ArrayList<>();
        for (List<Shop.Haggle> rules : List.of(shop.haggles(), offer.haggles())) {
            for (Shop.Haggle haggle : rules) {
                if (haggle.condition().evaluate(player, null, null, shopPos)) {
                    applying.add(haggle);
                }
            }
        }
        return applying;
    }

    /** At most 100, negative if it costs more. */
    public static int percentOff(Shop shop, Shop.Offer offer, Player player, @Nullable BlockPos shopPos) {
        int percent = 0;
        for (Shop.Haggle haggle : haggles(shop, offer, player, shopPos)) {
            percent += haggle.percent();
        }
        return Math.min(100, percent);
    }

    /** Rounded up. */
    public static int haggled(int price, int percentOff) {
        return (int) Math.ceil(price * (100L - percentOff) / 100.0);
    }

    /** How many the player can still buy, -1 without a limit. */
    public static int stockLeft(Shop shop, Shop.Offer offer, ServerPlayer player) {
        Shop.Stock stock = offer.stock();
        if (stock == null) {
            return -1;
        }
        int sold = ShopLedger.get(player.level().getServer()).sold(ShopLedger.key(shop, offer, stock, player.getUUID()),
                stock, now(player));
        return Math.max(0, stock.count() - sold);
    }

    public static boolean canAfford(Player player, Shop.Offer offer, int percentOff) {
        int coins = haggled(offer.coins(), percentOff);
        if (coins > 0 && DataUtils.getVariables(player).map(IPlayerVariables::getCoins).orElse(0.0) < coins) {
            return false;
        }
        // Pay with copies first, since two costs can use the same item
        List<ItemStack> purse = copyCarried(player);
        for (Shop.Cost cost : offer.items()) {
            int left = haggled(cost.count(), percentOff);
            for (ItemStack stack : purse) {
                if (left > 0 && cost.filter().matches(stack, player)) {
                    int paid = Math.min(left, stack.getCount());
                    stack.shrink(paid);
                    left -= paid;
                }
            }
            if (left > 0) {
                return false;
            }
        }
        return true;
    }

    /** Copies of all stacks that can pay, in the order they are used. */
    private static List<ItemStack> copyCarried(Player player) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            stacks.add(player.getInventory().getItem(slot).copy());
        }
        stacks.add(player.containerMenu.getCarried().copy());
        for (int slot = 0; slot < player.inventoryMenu.getCraftSlots().getContainerSize(); slot++) {
            stacks.add(player.inventoryMenu.getCraftSlots().getItem(slot).copy());
        }
        return stacks;
    }

    /** How many matching items the player has. */
    public static int held(Player player, Shop.Cost cost) {
        return player.getInventory().clearOrCountMatchingItems(stack -> cost.filter().matches(stack, player), 0,
                player.inventoryMenu.getCraftSlots());
    }

    /** Takes the price, gives the result, runs the actions and counts the sale. */
    public static Outcome buy(ServerPlayer player, Shop shop, int index, @Nullable BlockPos shopPos) {
        if (index < 0 || index >= shop.offers().size()) {
            return Outcome.UNAVAILABLE;
        }
        Shop.Offer offer = shop.offers().get(index);
        if (!isShown(offer, player, shopPos)) {
            return Outcome.UNAVAILABLE;
        }
        if (stockLeft(shop, offer, player) == 0) {
            return Outcome.SOLD_OUT;
        }
        int percentOff = percentOff(shop, offer, player, shopPos);
        if (!canAfford(player, offer, percentOff)) {
            return Outcome.TOO_EXPENSIVE;
        }

        int coins = haggled(offer.coins(), percentOff);
        if (coins > 0) {
            DataUtils.getVariables(player).ifPresent(vars -> {
                vars.setCoins(vars.getCoins() - coins);
                vars.sync(player);
            });
        }
        for (Shop.Cost cost : offer.items()) {
            player.getInventory().clearOrCountMatchingItems(stack -> cost.filter().matches(stack, player),
                    haggled(cost.count(), percentOff), player.inventoryMenu.getCraftSlots());
        }

        if (offer.result() != null) {
            player.getInventory().placeItemBackInInventory(offer.result().create(player));
        }
        ActionRegistry.runAll(offer.actions(), player, null, null, shopPos);
        if (offer.stock() != null) {
            String key = ShopLedger.key(shop, offer, offer.stock(), player.getUUID());
            ShopLedger.get(player.level().getServer()).recordSale(key, now(player));
        }
        return Outcome.BOUGHT;
    }

    /** All offers the player can see. */
    public static List<ShopOfferView> views(ServerPlayer player, Shop shop, @Nullable BlockPos shopPos) {
        List<ShopOfferView> views = new ArrayList<>();
        for (int index = 0; index < shop.offers().size(); index++) {
            Shop.Offer offer = shop.offers().get(index);
            if (isShown(offer, player, shopPos)) {
                views.add(view(player, shop, offer, index, shopPos));
            }
        }
        return views;
    }

    private static ShopOfferView view(ServerPlayer player, Shop shop, Shop.Offer offer, int index,
            @Nullable BlockPos shopPos) {
        List<Shop.Haggle> haggles = haggles(shop, offer, player, shopPos);
        int percentOff = percentOff(shop, offer, player, shopPos);
        List<Component> reasons = new ArrayList<>();
        for (Shop.Haggle haggle : haggles) {
            if (haggle.reason() != null) {
                reasons.add(haggle.reason());
            }
        }

        List<ShopOfferView.CostView> costs = new ArrayList<>();
        for (Shop.Cost cost : offer.items()) {
            int count = haggled(cost.count(), percentOff);
            if (count > 0) {
                costs.add(new ShopOfferView.CostView(cost.displays(), count, held(player, cost) >= count));
            }
        }

        ItemStack icon = offer.icon().create(player);
        Shop.Stock stock = offer.stock();
        long restockIn = stock == null ? -1 : ShopLedger.get(player.level().getServer())
                .restockIn(ShopLedger.key(shop, offer, stock, player.getUUID()), stock, now(player));
        return new ShopOfferView(index, icon, offer.name() != null ? offer.name() : icon.getHoverName(),
                offer.description(), haggled(offer.coins(), percentOff), offer.coins(), costs,
                stockLeft(shop, offer, player), stock == null ? -1 : stock.count(), restockIn, percentOff, reasons,
                canAfford(player, offer, percentOff));
    }

    private static long now(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }
}
