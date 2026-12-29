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
import mc.sayda.creraces.engine.Position;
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
 * Fires a beam from the eyes, turned by "yaw" and "pitch" (see {@link AimOffset}), and runs its
 * actions on every entity it hits. Stops at solid blocks unless "pierce_blocks" is set.
 * <p>With a duration or drain rate the beam is held, and fires every tick from
 * {@link #tickExecution} until the ability ends. Only abilities in a slot can be held. "position"
 * only works for beams that aren't.
 */
@SuppressWarnings("null")
public class BeamAction implements ActionRegistry.RaceAction {
    public static final ResourceLocation ID = CreRaces.id("beam");

    /** For players that came into view. */
    private static final int VISUAL_REFRESH_TICKS = 20;

    private static final Map<UUID, Map<ResourceLocation, BeamAction>> CACHED_INSTANCES = new ConcurrentHashMap<>();

    private final ScalingValue range;
    private final ScalingValue radius;
    @Nullable
    private final Position position;
    private final AimOffset aim;
    private final TargetFilter targets;
    @Nullable
    private final Condition condition;
    private final ScalingValue duration;
    private final ScalingValue drainRate;
    private final List<ActionRegistry.RaceAction> actions;
    private final int color;
    private final boolean pierceBlocks;

    public BeamAction(ScalingValue range, ScalingValue radius, @Nullable Position position, AimOffset aim,
            TargetFilter targets, @Nullable Condition condition, ScalingValue duration, ScalingValue drainRate,
            List<ActionRegistry.RaceAction> actions, int color, boolean pierceBlocks) {
        this.range = range;
        this.radius = radius;
        this.position = position;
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
        // Clones only fire once
        if ((ticks <= 0 && drain <= 0) || CastSource.isReplay() || abilityId == null) {
            fire(player, slot, true);
            return true;
        }

        vars.setAbilityActive(true);
        vars.setActiveAbility(abilityId);
        vars.setActiveAbilityDuration((int) ticks);
        vars.setActiveAbilityDrain(drain);
        CACHED_INSTANCES.computeIfAbsent(player.getUUID(), k -> new ConcurrentHashMap<>()).put(abilityId, this);

        // Others need the active ability as well
        BoundaryHandler.resyncForAllTrackers(player);
        sendHeldVisual(player, slot);
        return true;
    }

    /** {@code once} is for beams that aren't held. */
    private void fire(Player player, @Nullable AbilitySlot slot, boolean once) {
        LivingEntity source = CastSource.self(player);
        Vec3 placed = once && position != null ? position.resolve(player, null, slot, null) : null;
        Vec3 start = placed != null ? placed : source.getEyePosition();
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

        if (once) {
            broadcast(player, SyncBeamPacket.flash(start, end, color, (float) searchRadius));
        }
    }

    /** At {@code length}, or the first solid block. The client uses this too. */
    public static Vec3 endPoint(Entity source, Vec3 start, Vec3 direction, double length, boolean pierceBlocks) {
        Vec3 end = start.add(direction.scale(length));
        if (pierceBlocks) {
            return end;
        }
        BlockHitResult hit = Position.firstSolidBlock(source, start, end);
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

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

    /** Fires a held beam each tick, and stops it when the ability ends. Called by ResourceTicker. */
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

    /** Stops a held beam on death or logout. Server only, since the client shares this map in singleplayer. */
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
                Position.fromJson(json, "position", null),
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
