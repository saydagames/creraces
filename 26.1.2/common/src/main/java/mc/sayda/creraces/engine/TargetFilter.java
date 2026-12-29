package mc.sayda.creraces.engine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.CombatUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * The "targets" of area actions and the like, a list of rules for who can be picked. One rule has
 * to match and no rule with "!" may. With only "!" rules everything else is allowed.
 * <ul>
 * <li>all, self, allies and players (both include the caster), enemies, mobs</li>
 * <li>source: the caster, or the clone or entity acting for them</li>
 * <li>owned: pets, servants and other mobs of the caster</li>
 * <li>bodies: the caster's bodies from split_body</li>
 * </ul>
 * ["enemies", "!players"] for example picks all hostile mobs. Use a "condition" to check what the
 * entity is.
 */
@SuppressWarnings("null")
public class TargetFilter {
    private final List<BiPredicate<LivingEntity, Player>> allow;
    private final List<BiPredicate<LivingEntity, Player>> deny;

    private TargetFilter(List<BiPredicate<LivingEntity, Player>> allow, List<BiPredicate<LivingEntity, Player>> deny) {
        this.allow = allow;
        this.deny = deny;
    }

    public static TargetFilter fromJson(JsonObject json, String key, Set<String> defaultRules) {
        List<String> rules = new ArrayList<>();
        if (json.has(key) && json.get(key).isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray(key)) {
                rules.add(element.getAsString());
            }
        } else {
            rules.addAll(defaultRules);
        }
        return of(rules);
    }

    public static TargetFilter of(Iterable<String> rules) {
        List<BiPredicate<LivingEntity, Player>> allow = new ArrayList<>();
        List<BiPredicate<LivingEntity, Player>> deny = new ArrayList<>();
        boolean hasAllowRule = false;
        for (String rule : rules) {
            boolean negated = rule.startsWith("!");
            hasAllowRule |= !negated;
            BiPredicate<LivingEntity, Player> test = parseRule(negated ? rule.substring(1) : rule);
            if (test != null) {
                (negated ? deny : allow).add(test);
            }
        }
        // Only deny rules means everyone else. If all allow rules are invalid, allow nobody
        if (!hasAllowRule) {
            allow.add((victim, caster) -> true);
        }
        return new TargetFilter(allow, deny);
    }

    public boolean isValid(LivingEntity victim, Player caster) {
        for (BiPredicate<LivingEntity, Player> test : deny) {
            if (test.test(victim, caster)) {
                return false;
            }
        }
        for (BiPredicate<LivingEntity, Player> test : allow) {
            if (test.test(victim, caster)) {
                return true;
            }
        }
        return false;
    }

    /** Includes the caster. */
    public static boolean isAlly(LivingEntity victim, Player caster) {
        return victim == caster || !RaceTeamManager.canHurt(victim, caster);
    }

    @Nullable
    private static BiPredicate<LivingEntity, Player> parseRule(String rule) {
        return switch (rule) {
            case "all" -> (victim, caster) -> true;
            case "self" -> (victim, caster) -> victim == caster;
            case "source" -> (victim, caster) -> victim == CastSource.self(caster);
            case "allies" -> TargetFilter::isAlly;
            case "enemies" -> (victim, caster) -> !isAlly(victim, caster);
            case "players" -> (victim, caster) -> victim instanceof Player;
            case "mobs" -> (victim, caster) -> !(victim instanceof Player);
            case "owned" -> (victim, caster) -> victim != caster && CombatUtils.getRootOwner(victim) == caster;
            case "bodies" -> (victim, caster) -> victim instanceof BodyEntity body && body.isOwnedBy(caster);
            default -> {
                CreRaces.LOGGER.error("Unknown target rule '{}' (all, self, source, allies, enemies, players, mobs, owned, bodies)", rule);
                yield null;
            }
        };
    }
}
