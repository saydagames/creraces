package mc.sayda.creraces.engine;

import com.google.common.collect.MapMaker;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.platform.Platform;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.mixin.EntityFallInvoker;
import mc.sayda.creraces.mixin.ServerGamePacketListenerAccessor;
import mc.sayda.creraces.mixin.SlimeMoveControlInvoker;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.PossessedBodyMovePacket;
import mc.sayda.creraces.network.PossessionInputPacket;
import mc.sayda.creraces.network.PossessionStrugglePacket;
import mc.sayda.creraces.network.SyncPossessionPacket;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.util.SpiritRealmUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A spirit possessing a mob or player. The spirit sees through the body's eyes and is kept inside
 * it, and its client sends its input every tick:
 * <ul>
 * <li>Mobs are moved by the spirit's client, like a ridden horse, and the server checks each move.
 * Until the first move arrives the server steers the mob.</li>
 * <li>Players get the input sent to their own client.</li>
 * </ul>
 * The body makes the spirit's attacks and takes its damage. Possessed players can't interact with
 * anything, but can break free (see Escape). <p> The spirit is in the normal world meanwhile. It
 * goes back to the spirit realm afterwards, unless it was exorcised. Possessions aren't saved, and
 * end when either side leaves, dies or changes dimension.
 */
public final class Possession {
    /** Can't be possessed. */
    public static final TagKey<EntityType<?>> UNPOSSESSABLE =
            TagKey.create(Registries.ENTITY_TYPE, CreRaces.id("unpossessable"));
    /** Cost more to possess (boss_multiplier). Includes the loaders' boss tags. */
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, CreRaces.id("bosses"));

    // For players that came into view
    private static final int RESYNC_INTERVAL = 20;

    // Server side, both ways. Weak keys compare by identity, since a player's client and server
    // copies are equal in singleplayer
    private static final Map<Player, LivingEntity> HOSTS = new MapMaker().weakKeys().makeMap();
    private static final Map<LivingEntity, Player> SPIRITS = new MapMaker().weakKeys().makeMap();
    // The last input from each spirit, and the last sent to each possessed player
    private static final Map<Player, PossessionInputPacket> CONTROLS = new MapMaker().weakKeys().makeMap();
    private static final Map<Player, PossessionInputPacket> SENT_INPUT = new MapMaker().weakKeys().makeMap();
    // What possessing a mob costs per tick
    private static final Map<Player, Upkeep> UPKEEPS = new MapMaker().weakKeys().makeMap();
    // Spirits that came from the spirit realm, and go back there unless exorcised
    private static final Set<Player> LEFT_REALM = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    private static final Map<Player, Struggle> STRUGGLES = new MapMaker().weakKeys().makeMap();
    // Mobs moved by the spirit's client, where the server only checks the moves
    private static final Set<Mob> MOVED_BY_SPIRIT = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    // The client's copy, by entity id. Separate because singleplayer shares statics
    private static final Map<Integer, Integer> CLIENT_HOSTS = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> CLIENT_SPIRITS = new ConcurrentHashMap<>();
    // The body the local player moves, or -1
    private static volatile int clientMovedBody = -1;

    // Bigger moves (squared) are refused, like for vanilla's vehicles, and so are moves that end
    // this far from the server's
    private static final double MAX_BODY_STEP_SQR = 100.0;
    private static final double COLLISION_SLACK = 0.0625;
    /** Speed while sneaking, and sinking speed in water, as for players. */
    private static final float SNEAKING_PACE = 0.3f;
    private static final double SINKING_SPEED = 0.04;
    /** Same as vanilla's sprint modifier. */
    private static final float SPRINTING_PACE = 1.3f;
    /** Pehkui scales reach with size, so spirits get the body's. */
    private static final boolean PEHKUI = Platform.isModLoaded("pehkui");

    private static int resyncTimer = 0;

    private Possession() {
    }

    /**
     * The cost per tick: base plus per_health for the mob's health, times boss_multiplier for
     * bosses. Possessing players is free. The possession ends when the spirit can't pay.
     */
    public record Upkeep(Resources.Resource resource, ScalingValue base, ScalingValue perHealth,
            double bossMultiplier) {
        double costFor(Player spirit, LivingEntity host) {
            double cost = base.evaluate(spirit, host) + perHealth.evaluate(spirit, host) * host.getHealth();
            return host.is(BOSSES) ? cost * bossMultiplier : cost;
        }
    }

    /**
     * The minigame to break free. A marker sweeps across a bar, and jumping while it's inside the
     * zone counts as a hit. Enough hits throw out and stun the spirit, a miss takes one hit away.
     */
    public record Escape(int hits, float zone, int sweepTicks, int stunTicks) {
        public static final Escape DEFAULT = new Escape(5, 0.2f, 24, 60);
    }

    private static final class Struggle {
        final Escape escape;
        int progress;
        // -1 before the first hit
        long lastHit = -1;

        Struggle(Escape escape) {
            this.escape = escape;
        }
    }

    public static void register() {
        TickEvent.SERVER_POST.register(Possession::tick);

        // Hits go to the body
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            if (!entity.level().isClientSide() && hostOf(entity) != null
                    && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return EventResult.interruptFalse();
            }
            return EventResult.pass();
        });

        PlayerEvent.ATTACK_ENTITY.register((player, level, target, hand, hit) -> {
            if (!(level instanceof ServerLevel serverLevel)) {
                return EventResult.pass();
            }
            if (isPossessed(player)) {
                return EventResult.interruptFalse();
            }
            LivingEntity host = hostOf(player);
            if (host != null) {
                attackThroughHost(serverLevel, player, host, target);
                return EventResult.interruptFalse();
            }
            return EventResult.pass();
        });

        // Possessed players can't interact with anything
        InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) ->
                isPossessed(player) ? EventResult.interruptFalse() : EventResult.pass());
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) ->
                isPossessed(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        InteractionEvent.LEFT_CLICK_BLOCK.register((player, hand, pos, face) ->
                isPossessed(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) ->
                isPossessed(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        BlockEvent.BREAK.register((level, pos, state, player, xp) ->
                isPossessed(player) ? EventResult.interruptFalse() : EventResult.pass());
        BlockEvent.PLACE.register((level, pos, state, entity) ->
                entity instanceof LivingEntity living && isPossessed(living) ? EventResult.interruptFalse()
                        : EventResult.pass());
    }

    /** The body the spirit is in, or null. */
    @Nullable
    public static LivingEntity hostOf(Entity spirit) {
        if (spirit.level().isClientSide()) {
            Integer hostId = CLIENT_HOSTS.get(spirit.getId());
            return hostId != null && spirit.level().getEntity(hostId) instanceof LivingEntity living ? living : null;
        }
        return spirit instanceof Player player ? HOSTS.get(player) : null;
    }

    /** The spirit in the body, or null. */
    @Nullable
    public static Player spiritOf(Entity host) {
        if (host.level().isClientSide()) {
            Integer spiritId = CLIENT_SPIRITS.get(host.getId());
            return spiritId != null && host.level().getEntity(spiritId) instanceof Player player ? player : null;
        }
        return host instanceof LivingEntity living ? SPIRITS.get(living) : null;
    }

    public static boolean isPossessing(LivingEntity entity) {
        return hostOf(entity) != null;
    }

    public static boolean isPossessed(LivingEntity entity) {
        return spiritOf(entity) != null;
    }

    public static boolean canPossess(Player spirit, LivingEntity host) {
        if (!CreRacesConfig.POSSESSION_ENABLED.get()) {
            return false;
        }
        if (host == spirit || !host.isAlive() || !spirit.isAlive() || host.level() != spirit.level()) {
            return false;
        }
        if (host.is(UNPOSSESSABLE) || host instanceof Player && !CreRacesConfig.POSSESS_PLAYERS.get()) {
            return false;
        }
        // One spirit per body, and spirits in a body can't be possessed
        return hostOf(spirit) == null && spiritOf(spirit) == null && spiritOf(host) == null && hostOf(host) == null;
    }

    public static boolean start(ServerPlayer spirit, LivingEntity host) {
        return start(spirit, host, null, Escape.DEFAULT);
    }

    /**
     * Takes over the body. Returns false if it can't. {@code upkeep} is only for mobs and
     * {@code escape} for players.
     */
    public static boolean start(ServerPlayer spirit, LivingEntity host, @Nullable Upkeep upkeep, Escape escape) {
        if (!canPossess(spirit, host)) {
            return false;
        }
        HOSTS.put(spirit, host);
        SPIRITS.put(host, spirit);
        if (upkeep != null) {
            UPKEEPS.put(spirit, upkeep);
        }
        CONTROLS.put(spirit, PossessionInputPacket.still(spirit.getYRot(), spirit.getXRot()));
        spirit.stopRiding();
        // Players can steer their mount, mobs can't
        if (host instanceof Mob mob) {
            mob.stopRiding();
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
        spirit.setCamera(host);
        if (SpiritRealmUtils.setInSpiritRealm(spirit, false)) {
            LEFT_REALM.add(spirit);
        }
        sync(spirit, host, true);
        if (host instanceof ServerPlayer victim) {
            victim.sendOverlayMessage(Component.translatable("msg.creraces.possession.possessed",
                    spirit.getDisplayName()));
            STRUGGLES.put(victim, new Struggle(escape));
            BoundaryHandler.sendStruggle(victim, new PossessionStrugglePacket(0, escape));
        }
        return true;
    }

    /**
     * Ends a possession from either side. Spirits return to the spirit realm if they came from
     * there, unless {@code revealSpirit} is set, as for an exorcism.
     */
    public static boolean end(Entity either, boolean revealSpirit) {
        return end(either, revealSpirit, 0);
    }

    /** Also stuns the spirit. */
    public static boolean end(Entity either, boolean revealSpirit, int stunTicks) {
        Player spirit;
        LivingEntity host;
        if (either instanceof Player player && HOSTS.containsKey(player)) {
            spirit = player;
            host = HOSTS.get(player);
        } else if (either instanceof LivingEntity living && SPIRITS.containsKey(living)) {
            host = living;
            spirit = SPIRITS.get(living);
        } else {
            return false;
        }
        HOSTS.remove(spirit);
        SPIRITS.remove(host);
        CONTROLS.remove(spirit);
        SENT_INPUT.remove(host);
        UPKEEPS.remove(spirit);
        STRUGGLES.remove(host);
        MOVED_BY_SPIRIT.remove(host);
        if (host instanceof Mob mob) {
            setSprinting(mob, false);
            mob.setJumping(false);
        }
        if (PEHKUI) {
            PossessionReach.giveBack(spirit);
        }
        boolean leftRealm = LEFT_REALM.remove(spirit);
        // After a respawn this is an old player on the same connection
        if (spirit instanceof ServerPlayer player && !player.isRemoved() && player.getCamera() == host) {
            player.setCamera(player);
        }
        sync(spirit, host, false);
        if (host instanceof ServerPlayer victim && victim.isAlive()) {
            victim.sendOverlayMessage(Component.translatable("msg.creraces.possession.freed"));
        }
        if (revealSpirit) {
            SpiritRealmUtils.setInSpiritRealm(spirit, false);
        } else if (leftRealm && spirit.isAlive() && !spirit.isRemoved()) {
            SpiritRealmUtils.setInSpiritRealm(spirit, true);
        }
        if (stunTicks > 0 && spirit.isAlive()) {
            spirit.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, stunTicks));
        }
        return true;
    }

    private static void tick(MinecraftServer server) {
        boolean resync = ++resyncTimer >= RESYNC_INTERVAL;
        if (resync) {
            resyncTimer = 0;
        }
        for (Map.Entry<Player, LivingEntity> entry : List.copyOf(HOSTS.entrySet())) {
            Player spirit = entry.getKey();
            LivingEntity host = entry.getValue();
            // Ends if either side is gone, they were separated, the spirit's camera changed (a
            // teleport or game mode change), or it was disabled
            if (!CreRacesConfig.POSSESSION_ENABLED.get()
                    || spirit.isRemoved() || host.isRemoved() || !spirit.isAlive() || !host.isAlive()
                    || spirit.level() != host.level()
                    || spirit instanceof ServerPlayer player && player.getCamera() != host) {
                end(spirit, false);
                continue;
            }
            if (!payUpkeep(spirit, host)) {
                end(spirit, false);
                spirit.sendOverlayMessage(Component.translatable("msg.creraces.possession.slipped"));
                continue;
            }
            if (spirit instanceof ServerPlayer player) {
                // The client doesn't send its position from inside a body, which the server would take for flying
                ((ServerGamePacketListenerAccessor) player.connection).creraces$setAboveGroundTickCount(0);
            }
            if (host instanceof ServerPlayer victim) {
                forwardInput(spirit, victim);
            }
            if (PEHKUI) {
                // Every tick, either one can change size
                PossessionReach.borrow(spirit, host);
            }
            if (resync) {
                sync(spirit, host, true);
            }
        }
    }

    /** Returns false if the spirit can't pay. */
    private static boolean payUpkeep(Player spirit, LivingEntity host) {
        Upkeep upkeep = UPKEEPS.get(spirit);
        if (upkeep == null || host instanceof Player) {
            return true;
        }
        double cost = upkeep.costFor(spirit, host);
        double left = upkeep.resource().read(spirit);
        if (left < cost) {
            return false;
        }
        upkeep.resource().set(spirit, left - cost);
        return true;
    }

    public static void receiveControls(ServerPlayer spirit, PossessionInputPacket controls) {
        if (HOSTS.containsKey(spirit)) {
            CONTROLS.put(spirit, controls);
        }
    }

    /**
     * A press of the jump key from a possessed player. At most one hit counts per half sweep, a
     * miss takes one away.
     */
    public static void receiveStruggle(ServerPlayer victim, boolean hit) {
        Struggle struggle = STRUGGLES.get(victim);
        Player spirit = SPIRITS.get(victim);
        if (struggle == null || spirit == null) {
            return;
        }
        long now = victim.level().getGameTime();
        if (hit) {
            if (struggle.lastHit >= 0 && now - struggle.lastHit < struggle.escape.sweepTicks() / 2) {
                return;
            }
            struggle.lastHit = now;
            struggle.progress++;
        } else {
            struggle.progress = Math.max(0, struggle.progress - 1);
        }
        if (struggle.progress >= struggle.escape.hits()) {
            end(victim, true, struggle.escape.stunTicks());
            victim.sendOverlayMessage(Component.translatable("msg.creraces.possession.broke_free"));
            spirit.sendOverlayMessage(Component.translatable("msg.creraces.possession.thrown_out",
                    victim.getDisplayName()));
        } else {
            BoundaryHandler.sendStruggle(victim, new PossessionStrugglePacket(struggle.progress, struggle.escape));
        }
    }

    /**
     * Moves the body from the spirit's client, checked like a ridden horse in vanilla. The server
     * makes the move as well, and if the results are too far apart or the body ends up inside a
     * block, the client is sent back.
     * <p>Falling uses the client's position and ground flag, like for players. The server's own
     * move ends exactly where the client's did, so it rarely touches the ground and fall damage
     * would add up.
     */
    public static void receiveBodyMove(ServerPlayer spirit, PossessedBodyMovePacket move) {
        if (!(HOSTS.get(spirit) instanceof Mob body)) {
            return;
        }
        MOVED_BY_SPIRIT.add(body);
        double fromX = body.getX();
        double fromY = body.getY();
        double fromZ = body.getZ();
        Vec3 step = new Vec3(move.x() - fromX, move.y() - fromY, move.z() - fromZ);
        if (step.lengthSqr() - body.getDeltaMovement().lengthSqr() > MAX_BODY_STEP_SQR) {
            BoundaryHandler.sendBodyCorrection(spirit, PossessedBodyMovePacket.of(body));
            return;
        }
        boolean wasClear = body.level().noCollision(body, body.getBoundingBox().deflate(COLLISION_SLACK));
        if (body.onClimbable()) {
            body.resetFallDistance();
        }
        double fallen = body.fallDistance;
        body.fallDistance = 0;
        body.move(MoverType.PLAYER, step);
        body.fallDistance = fallen;
        // Up to half a block of difference is fine vertically, as in vanilla
        double missedY = move.y() - body.getY();
        Vec3 missed = new Vec3(move.x() - body.getX(), Math.abs(missedY) < 0.5 ? 0 : missedY, move.z() - body.getZ());
        body.absSnapTo(move.x(), move.y(), move.z(), move.yRot(), move.xRot());
        boolean clear = body.level().noCollision(body, body.getBoundingBox().deflate(COLLISION_SLACK));
        if (wasClear && (missed.lengthSqr() > COLLISION_SLACK || !clear)) {
            body.absSnapTo(fromX, fromY, fromZ, move.yRot(), move.xRot());
            BoundaryHandler.sendBodyCorrection(spirit, PossessedBodyMovePacket.of(body));
            return;
        }
        body.setOnGround(move.onGround());
        BlockPos landedOn = body.getOnPosLegacy();
        ((EntityFallInvoker) body).creraces$checkFallDamage(body.getY() - fromY, move.onGround(),
                body.level().getBlockState(landedOn), landedOn);
        body.setYHeadRot(move.yHeadRot());
        // For everyone else, the spirit's client sprints by itself
        PossessionInputPacket controls = CONTROLS.get(spirit);
        setSprinting(body, controls != null && controls.sprint() && controls.forward() > 0
                && !keepsItsOwnGait(body));
    }

    /**
     * For Entity.isLocalInstanceAuthoritative: true on the client that moves the body, false on the
     * server while a client does. Null for vanilla's behaviour.
     */
    @Nullable
    public static Boolean movedHere(Entity entity) {
        if (entity.level().isClientSide()) {
            return entity.getId() == clientMovedBody ? Boolean.TRUE : null;
        }
        return entity instanceof Mob mob && MOVED_BY_SPIRIT.contains(mob) ? Boolean.FALSE : null;
    }

    /** -1 for none. */
    public static void setClientMovedBody(int entityId) {
        clientMovedBody = entityId;
    }

    /** Sends the spirit's input to the possessed player when it changes. */
    private static void forwardInput(Player spirit, ServerPlayer victim) {
        PossessionInputPacket input = CONTROLS.get(spirit);
        if (input != null && !input.equals(SENT_INPUT.get(victim))) {
            SENT_INPUT.put(victim, input);
            BoundaryHandler.sendPossessionInput(victim, input);
        }
    }

    private static void sync(Player spirit, LivingEntity host, boolean active) {
        SyncPossessionPacket packet = new SyncPossessionPacket(spirit.getId(), host.getId(), active);
        // Keeps the spirit at the body, so the same players see both
        BoundaryHandler.sendToTrackers(spirit, SyncPossessionPacket.ID, packet::encode);
    }

    /** Mobs use their own attack, players punch. */
    private static void attackThroughHost(ServerLevel level, Player spirit, LivingEntity host, Entity target) {
        if (target == host || target == spirit) {
            return;
        }
        if (host instanceof Mob mob) {
            // Mobs without an attack, like cows, do nothing
            if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                mob.swing(InteractionHand.MAIN_HAND, true);
                mob.doHurtTarget(level, target);
            }
        } else if (host instanceof Player victim) {
            // Doesn't use the player's weapon
            float damage = (float) victim.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)
                    * spirit.getAttackStrengthScale(0.5f);
            victim.swing(InteractionHand.MAIN_HAND, true);
            target.hurtServer(level, victim.damageSources().playerAttack(victim), damage);
        }
        spirit.resetAttackStrengthTicker();
    }

    /**
     * Moves a possessed mob instead of its AI. The spirit's client takes over once it has started,
     * until then the server does it.
     */
    public static void steer(Mob mob) {
        Player spirit = spiritOf(mob);
        PossessionInputPacket controls = spirit == null ? null : CONTROLS.get(spirit);
        if (controls != null && !MOVED_BY_SPIRIT.contains(mob)) {
            steer(mob, controls);
        }
    }

    /** Most mobs walk like a player, the rest use their move control. The head follows the spirit's view. */
    public static void steer(Mob mob, PossessionInputPacket controls) {
        if (keepsItsOwnGait(mob)) {
            walkByMoveControl(mob, controls);
        } else {
            walkLikeAPlayer(mob, controls);
        }
        mob.setYHeadRot(controls.yRot());
        mob.setXRot(controls.xRot());
    }

    /**
     * Whether a mob has to use its own move control: slimes hop, and drowned, guardians and
     * axolotls swim with it. Other mobs in water walk like a player.
     */
    private static boolean keepsItsOwnGait(Mob mob) {
        if (mob.getMoveControl() instanceof SlimeMoveControlInvoker || mob instanceof WaterAnimal
                || mob instanceof AgeableWaterCreature) {
            return true;
        }
        Class<?> control = mob.getMoveControl().getClass();
        return mob.isInWater() && control != MoveControl.class && control != FlyingMoveControl.class;
    }

    /**
     * Walks the mob like a player. The input goes through the mob's own travel, so friction,
     * gravity, steps and knockback work as usual.
     * <ul>
     * <li>Uses the walking speed of its AI. Sneaking and sprinting change it as much as for
     * players.</li>
     * <li>In water, jump swims up and sneak sinks.</li>
     * <li>Flying mobs also go up by looking up, and hover without input. The ones that can land
     * walk until they take off.</li>
     * </ul>
     */
    private static void walkLikeAPlayer(Mob mob, PossessionInputPacket controls) {
        boolean landsToo = mob.getMoveControl() instanceof FlyingMoveControl;
        boolean flyer = landsToo || fliesOnItsOwnTravel(mob);
        float strafe = controls.strafe();
        float forward = controls.forward();
        float rise = 0;
        if (flyer) {
            rise = Mth.clamp(-Mth.sin(controls.xRot() * Mth.DEG_TO_RAD) * forward
                    + (controls.jump() ? 1 : 0) - (controls.sneak() ? 1 : 0), -1, 1);
            if (landsToo) {
                mob.setNoGravity(!mob.onGround() || rise > 0);
            }
        } else if (controls.sneak()) {
            strafe *= SNEAKING_PACE;
            forward *= SNEAKING_PACE;
            if (mob.isInWater()) {
                mob.setDeltaMovement(mob.getDeltaMovement().add(0, -SINKING_SPEED, 0));
            }
        }
        setSprinting(mob, controls.sprint() && forward > 0);
        mob.setYRot(controls.yRot());
        mob.setJumping(controls.jump());
        if (fliesOnItsOwnTravel(mob)) {
            // Ghasts and phantoms use the input directly, at their own speed
            mob.setXxa(strafe);
            mob.setYya(rise);
            mob.setZza(forward);
            return;
        }
        // Mob.setSpeed also scales the input, so do the same
        boolean flying = landsToo && mob.isNoGravity() && !mob.onGround()
                && mob.getAttribute(Attributes.FLYING_SPEED) != null;
        float speed = (float) mob.getAttributeValue(flying ? Attributes.FLYING_SPEED : Attributes.MOVEMENT_SPEED);
        if (flying && mob.isSprinting()) {
            // The sprint modifier only affects walking
            speed *= SPRINTING_PACE;
        }
        mob.setSpeed(speed);
        mob.setXxa(strafe * speed);
        mob.setYya(rise * speed);
        mob.setZza(forward * speed);
    }

    /** Only when it changes, as each call syncs the speed. */
    private static void setSprinting(LivingEntity body, boolean sprinting) {
        if (body.isSprinting() != sprinting) {
            body.setSprinting(sprinting);
        }
    }

    /** Ghasts, happy ghasts and phantoms. */
    private static boolean fliesOnItsOwnTravel(Mob mob) {
        return mob instanceof Ghast || mob instanceof HappyGhast || mob instanceof Phantom;
    }

    /** Moves the mob through its move control. Swimmers also go up and down with the view, jumping and sneaking. */
    private static void walkByMoveControl(Mob mob, PossessionInputPacket controls) {
        setSprinting(mob, false);
        // Same as in Entity.moveRelative
        float sin = Mth.sin(controls.yRot() * Mth.DEG_TO_RAD);
        float cos = Mth.cos(controls.yRot() * Mth.DEG_TO_RAD);
        double dx = controls.strafe() * cos - controls.forward() * sin;
        double dz = controls.forward() * cos + controls.strafe() * sin;
        double dy = 0;
        boolean freeMoving = mob.getMoveControl() instanceof FlyingMoveControl || fliesOnItsOwnTravel(mob)
                || mob.isNoGravity() || mob.isInWater();
        if (freeMoving) {
            dy = -Mth.sin(controls.xRot() * Mth.DEG_TO_RAD) * controls.forward()
                    + (controls.jump() ? 1 : 0) - (controls.sneak() ? 1 : 0);
        }
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        boolean moving = horizontal > 1.0E-3 || Math.abs(dy) > 1.0E-3;

        // Clear the last tick's strafing, the move control only sets forward
        mob.setXxa(0);
        mob.setYya(0);
        if (moving) {
            // Slower when sneaking. Keep the heading when going straight up or down, since the move
            // control turns towards its target
            double speed = horizontal > 1.0E-3 ? Math.min(1, horizontal) : 1;
            if (horizontal <= 1.0E-3) {
                dx = -Mth.sin(mob.getYRot() * Mth.DEG_TO_RAD) * 1.0E-3;
                dz = Mth.cos(mob.getYRot() * Mth.DEG_TO_RAD) * 1.0E-3;
            }
            if (mob.getMoveControl() instanceof SlimeMoveControlInvoker hopper) {
                hopper.creraces$setDirection((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, false);
                hopper.creraces$setWantedMovement(speed);
            } else {
                double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                mob.getMoveControl().setWantedPosition(mob.getX() + dx / length * 2, mob.getY() + dy / length * 2,
                        mob.getZ() + dz / length * 2, speed);
            }
        }
        if (controls.jump()) {
            mob.getJumpControl().jump();
        }
        mob.getMoveControl().tick();
        mob.getJumpControl().tick();
    }

    /** A possession started or ended. */
    public static void receiveSync(int spiritId, int hostId, boolean active) {
        if (active) {
            CLIENT_HOSTS.put(spiritId, hostId);
            CLIENT_SPIRITS.put(hostId, spiritId);
        } else {
            CLIENT_HOSTS.remove(spiritId, hostId);
            CLIENT_SPIRITS.remove(hostId, spiritId);
        }
    }

    /**
     * Removes possessions with entities the client no longer has, since ids are reused. The server
     * sends the nearby ones again.
     */
    public static void pruneClient(Level level) {
        CLIENT_HOSTS.entrySet().removeIf(entry -> level.getEntity(entry.getKey()) == null
                || level.getEntity(entry.getValue()) == null);
        CLIENT_SPIRITS.entrySet().removeIf(entry -> !CLIENT_HOSTS.containsKey(entry.getValue()));
    }

    /** Entity ids aren't valid in another level. */
    public static void clearClient() {
        CLIENT_HOSTS.clear();
        CLIENT_SPIRITS.clear();
    }
}
