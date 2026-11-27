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
 * Racial addons, Twilight Lib cosmetics a race puts on. CosmeticIncidents applies them when the
 * race refreshes, and conditional ones are rechecked in tick(). One trait can name several addons,
 * all shown and tinted alike, and a creraces:tint trait on an addon overrides its tint. Several
 * traits can share one addon, such as a tail tinted differently in each form: the addon shows
 * while any of them holds, tinted by the first one that does.
 */
public class AddonTrait implements TraitRegistry.RaceTrait {
    private static final int CONDITION_CHECK_INTERVAL = 5;

    private final List<String> addonIds;
    /** A "#RRGGBB" tint, or a {customization} placeholder holding one. */
    @Nullable
    private final String tint;
    @Nullable
    private final Condition condition;
    /**
     * Config gate: every group needs RACE_ADDONS_ENABLED, and "lore_addons" also needs
     * LORE_ADDONS_ENABLED. Defaults to "race_addons".
     */
    private final String configGroup;

    public AddonTrait(List<String> addonIds, @Nullable String tint, @Nullable Condition condition, String configGroup) {
        this.addonIds = List.copyOf(addonIds);
        this.tint = tint;
        this.condition = condition;
        this.configGroup = configGroup;
    }

    /** Returns false if the config gate for this addon group is disabled. */
    public boolean isEnabled() {
        if (!CreRacesConfig.RACE_ADDONS_ENABLED.get())
            return false;
        return !"lore_addons".equals(configGroup) || CreRacesConfig.LORE_ADDONS_ENABLED.get();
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

    /** Shows or hides one addon and sets its tint; true if anything changed. */
    private boolean update(Player player, IAddons addons, String addonId) {
        // Every trait on this addon reaches the same answer, so they never undo each other.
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

    /** The first enabled addon trait naming this addon whose condition holds, or null if none does. */
    @Nullable
    private static AddonTrait firstShown(Player player, String addonId) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof AddonTrait other && other.addonIds.contains(addonId) && other.holds(player)) {
                return other;
            }
        }
        return null;
    }

    /** Whether this trait applies now: its config group is on and its condition holds. */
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

    public String getConfigGroup() {
        return configGroup;
    }

    @Nullable
    public Condition getCondition() {
        return condition;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("addon"), json -> {
            String tint = GsonHelper.getNullableString(json, "tint", null);
            String configGroup = GsonHelper.getAsString(json, "config", "race_addons");
            Condition condition = ConditionRegistry.optional(json, "condition");
            return new AddonTrait(addonIds(json), tint, condition, configGroup);
        });
    }

    /** "addon" is one addon id, or a list of them. */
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
