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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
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
 * Keeps track of each player's bodies (see BodyEntity) and moves states, health and the player
 * between them: splitting a body off, merging bodies back in, swapping places, and taking a body
 * over instead of dying. Server side.
 */
@SuppressWarnings("null")
public final class BodyManager {
    /** Each owner's loaded bodies. Weak, so bodies unloaded with their chunk don't linger here. */
    private static final Map<UUID, Set<BodyEntity>> BODIES = new HashMap<>();
    /** The scale last given to each body, so Pehkui only resyncs one that changed. */
    private static final Map<BodyEntity, float[]> APPLIED_SCALES = new MapMaker().weakKeys().makeMap();

    /** What a new body copies from its owner as it is: these states and customizations. */
    public record Copied(List<ResourceLocation> states, List<String> customizations) {
        public static final Copied NOTHING = new Copied(List.of(), List.of());
    }

    /**
     * A tug of war kept in a pair: the customization names the side that is ahead and the state
     * how far ahead it is, as the shift_affinity template keeps it.
     */
    public record Tally(String customization, ResourceLocation state) {
    }

    private BodyManager() {
    }

    public static void clearAll() {
        BODIES.clear();
    }

    /** Called by each body as it ticks, which also picks up bodies loaded with their chunk. */
    public static void track(BodyEntity body) {
        UUID owner = body.getOwnerUUID();
        if (owner != null && body.isAlive()) {
            BODIES.computeIfAbsent(owner, id -> Collections.newSetFromMap(new WeakHashMap<>())).add(body);
        }
    }

    /** The owner's bodies that are loaded and alive; costs nothing for a player without any. */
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

    /**
     * Sizes the body, sets its max health and works out its addon tints as the owner's race would
     * for the body's own states and customizations.
     */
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
     * Moves half of the player's {@code state}, rounded down to {@code step}, into a new body beside
     * them, with the same share of their health and a copy of whatever {@code copied} names. Fails if
     * either part would be under {@code min}, or if the player already has {@code maxParts} parts,
     * themselves included.
     */
    public static boolean split(ServerPlayer player, ResourceLocation state, double min, double step, int maxParts,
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

        BodyEntity body = ModEntities.BODY.get().create(player.level());
        if (body == null) {
            return false;
        }
        Map<ResourceLocation, Double> states = new HashMap<>();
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
     * Merges the player's bodies within {@code radius} back into them, adding each one's
     * {@code state} and health, as long as the state stays at or under {@code max}, and settling
     * each of the {@code tallies} between them. Fails if none could be merged.
     */
    public static boolean merge(ServerPlayer player, ResourceLocation state, double radius, double max,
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
     * Settles a tally between the player and the bodies merging into them. Each side counts as
     * much as its strongest part, and the strongest side stays ahead by what it has over the
     * runner-up: 7 water against 4 fire and 4 air leaves 3 water. A tie at the top leaves none.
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

    /**
     * The player and their body trade places, and with them their health and the states and
     * customizations the body carries.
     */
    public static boolean swap(ServerPlayer player, BodyEntity body) {
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null || !body.isOwnedBy(player) || !body.isAlive() || body.level() != player.level()) {
            return false;
        }
        Map<ResourceLocation, Double> theirs = new HashMap<>(body.carriedStates());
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
        player.teleportTo(player.serverLevel(), body.getX(), body.getY(), body.getZ(), body.getYRot(), body.getXRot());
        body.moveTo(from.x, from.y, from.z, yaw, pitch);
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
     * Instead of dying, the player wakes up in their sturdiest body that allows it, taking its
     * states, customizations and health, and that body is used up. Damage nothing survives, such as /kill, still kills.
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
        player.teleportTo(player.serverLevel(), body.getX(), body.getY(), body.getZ(), body.getYRot(), body.getXRot());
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
