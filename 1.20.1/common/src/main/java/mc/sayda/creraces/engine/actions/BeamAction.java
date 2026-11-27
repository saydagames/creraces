package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AimOffset;
import mc.sayda.creraces.engine.AreaSearch;
import mc.sayda.creraces.engine.CastSource;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TargetFilter;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncBeamPacket;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fires a beam from the eyes of its source along its view, turned by "yaw" and "pitch" (see
 * {@link AimOffset}), and runs its actions on every valid entity whose hitbox comes within "radius"
 * of it. The beam stops at the first solid block unless "pierce_blocks" is true. It is drawn as
 * thick as it hits: once, a fired beam flashes; held, it follows the caster's view.
 *
 * <p>With a duration or drain rate it is held instead: the beam is cached per player and re-fired
 * every tick through {@link #tickExecution} until the ability ends. Only an ability in a slot can
 * be held, so a held beam run from anywhere else fires once.
 */
@SuppressWarnings("null")
public class BeamAction implements ActionRegistry.RaceAction {
    public static final ResourceLocation ID = CreRaces.id("beam");

    /** A held beam's visual is resent this often, for players who start watching the caster mid-beam. */
    private static final int VISUAL_REFRESH_TICKS = 20;

    private static final Map<UUID, Map<ResourceLocation, BeamAction>> CACHED_INSTANCES = new ConcurrentHashMap<>();

    private final ScalingValue range;
    private final ScalingValue radius;
    private final AimOffset aim;
    private final TargetFilter targets;
    @Nullable
    private final Condition condition;
    private final ScalingValue duration;
    private final ScalingValue drainRate;
    private final List<ActionRegistry.RaceAction> actions;
    private final int color;
    private final boolean pierceBlocks;

    public BeamAction(ScalingValue range, ScalingValue radius, AimOffset aim, TargetFilter targets,
            @Nullable Condition condition, ScalingValue duration, ScalingValue drainRate,
            List<ActionRegistry.RaceAction> actions, int color, boolean pierceBlocks) {
        this.range = range;
        this.radius = radius;
        this.aim = aim;
        this.targets = targets;
        this.condition = condition;
        this.duration = duration;
        this.drainRate = drainRate;
        this.actions = actions;
        this.color = color;
        this.pierceBlocks = pierceBlocks;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return false;
        }

        double drain = drainRate.evaluate(player, target, slot);
        double ticks = duration.evaluate(player, target, slot);
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        ResourceLocation abilityId = vars != null && slot != null ? vars.getAbilityInSlot(slot) : null;
        // A clone repeating a held beam fires it once: the hold belongs to the player's own cast.
        if ((ticks <= 0 && drain <= 0) || CastSource.isReplay() || abilityId == null) {
            fire(player, slot, true);
            return true;
        }

        vars.setAbilityActive(true);
        vars.setActiveAbility(abilityId);
        vars.setActiveAbilityDuration((int) ticks);
        vars.setActiveAbilityDrain(drain);
        CACHED_INSTANCES.computeIfAbsent(player.getUUID(), k -> new ConcurrentHashMap<>()).put(abilityId, this);

        // Trackers need the active-ability state as well as the beam visual.
        BoundaryHandler.resyncForAllTrackers(player);
        sendHeldVisual(player, slot);
        return true;
    }

    /** Runs the actions on everything in the beam. With {@code flash}, the beam is also shown briefly. */
    private void fire(Player player, @Nullable AbilitySlot slot, boolean flash) {
        LivingEntity source = CastSource.self(player);
        Vec3 start = source.getEyePosition();
        Vec3 direction = aim.direction(source, player, null, slot, null);
        Vec3 end = endPoint(source, start, direction, clampedLength(player, slot), pierceBlocks);
        double searchRadius = AreaSearch.clampRadius(radius.evaluate(player, null, slot));
        List<Entity> candidates = player.level().getEntities(source, new AABB(start, end).inflate(searchRadius),
                e -> e instanceof LivingEntity living && living != player && living.isAlive()
                        && targets.isValid(living, player));

        for (Entity candidate : candidates) {
            LivingEntity living = (LivingEntity) candidate;
            double hitRadius = AreaSearch.clampRadius(radius.evaluate(player, living, slot));
            if (passesThrough(living.getBoundingBox().inflate(hitRadius), start, end)
                    && (condition == null || condition.evaluate(player, living, slot, null))) {
                ActionRegistry.runChain(actions, player, living, slot, null);
            }
        }

        if (flash) {
            broadcast(player, SyncBeamPacket.flash(start, end, color, (float) searchRadius));
        }
    }

    /**
     * Where a beam from {@code start} ends: {@code length} along {@code direction}, or at the first
     * solid block in the way. The client draws beams with the same rule.
     */
    public static Vec3 endPoint(Entity source, Vec3 start, Vec3 direction, double length, boolean pierceBlocks) {
        Vec3 end = start.add(direction.scale(length));
        if (pierceBlocks) {
            return end;
        }
        BlockHitResult hit = source.level().clip(
                new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    /** Whether the segment from start to end passes through the box. */
    private static boolean passesThrough(AABB box, Vec3 start, Vec3 end) {
        return box.contains(start) || box.clip(start, end).isPresent();
    }

    private double clampedLength(Player player, @Nullable AbilitySlot slot) {
        double length = range.evaluate(player, null, slot);
        int maxLength = CreRacesConfig.BEAM_MAX_LENGTH.get();
        return maxLength > 0 ? Math.min(length, maxLength) : length;
    }

    private void sendHeldVisual(Player player, @Nullable AbilitySlot slot) {
        broadcast(player, SyncBeamPacket.held(player.getUUID(), color,
                (float) AreaSearch.clampRadius(radius.evaluate(player, null, slot)),
                (float) clampedLength(player, slot),
                (float) aim.yaw().evaluate(player, null, slot, null),
                (float) aim.pitch().evaluate(player, null, slot, null),
                pierceBlocks));
    }

    private static void broadcast(Player player, SyncBeamPacket packet) {
        BoundaryHandler.sendToTrackers(player, SyncBeamPacket.ID, packet::encode);
    }

    /**
     * Re-fires a held beam each tick while its ability is active, and stops it on the tick the
     * ability ends (ResourceTicker calls this right after ending it).
     */
    public static void tickExecution(Player player, ResourceLocation abilityId) {
        if (player.level().isClientSide()) {
            return;
        }
        Map<ResourceLocation, BeamAction> playerBeams = CACHED_INSTANCES.get(player.getUUID());
        BeamAction beam = playerBeams != null ? playerBeams.get(abilityId) : null;
        if (beam == null) {
            return;
        }

        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars != null && vars.isAbilityActive() && abilityId.equals(vars.getActiveAbility())) {
            AbilitySlot slot = vars.getSlotForAbility(abilityId);
            beam.fire(player, slot, false);
            if (player.tickCount % VISUAL_REFRESH_TICKS == 0) {
                beam.sendHeldVisual(player, slot);
            }
        } else {
            playerBeams.remove(abilityId);
            if (playerBeams.isEmpty()) {
                CACHED_INSTANCES.remove(player.getUUID());
            }
            broadcast(player, SyncBeamPacket.stop(player.getUUID()));
        }
    }

    /**
     * Drops a player's held beam on death or logout, and tells everyone watching it to stop drawing it.
     * Server side only: in singleplayer the client shares this cache and must not empty it.
     */
    public static void clearForPlayer(Player player) {
        if (player != null && !player.level().isClientSide() && CACHED_INSTANCES.remove(player.getUUID()) != null) {
            broadcast(player, SyncBeamPacket.stop(player.getUUID()));
        }
    }

    public static void clearAll() {
        CACHED_INSTANCES.clear();
    }

    public static void register() {
        ActionRegistry.register(ID, json -> new BeamAction(
                ScalingValue.fromJson(json, "range", 16.0),
                ScalingValue.fromJson(json, "radius", 0.25),
                AimOffset.fromJson(json),
                TargetFilter.fromJson(json, "targets", Set.of("enemies")),
                ConditionRegistry.optional(json, "condition"),
                ScalingValue.fromJson(json, "duration", 0.0),
                ScalingValue.fromJson(json, "drain_rate", 0.0),
                ActionRegistry.listFromJson(json, "actions"),
                GsonHelper.getAsColor(json, "color", 0xFFFFFFFF),
                GsonHelper.getAsBoolean(json, "pierce_blocks", false)));
    }
}
