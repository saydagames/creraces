package mc.sayda.creraces.fabric.compat;

import dev.emi.trinkets.api.TrinketsApi;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** Finds an Essence Belt in a Trinkets slot. Only load this class if Trinkets is installed. */
public class TrinketsBeltCompat {
    public static Optional<ItemStack> findBelt(Player player) {
        return TrinketsApi.getTrinketComponent(player)
                .flatMap(comp -> {
                    var equipped = comp.getEquipped(stack -> stack.getItem() == ModItems.ESSENCE_BELT.get());
                    return equipped.isEmpty() ? Optional.<ItemStack>empty() : Optional.of(equipped.get(0).getB());
                });
    }
}
