package mc.sayda.creraces.villager;

import mc.sayda.creraces.item.QuestScrollItem;
import mc.sayda.creraces.registry.ModVillagerProfessions;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.Comparator;

/**
 * Adds the Guild Receptionist's trades, one per tier, since the profession has no trade sets.
 * Called when a player interacts with the villager, before the trade screen opens.
 */
public final class GuildReceptionistOfferSync {
    private GuildReceptionistOfferSync() {
    }

    public static void sync(Villager villager) {
        if (!villager.getVillagerData().profession().is(ModVillagerProfessions.GUILD_RECEPTIONIST.getId())) return;

        MerchantOffers offers = villager.getOffers();
        for (int tier = 1; tier <= GuildReceptionistTrades.MAX_TIER; tier++) {
            if (!hasTierOffer(offers, tier)) offers.add(GuildReceptionistTrades.offerFor(tier));
        }
        offers.sort(Comparator.comparingInt(GuildReceptionistOfferSync::tierOf));
    }

    private static int tierOf(MerchantOffer offer) {
        ItemStack cost = offer.getBaseCostA();
        return cost.getItem() instanceof QuestScrollItem ? QuestScrollItem.getTier(cost) : Integer.MAX_VALUE;
    }

    /**
     * Trades of saved villagers have no CUSTOM_DATA, since ItemCost only saves the item, count and
     * components. getTier and getState use QUEST_GRADE for those, otherwise sync() would add all
     * trades again.
     */
    private static boolean hasTierOffer(MerchantOffers offers, int tier) {
        for (MerchantOffer offer : offers) {
            ItemStack cost = offer.getBaseCostA();
            if (cost.getItem() instanceof QuestScrollItem
                    && QuestScrollItem.getTier(cost) == tier
                    && QuestScrollItem.getState(cost) == QuestScrollItem.State.COMPLETED) {
                return true;
            }
        }
        return false;
    }
}
