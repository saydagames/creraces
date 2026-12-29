package mc.sayda.creraces.power;

import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All loaded item powers, also synced to clients. */
public final class ItemPowerRegistry {
    /** The traits and HUD bars of a power. */
    public record ItemPower(ResourceLocation id, Component name, Component description, List<RaceTrait> traits,
            List<OverlayBar> overlayBars) {
    }

    private static volatile Map<ResourceLocation, ItemPower> powers = Map.of();
    private static volatile List<RaceTrait> traits = List.of();

    private ItemPowerRegistry() {
    }

    public static void replaceAll(Collection<ItemPower> loaded) {
        Map<ResourceLocation, ItemPower> byId = new HashMap<>();
        List<RaceTrait> all = new ArrayList<>();
        for (ItemPower power : loaded) {
            byId.put(power.id(), power);
            all.addAll(power.traits());
        }
        powers = Map.copyOf(byId);
        traits = List.copyOf(all);
    }

    @Nullable
    public static ItemPower get(ResourceLocation id) {
        return powers.get(id);
    }

    public static Collection<ItemPower> all() {
        return powers.values();
    }

    /** The traits of all item powers. */
    public static List<RaceTrait> traits() {
        return traits;
    }
}
