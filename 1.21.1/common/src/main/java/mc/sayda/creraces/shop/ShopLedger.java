package mc.sayda.creraces.shop;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sold amounts of offers with stock, saved with the overworld. Starts with the first sale and
 * resets after the restock time.
 */
@SuppressWarnings("null")
public final class ShopLedger extends SavedData {
    private static final String DATA_ID = "creraces_shops";

    private final Map<String, Sales> sales = new HashMap<>();

    private static final class Sales {
        int sold;
        long since;
    }

    public static ShopLedger get(MinecraftServer server) {
        // No datafixer
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ShopLedger::new, ShopLedger::load, null), DATA_ID);
    }

    /** One key per offer if the stock is shared, otherwise one per buyer too. */
    public static String key(Shop shop, Shop.Offer offer, Shop.Stock stock, UUID buyer) {
        return shop.id() + "/" + offer.key() + (stock.shared() ? "" : "/" + buyer);
    }

    /** Restocks first if it's time. */
    public int sold(String key, Shop.Stock stock, long now) {
        Sales entry = sales.get(key);
        if (entry == null) {
            return 0;
        }
        if (stock.restockTicks() > 0 && now - entry.since >= stock.restockTicks()) {
            sales.remove(key);
            setDirty();
            return 0;
        }
        return entry.sold;
    }

    /** Ticks until the restock, -1 if nothing was sold or it never restocks. */
    public long restockIn(String key, Shop.Stock stock, long now) {
        Sales entry = sales.get(key);
        if (entry == null || stock.restockTicks() <= 0) {
            return -1;
        }
        return Math.max(0, entry.since + stock.restockTicks() - now);
    }

    public void recordSale(String key, long now) {
        Sales entry = sales.computeIfAbsent(key, unused -> {
            Sales fresh = new Sales();
            fresh.since = now;
            return fresh;
        });
        entry.sold++;
        setDirty();
    }

    private static ShopLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        ShopLedger ledger = new ShopLedger();
        CompoundTag salesTag = tag.getCompound("sales");
        for (String key : salesTag.getAllKeys()) {
            CompoundTag entryTag = salesTag.getCompound(key);
            Sales entry = new Sales();
            entry.sold = entryTag.getInt("sold");
            entry.since = entryTag.getLong("since");
            ledger.sales.put(key, entry);
        }
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag salesTag = new CompoundTag();
        sales.forEach((key, entry) -> {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putInt("sold", entry.sold);
            entryTag.putLong("since", entry.since);
            salesTag.put(key, entryTag);
        });
        tag.put("sales", salesTag);
        return tag;
    }
}
