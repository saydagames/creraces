package mc.sayda.creraces.villager;

import mc.sayda.creraces.registry.ModItems;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;

/**
 * Trades of the Shrine Maiden, in emeralds. She buys what charms are made of and sells shrine
 * things. Two trades a level, so vanilla picks both, and one at master like vanilla.
 */
public final class ShrineMaidenTrades {
    private ShrineMaidenTrades() {
    }

    public static final int MAX_LEVEL = 5;

    /** Copied from vanilla's trades. */
    private static final float PRICE_MULTIPLIER = 0.05f;

    public static VillagerTrades.ItemListing[] forLevel(int level) {
        return switch (level) {
            case 1 -> new VillagerTrades.ItemListing[] {
                    buy(Items.PAPER, 24, 16, 2),
                    sell(ModItems.OMAMORI.get(), 4, 1, 12, 1)
            };
            case 2 -> new VillagerTrades.ItemListing[] {
                    buy(Items.RED_DYE, 12, 16, 10),
                    sell(Items.CANDLE, 3, 1, 12, 5)
            };
            case 3 -> new VillagerTrades.ItemListing[] {
                    sell(Items.LANTERN, 1, 1, 12, 10),
                    sell(Items.SOUL_LANTERN, 1, 2, 12, 10)
            };
            case 4 -> new VillagerTrades.ItemListing[] {
                    sell(Items.BELL, 1, 24, 4, 15),
                    sell(Items.CHERRY_SAPLING, 1, 5, 8, 15)
            };
            default -> new VillagerTrades.ItemListing[] {
                    sell(ModItems.DONATION_BOX_ITEM.get(), 1, 8, 4, 30)
            };
        };
    }

    /** {@code count} of {@code item} for an emerald. */
    private static VillagerTrades.ItemListing buy(ItemLike item, int count, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD),
                maxUses, xp, PRICE_MULTIPLIER);
    }

    private static VillagerTrades.ItemListing sell(ItemLike item, int count, int emeralds, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, emeralds),
                new ItemStack(item, count), maxUses, xp, PRICE_MULTIPLIER);
    }
}
