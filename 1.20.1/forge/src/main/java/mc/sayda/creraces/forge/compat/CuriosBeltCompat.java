package mc.sayda.creraces.forge.compat;

import mc.sayda.creraces.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Optional;

/** Finds an Essence Belt in a Curios slot. Only load this class if Curios is installed. */
public class CuriosBeltCompat {
    public static Optional<ItemStack> findBelt(Player player) {
        return CuriosApi.getCuriosHelper()
                .findFirstCurio(player, ModItems.ESSENCE_BELT.get())
                .map(slotResult -> slotResult.stack());
    }
}
