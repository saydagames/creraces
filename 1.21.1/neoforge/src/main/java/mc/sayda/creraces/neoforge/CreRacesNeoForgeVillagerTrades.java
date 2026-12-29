package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.registry.ModVillagerProfessions;
import mc.sayda.creraces.villager.GuildReceptionistTrades;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/**
 * All five trades are at level 1, so the Guild Receptionist never has to level up. Vanilla only
 * picks two of them, GuildReceptionistOfferSync adds the rest.
 */
public final class CreRacesNeoForgeVillagerTrades {
    private CreRacesNeoForgeVillagerTrades() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CreRacesNeoForgeVillagerTrades::onVillagerTrades);
    }

    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != ModVillagerProfessions.GUILD_RECEPTIONIST.get()) return;

        var offers = event.getTrades().get(1);
        for (int tier = 1; tier <= 5; tier++) {
            for (var listing : GuildReceptionistTrades.buildOffers(tier)) {
                offers.add(listing);
            }
        }
    }
}
