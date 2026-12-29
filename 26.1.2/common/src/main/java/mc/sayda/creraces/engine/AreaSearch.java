package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The entity search of aoe and has_entities:
 * <pre>{ "position": {...}, "shape": "sphere", "radius": 5, "targets": [...], "condition": {...},
 *   "max_targets": 3, "sort": "nearest" | "random" }</pre>
 * See AreaShape for the shapes. Entities count if any part of their hitbox is inside. "condition"
 * is checked with each of them as the target.
 */
@SuppressWarnings("null")
public final class AreaSearch {
    public enum Sort { NEAREST, RANDOM }

    private final AreaShape area;
    private final TargetFilter targets;
    @Nullable
    private final Condition condition;
    @Nullable
    private final ScalingValue maxTargets;
    private final Sort sort;

    private AreaSearch(AreaShape area, TargetFilter targets, @Nullable Condition condition,
            @Nullable ScalingValue maxTargets, Sort sort) {
        this.area = area;
        this.targets = targets;
        this.condition = condition;
        this.maxTargets = maxTargets;
        this.sort = sort;
    }

    public static AreaSearch fromJson(JsonObject json, double defaultRadius, Set<String> defaultTargets) {
        String sortName = GsonHelper.getAsString(json, "sort", "nearest");
        Sort sort = switch (sortName) {
            case "nearest" -> Sort.NEAREST;
            case "random" -> Sort.RANDOM;
            default -> throw new IllegalArgumentException("unknown sort '" + sortName + "' (nearest, random)");
        };
        return new AreaSearch(
                AreaShape.fromJson(json, defaultRadius),
                TargetFilter.fromJson(json, "targets", defaultTargets),
                ConditionRegistry.optional(json, "condition"),
                json.has("max_targets") ? ScalingValue.fromJson(json, "max_targets", 0.0) : null,
                sort);
    }

    /** Nearest first unless sorted randomly. Null if the position can't be resolved. */
    @Nullable
    public List<LivingEntity> find(Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        AreaShape.Placed placed = area.place(caster, target, slot, interactPos, CreRacesConfig.AOE_MAX_RADIUS.get());
        if (placed == null) {
            return null;
        }
        List<LivingEntity> found = new ArrayList<>(caster.level().getEntitiesOfClass(LivingEntity.class,
                placed.bounds(), entity -> entity.isAlive()
                        && placed.touches(entity)
                        && targets.isValid(entity, caster)
                        && (condition == null || condition.evaluate(caster, entity, slot, interactPos))));

        if (sort == Sort.RANDOM) {
            Collections.shuffle(found, new Random(caster.getRandom().nextLong()));
        } else {
            found.sort(Comparator.comparingDouble(entity -> placed.distanceTo(entity.getBoundingBox(), false)));
        }
        if (maxTargets != null) {
            int max = (int) maxTargets.evaluate(caster, target, slot, interactPos);
            if (max >= 0 && found.size() > max) {
                found = new ArrayList<>(found.subList(0, max));
            }
        }
        return found;
    }

    /** Applies the config's AoE limit, if it's above 0. */
    public static double clampRadius(double radius) {
        int maxRadius = CreRacesConfig.AOE_MAX_RADIUS.get();
        return Math.max(0, maxRadius > 0 ? Math.min(radius, maxRadius) : radius);
    }
}
