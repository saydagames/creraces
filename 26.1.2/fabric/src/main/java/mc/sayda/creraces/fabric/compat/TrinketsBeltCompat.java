package mc.sayda.creraces.fabric.compat;

import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** Finds an Essence Belt in a Trinkets slot. Only load this class if Trinkets is installed. */
public class TrinketsBeltCompat {
    public static Optional<ItemStack> findBelt(Player player) {
        return TrinketsApi.getAttachment(player).findFirst(ModItems.ESSENCE_BELT.get()).map(TrinketSlotAccess::get);
    }
}
