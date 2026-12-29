package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.AddonTints;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.race.CosmeticIncidents;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IAddons;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows Twilight Lib cosmetics on the player. Applied by CosmeticIncidents, and updated every tick
 * if there is a condition. When several traits use the same addon, the first one that holds decides
 * its tint, though a creraces:tint trait overrides it.
 */
public class AddonTrait implements TraitRegistry.RaceTrait {
    private static final int CONDITION_CHECK_INTERVAL = 5;

    private final List<String> addonIds;
    /** "#RRGGBB" or a {customization}. */
    @Nullable
    private final String tint;
    @Nullable
    private final Condition condition;

    public AddonTrait(List<String> addonIds, @Nullable String tint, @Nullable Condition condition) {
        this.addonIds = List.copyOf(addonIds);
        this.tint = tint;
        this.condition = condition;
    }

    public boolean isEnabled() {
        return CreRacesConfig.RACE_ADDONS_ENABLED.get();
    }

    @Override
    public void tick(Player player) {
        if (condition == null || !isEnabled()) return;
        if (player.level().isClientSide()) return;
        if (player.tickCount % CONDITION_CHECK_INTERVAL != 0) return;

        IAddons addons = DataUtils.getAddonsData(player);
        if (addons == null) return;

        boolean changed = false;
        for (String addonId : addonIds) {
            changed |= update(player, addons, addonId);
        }
        if (changed) {
            CosmeticIncidents.syncAddons(player);
        }
    }

    /** Returns true if anything changed. */
    private boolean update(Player player, IAddons addons, String addonId) {
        // The same for every trait with this addon, so they don't undo each other
        AddonTrait shown = firstShown(player, addonId);
        boolean activeChanges = (shown != null) != addons.getActiveAddons().contains(addonId);
        Integer wantedTint = shown != null ? AddonTints.tintOf(player, addonId) : null;
        boolean tintChanges = wantedTint != null && addons.getAddonTint(addonId) != wantedTint;

        if (activeChanges) {
            CosmeticIncidents.setAddonActiveRobust(addons, addonId, shown != null, false);
            if (shown != null) {
                CosmeticIncidents.rememberRacialAddon(player, addonId);
            }
        }
        if (tintChanges) {
            addons.setAddonTint(addonId, wantedTint);
        }
        return activeChanges || tintChanges;
    }

    /** The first trait for this addon that holds, or null. */
    @Nullable
    private static AddonTrait firstShown(Player player, String addonId) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof AddonTrait other && other.addonIds.contains(addonId) && other.holds(player)) {
                return other;
            }
        }
        return null;
    }

    public boolean holds(Player player) {
        return isEnabled() && (condition == null || condition.evaluate(player, null, null, null));
    }

    public List<String> getAddonIds() {
        return addonIds;
    }

    @Nullable
    public String getTint() {
        return tint;
    }

    @Nullable
    public Condition getCondition() {
        return condition;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("addon"), json -> {
            String tint = GsonHelper.getNullableString(json, "tint", null);
            Condition condition = ConditionRegistry.optional(json, "condition");
            return new AddonTrait(addonIds(json), tint, condition);
        });
    }

    /** Takes one addon or a list. */
    static List<String> addonIds(JsonObject json) {
        JsonElement addon = json.get("addon");
        if (addon == null) {
            throw new IllegalArgumentException("needs an \"addon\"");
        }
        List<String> ids = new ArrayList<>();
        if (addon.isJsonArray()) {
            addon.getAsJsonArray().forEach(id -> ids.add(id.getAsString()));
        } else {
            ids.add(addon.getAsString());
        }
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("\"addon\" lists no addons");
        }
        return ids;
    }
}
