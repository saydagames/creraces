package mc.sayda.creraces.forge;

import mc.sayda.creraces.registry.ModVillagerProfessions;
import mc.sayda.creraces.villager.GuildReceptionistTrades;
import mc.sayda.creraces.villager.ShrineMaidenTrades;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;

import java.util.List;

/**
 * All five Guild Receptionist trades are at level 1, so she never has to level up. Vanilla only
 * picks two of them, GuildReceptionistOfferSync adds the rest. The Shrine Maiden levels like
 * vanilla villagers.
 */
public final class CreRacesForgeVillagerTrades {
    private CreRacesForgeVillagerTrades() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(CreRacesForgeVillagerTrades::onVillagerTrades);
    }

    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == ModVillagerProfessions.SHRINE_MAIDEN.get()) {
            for (int level = 1; level <= ShrineMaidenTrades.MAX_LEVEL; level++) {
                event.getTrades().get(level).addAll(List.of(ShrineMaidenTrades.forLevel(level)));
            }
            return;
        }
        if (event.getType() != ModVillagerProfessions.GUILD_RECEPTIONIST.get()) return;

        var offers = event.getTrades().get(1);
        for (int tier = 1; tier <= 5; tier++) {
            for (var listing : GuildReceptionistTrades.buildOffers(tier)) {
                offers.add(listing);
            }
        }
    }
}
