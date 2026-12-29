package mc.sayda.creraces.villager;

import mc.sayda.creraces.item.QuestScrollItem;
import mc.sayda.creraces.registry.ModVillagerProfessions;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.Comparator;

/**
 * Makes sure a Guild Receptionist has all five trades. Vanilla only picks two per level
 * (Villager.TRADES_PER_LEVEL) of the ones from CreRacesNeoForgeVillagerTrades and
 * CreRacesFabricVillagerTrades, so sync() adds the others and sorts them. Called when a player
 * interacts with the villager, before the trade screen opens.
 */
public final class GuildReceptionistOfferSync {
    private GuildReceptionistOfferSync() {
    }

    public static void sync(Villager villager) {
        if (villager.getVillagerData().getProfession() != ModVillagerProfessions.GUILD_RECEPTIONIST.get()) return;

        MerchantOffers offers = villager.getOffers();
        for (int tier = 1; tier <= GuildReceptionistTrades.MAX_TIER; tier++) {
            if (hasTierOffer(offers, tier)) continue;
            for (var listing : GuildReceptionistTrades.buildOffers(tier)) {
                MerchantOffer offer = listing.getOffer(villager, villager.getRandom());
                if (offer != null) offers.add(offer);
            }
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
