package mc.sayda.creraces.engine;

import com.google.common.collect.MapMaker;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.race.AttributeIncidents;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.registry.ModEntities;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Tracks players' bodies (see BodyEntity). Handles splitting, merging, swapping places and taking
 * over a body on death. Server only.
 */
@SuppressWarnings("null")
public final class BodyManager {
    /** Loaded bodies by owner. Weak sets, for unloaded chunks. */
    private static final Map<UUID, Set<BodyEntity>> BODIES = new HashMap<>();
    /** Last applied scales, to not sync them again. */
    private static final Map<BodyEntity, float[]> APPLIED_SCALES = new MapMaker().weakKeys().makeMap();

    /** The states and customizations a new body copies from its owner. */
    public record Copied(List<Identifier> states, List<String> customizations) {
        public static final Copied NOTHING = new Copied(List.of(), List.of());
    }

    /** A pair from the shift_affinity template: the customization is the side that leads, the state is by how much. */
    public record Tally(String customization, Identifier state) {
    }

    private BodyManager() {
    }

    public static void clearAll() {
        BODIES.clear();
    }

    /** Called when a body ticks. */
    public static void track(BodyEntity body) {
        UUID owner = body.getOwnerUUID();
        if (owner != null && body.isAlive()) {
            BODIES.computeIfAbsent(owner, id -> Collections.newSetFromMap(new WeakHashMap<>())).add(body);
        }
    }

    /** Only loaded and living bodies. */
    public static List<BodyEntity> bodiesOf(Player owner) {
        Set<BodyEntity> bodies = BODIES.get(owner.getUUID());
        if (bodies == null) {
            return List.of();
        }
        bodies.removeIf(body -> body.isRemoved() || !body.isAlive());
        if (bodies.isEmpty()) {
            BODIES.remove(owner.getUUID());
            return List.of();
        }
        return new ArrayList<>(bodies);
    }

    public static void removeBodies(Player owner) {
        bodiesOf(owner).forEach(BodyEntity::vanish);
    }

    /** Updates a body's size, health and addon tints, based on its owner's race and its own states. */
    public static void applyOwnerRace(BodyEntity body, ServerPlayer owner) {
        Race race = raceOf(owner);
        if (race == null) {
            return;
        }
        float[] scale = CarriedStates.with(owner, body.carriedStates(), body.carriedCustomizations(),
                () -> RaceIncidents.evaluateScale(race.scale(), owner));
        if (!Arrays.equals(scale, APPLIED_SCALES.get(body)) && RaceIncidents.setScales(body, scale)) {
            APPLIED_SCALES.put(body, scale);
        }

        double maxHealth = CarriedStates.with(owner, body.carriedStates(), body.carriedCustomizations(),
                () -> AttributeIncidents.raceValue(owner, Attributes.MAX_HEALTH));
        AttributeInstance instance = body.getAttribute(Attributes.MAX_HEALTH);
        if (instance != null && instance.getBaseValue() != maxHealth) {
            instance.setBaseValue(maxHealth);
            if (body.getHealth() > body.getMaxHealth()) {
                body.setHealth(body.getMaxHealth());
            }
        }
        body.setAddonTints(CarriedStates.with(owner, body.carriedStates(), body.carriedCustomizations(),
                () -> AddonTints.all(owner)));
    }

    /**
     * Moves half of the player's {@code state}, rounded down to {@code step}, to a new body with
     * the same share of health. Fails if either part would be below {@code min} or there are
     * already {@code maxParts}, including the player.
     */
    public static boolean split(ServerPlayer player, Identifier state, double min, double step, int maxParts,
            Copied copied, BodyEntity.Behaviour behaviour) {
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null) {
            return false;
        }
        double total = vars.getPersistentState(state);
        double given = step > 0 ? Math.floor(total / 2 / step) * step : total / 2;
        double kept = total - given;
        if (given <= 0 || given < min || kept < min || bodiesOf(player).size() + 1 >= maxParts) {
            return false;
        }

        BodyEntity body = ModEntities.BODY.get().create(player.level(), EntitySpawnReason.MOB_SUMMONED);
        if (body == null) {
            return false;
        }
        Map<Identifier, Double> states = new HashMap<>();
        states.put(state, given);
        copied.states().forEach(id -> states.putIfAbsent(id, vars.getPersistentState(id)));
        Map<String, String> customizations = new HashMap<>();
        copied.customizations().forEach(key -> customizations.put(key, orEmpty(vars.getCustomization(key))));
        body.setup(player, states, customizations, behaviour);
        applyOwnerRace(body, player);
        float health = player.getHealth();
        body.setHealth((float) (health * given / total));
        if (!player.level().addFreshEntity(body)) {
            return false;
        }
        track(body);

