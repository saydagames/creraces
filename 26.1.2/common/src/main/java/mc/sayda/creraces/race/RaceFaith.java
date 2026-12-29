package mc.sayda.creraces.race;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.ScalingValue;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * creraces:faith, for races with believers. A prayer's value depends on how well the believer lives
 * (LivingConditions) and how much they like the player, times {@code prayer_value}.
 * {@code milestone} is only for the donation box's status, either a step or a list of values.
 * Traits do the actual effects.
 */
public record RaceFaith(ScalingValue prayerValue, double milestoneStep, List<Double> milestones) {

    @Nullable
    public static RaceFaith fromJson(@Nullable JsonElement json) {
        if (json == null || !json.isJsonObject()) {
            return null;
        }
        JsonObject obj = json.getAsJsonObject();
        ScalingValue prayerValue = ScalingValue.fromJson(obj, "prayer_value", 1.0);
        if (obj.get("milestone") instanceof JsonArray listed) {
            List<Double> milestones = new ArrayList<>();
            listed.forEach(milestone -> milestones.add(milestone.getAsDouble()));
            milestones.sort(null);
            return new RaceFaith(prayerValue, 0, List.copyOf(milestones));
        }
        return new RaceFaith(prayerValue, GsonHelper.getAsDouble(obj, "milestone", 0), List.of());
    }

    /** Null if there are none or all are reached. */
    @Nullable
    public Double nextMilestone(double faith) {
        if (!milestones.isEmpty()) {
            return milestones.stream().filter(milestone -> milestone > faith).findFirst().orElse(null);
        }
        return milestoneStep > 0 ? (Math.floor(faith / milestoneStep) + 1) * milestoneStep : null;
    }

    /** Null if the race has none. */
    @Nullable
    public static RaceFaith of(Player player) {
        return DataUtils.getVariables(player)
                .map(vars -> RaceRegistry.get(vars.getRace()))
                .map(Race::faith)
                .orElse(null);
    }
}
