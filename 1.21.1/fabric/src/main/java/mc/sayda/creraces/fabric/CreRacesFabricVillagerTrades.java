package mc.sayda.creraces.fabric;

import mc.sayda.creraces.registry.ModVillagerProfessions;
import mc.sayda.creraces.villager.GuildReceptionistTrades;
import mc.sayda.creraces.villager.ShrineMaidenTrades;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.world.entity.npc.VillagerTrades;

/**
 * All five Guild Receptionist trades are at level 1, so she never has to level up. The Shrine
 * Maiden levels like vanilla villagers. Same as the other loader's villager trades.
 */
public final class CreRacesFabricVillagerTrades {
    private CreRacesFabricVillagerTrades() {
    }

    public static void init() {
        TradeOfferHelper.registerVillagerOffers(ModVillagerProfessions.GUILD_RECEPTIONIST.get(), 1,
                factories -> {
                    for (int tier = 1; tier <= 5; tier++) {
                        for (var listing : GuildReceptionistTrades.buildOffers(tier)) {
                            factories.add(listing::getOffer);
                        }
                    }
                });
        for (int level = 1; level <= ShrineMaidenTrades.MAX_LEVEL; level++) {
            VillagerTrades.ItemListing[] listings = ShrineMaidenTrades.forLevel(level);
            TradeOfferHelper.registerVillagerOffers(ModVillagerProfessions.SHRINE_MAIDEN.get(), level,
                    factories -> {
                        for (var listing : listings) {
                            factories.add(listing::getOffer);
                        }
                    });
        }
    }
}