        vars.setPersistentState(state, kept);
        RaceIncidents.refreshStats(player);
        player.setHealth((float) (health * kept / total));
        return true;
    }

    /**
     * Merges bodies within {@code radius} into the player, with their {@code state} (up to
     * {@code max}), health and {@code tallies}. Fails if none could be merged.
     */
    public static boolean merge(ServerPlayer player, Identifier state, double radius, double max,
            List<Tally> tallies) {
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null) {
            return false;
        }
        double total = vars.getPersistentState(state);
        float health = player.getHealth();
        List<BodyEntity> merged = new ArrayList<>();
        for (BodyEntity body : bodiesOf(player)) {
            double share = body.carriedState(state);
            if (body.level() != player.level() || body.distanceToSqr(player) > radius * radius
                    || total + share > max + 1e-9) {
                continue;
            }
            total += share;
            health += body.getHealth();
            merged.add(body);
        }
        if (merged.isEmpty()) {
            return false;
        }
        tallies.forEach(tally -> settle(vars, tally, merged));
        merged.forEach(BodyEntity::vanish);
        vars.setPersistentState(state, total);
        RaceIncidents.refreshStats(player);
        player.setHealth(health);
        return true;
    }

    /**
     * Combines the tally of the player and the merged bodies. The strongest side leads by the
     * difference to the second: 7 water, 4 fire and 4 air makes 3 water. A tie makes 0.
     */
    private static void settle(IPlayerVariables vars, Tally tally, List<BodyEntity> merged) {
        Map<String, Double> sides = new HashMap<>();
        hold(sides, vars.getCustomization(tally.customization()), vars.getPersistentState(tally.state()));
        for (BodyEntity body : merged) {
            hold(sides, body.carriedCustomization(tally.customization()), body.carriedState(tally.state()));
        }
        String leader = null;
        double best = 0;
        double runnerUp = 0;
        for (Map.Entry<String, Double> side : sides.entrySet()) {
            if (side.getValue() > best) {
                runnerUp = best;
                best = side.getValue();
                leader = side.getKey();
            } else if (side.getValue() > runnerUp) {
                runnerUp = side.getValue();
            }
        }
        double lead = best - runnerUp;
        vars.setCustomization(tally.customization(), lead > 0 ? leader : null);
        vars.setPersistentState(tally.state(), Math.max(lead, 0));
    }

    private static void hold(Map<String, Double> sides, @Nullable String side, double amount) {
        if (side != null && !side.isEmpty() && amount > 0) {
            sides.merge(side, amount, Math::max);
        }
    }

    private static String orEmpty(@Nullable String value) {
        return value != null ? value : "";
    }

    private static void applyCustomizations(IPlayerVariables vars, Map<String, String> customizations) {
        customizations.forEach((key, value) -> vars.setCustomization(key, value.isEmpty() ? null : value));
    }

    /** Swaps the places, health, states and customizations of a player and their body. */
    public static boolean swap(ServerPlayer player, BodyEntity body) {
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null || !body.isOwnedBy(player) || !body.isAlive() || body.level() != player.level()) {
            return false;
        }
        Map<Identifier, Double> theirs = new HashMap<>(body.carriedStates());
        body.carriedStates().replaceAll((id, value) -> vars.getPersistentState(id));
        theirs.forEach(vars::setPersistentState);
        Map<String, String> theirCustomizations = new HashMap<>(body.carriedCustomizations());
        body.carriedCustomizations().replaceAll((key, value) -> orEmpty(vars.getCustomization(key)));
        applyCustomizations(vars, theirCustomizations);

        Vec3 from = player.position();
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        float playerHealth = player.getHealth();
        float bodyHealth = body.getHealth();
        player.teleportTo(player.level(), body.getX(), body.getY(), body.getZ(), Set.of(), body.getYRot(),
                body.getXRot(), true);
        body.snapTo(from.x, from.y, from.z, yaw, pitch);
        body.setYHeadRot(yaw);
        body.getNavigation().stop();
        player.fallDistance = 0;
        body.fallDistance = 0;

        RaceIncidents.refreshStats(player);
        applyOwnerRace(body, player);
        player.setHealth(bodyHealth);
        body.setHealth(playerHealth);
        return true;
    }

    /**
     * Moves a dying player into their healthiest body that allows it, which uses it up. Doesn't
     * help against /kill and the like.
     */
    public static boolean takeOverOnDeath(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        BodyEntity body = bodiesOf(player).stream()
                .filter(candidate -> candidate.takesOverOnDeath() && candidate.level() == player.level())
                .max(Comparator.comparingDouble(BodyEntity::getMaxHealth))
                .orElse(null);
        if (vars == null || body == null) {
            return false;
        }
        body.carriedStates().forEach(vars::setPersistentState);
        applyCustomizations(vars, body.carriedCustomizations());
        float health = body.getHealth();
        player.teleportTo(player.level(), body.getX(), body.getY(), body.getZ(), Set.of(), body.getYRot(),
                body.getXRot(), true);
        player.clearFire();
        player.fallDistance = 0;
        body.vanish();
        RaceIncidents.refreshStats(player);
        player.setHealth(health);
        return true;
    }

    @Nullable
    private static Race raceOf(Player player) {
        return DataUtils.getVariables(player).map(vars -> RaceRegistry.get(vars.getRace())).orElse(null);
    }
}
