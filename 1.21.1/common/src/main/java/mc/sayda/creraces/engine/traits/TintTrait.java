package mc.sayda.creraces.engine.traits;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.AddonTints;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.race.CosmeticIncidents;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IAddons;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Colours addons without showing or hiding them, such as a chest that only some players have:
 * whoever has it sees it in this tint. Rechecked as the race goes on, so a tint that reads another
 * addon ("addon:opaque_body") or a customization follows it. See AddonTints for which trait wins.
 */
public class TintTrait implements TraitRegistry.RaceTrait {
    private static final int CHECK_INTERVAL = 5;

    private final List<String> addonIds;
    private final String tint;
    @Nullable
    private final Condition condition;

    public TintTrait(List<String> addonIds, String tint, @Nullable Condition condition) {
        this.addonIds = List.copyOf(addonIds);
        this.tint = tint;
        this.condition = condition;
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide() || player.tickCount % CHECK_INTERVAL != 0
                || !CreRacesConfig.RACE_ADDONS_ENABLED.get()) {
            return;
        }
        IAddons addons = DataUtils.getAddonsData(player);
        if (addons == null) {
            return;
        }
        boolean changed = false;
        for (String addonId : addonIds) {
            Integer wanted = AddonTints.tintOf(player, addonId);
            if (wanted != null && addons.getAddonTint(addonId) != wanted) {
                addons.setAddonTint(addonId, wanted);
                changed = true;
            }
        }
        if (changed) {
            CosmeticIncidents.syncAddons(player);
        }
    }

    public boolean holds(Player player) {
        return CreRacesConfig.RACE_ADDONS_ENABLED.get()
                && (condition == null || condition.evaluate(player, null, null, null));
    }

    public List<String> getAddonIds() {
        return addonIds;
    }

    public String getTint() {
        return tint;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("tint"), json -> new TintTrait(
                AddonTrait.addonIds(json),
                GsonHelper.getAsString(json, "tint"),
                ConditionRegistry.optional(json, "condition")));
    }
}
