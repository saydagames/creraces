package mc.sayda.creraces.engine;

import mc.sayda.creraces.engine.traits.AddonTrait;
import mc.sayda.creraces.engine.traits.TintTrait;
import mc.sayda.creraces.race.CosmeticIncidents;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IAddons;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Colours for addons from the creraces:tint and creraces:addon traits. Tint traits go first, then
 * the addon trait that shows it, both in file order. "addon:<id>" uses the colour of another addon.
 */
public final class AddonTints {
    private static final String ADDON_SOURCE = "addon:";
    /** Stops tints that refer to each other. */
    private static final int MAX_DEPTH = 8;
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private AddonTints() {
    }

    /** Null if no trait colours it. */
    @Nullable
    public static Integer tintOf(Player player, String addonId) {
        List<TraitRegistry.RaceTrait> traits = TraitDispatch.forPlayer(player);
        for (TraitRegistry.RaceTrait trait : traits) {
            if (trait instanceof TintTrait tint && tint.getAddonIds().contains(addonId) && tint.holds(player)) {
                return CosmeticIncidents.tintFor(player, tint.getTint());
            }
        }
        for (TraitRegistry.RaceTrait trait : traits) {
            if (trait instanceof AddonTrait addon && addon.getTint() != null && addon.getAddonIds().contains(addonId)
                    && addon.holds(player)) {
                return CosmeticIncidents.tintFor(player, addon.getTint());
            }
        }
        return null;
    }

    /** All addon colours from the player's traits. Bodies use this with their own states. */
    public static Map<String, Integer> all(Player player) {
        Map<String, Integer> tints = new HashMap<>();
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            List<String> ids = trait instanceof TintTrait tint ? tint.getAddonIds()
                    : trait instanceof AddonTrait addon && addon.getTint() != null ? addon.getAddonIds()
                    : List.of();
            for (String id : ids) {
                if (!tints.containsKey(id)) {
                    Integer colour = tintOf(player, id);
                    if (colour != null) {
                        tints.put(id, colour);
                    }
                }
            }
        }
        return tints;
    }

    /** Whether a tint is "addon:<id>". */
    public static boolean readsAddon(String source) {
        return source.startsWith(ADDON_SOURCE);
    }

    /** The other addon's tint, or its stored colour. */
    public static int ofAddonSource(Player player, String source) {
        String addonId = source.substring(ADDON_SOURCE.length());
        int depth = DEPTH.get();
        if (depth < MAX_DEPTH) {
            DEPTH.set(depth + 1);
            try {
                Integer colour = tintOf(player, addonId);
                if (colour != null) {
                    return colour;
                }
            } finally {
                DEPTH.set(depth);
            }
        }
        IAddons addons = DataUtils.getAddonsData(player);
        return addons != null ? addons.getAddonTint(addonId) : 0xFFFFFF;
    }
}
