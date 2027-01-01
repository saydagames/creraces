package mc.sayda.creraces.registry;

import com.google.common.collect.ImmutableSet;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.TradeSet;

public class ModVillagerProfessions {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(CreRaces.MODID,
            Registries.VILLAGER_PROFESSION);

    public static final RegistrySupplier<VillagerProfession> GUILD_RECEPTIONIST = PROFESSIONS.register(
            "guild_receptionist",
            // No trade sets, GuildReceptionistOfferSync adds the trades
            () -> new VillagerProfession(Component.translatable("entity.minecraft.villager.guild_receptionist"),
                    holder -> holder.is(ModPoiTypes.GUILD_RECEPTIONIST.getId()),
                    holder -> holder.is(ModPoiTypes.GUILD_RECEPTIONIST.getId()),
                    ImmutableSet.of(), ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_CARTOGRAPHER, Int2ObjectMaps.emptyMap()));

    // Never looks for a job site of its own, donation boxes hire their believers. Trades are in
    // data/creraces/trade_set/shrine_maiden
    public static final RegistrySupplier<VillagerProfession> SHRINE_MAIDEN = PROFESSIONS.register(
            "shrine_maiden",
            () -> new VillagerProfession(Component.translatable("entity.minecraft.villager.shrine_maiden"),
                    holder -> holder.is(ModPoiTypes.SHRINE_MAIDEN.getId()),
                    holder -> false,
                    ImmutableSet.of(), ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_CLERIC, shrineMaidenTrades()));

    private static Int2ObjectMap<ResourceKey<TradeSet>> shrineMaidenTrades() {
        Int2ObjectMap<ResourceKey<TradeSet>> trades = new Int2ObjectOpenHashMap<>();
        for (int level = 1; level <= 5; level++) {
            trades.put(level, ResourceKey.create(Registries.TRADE_SET, CreRaces.id("shrine_maiden/level_" + level)));
        }
        return trades;
    }

    public static void register() {
        PROFESSIONS.register();
    }
}
