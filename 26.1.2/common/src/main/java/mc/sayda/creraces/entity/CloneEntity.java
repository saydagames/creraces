package mc.sayda.creraces.entity;

import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.CastSource;
import mc.sayda.creraces.race.RaceIncidents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A copy of a player, from the summon_clones action. It mirrors its owner's movement around a
 * centre and looks like them, with the same size. The client moves it by itself to avoid lag,
 * everything else happens on the server.
 */
@SuppressWarnings("null")
public class CloneEntity extends LivingEntity implements OwnableEntity {
    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> OWNER =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<Vector3fc> CENTER =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> BASE_YAW =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROTATION =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> MIRROR =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.BYTE);
    /** Right, up and forward, relative to the owner's facing when cast. */
    private static final EntityDataAccessor<Vector3fc> OFFSET =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DELAY =
            SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.INT);

    /** In ticks. */
    public static final int MAX_DELAY = 100;
    /** Clones further away than this are removed. */
    private static final double MAX_DISTANCE = 96;
    private static final double DISTRACT_RANGE = 16;

    public enum Mirror { NONE, LEFT_RIGHT, FRONT_BACK }

    /** A clone's position relative to its owner. */
    public record Placement(float rotation, Mirror mirror, Vec3 offset, int delay) {
    }

    /** Server only. */
    public record Behaviour(int lifetime, double damageMultiplier, double damageToOwner, boolean copyAbilities,
            boolean copyAttacks, boolean distract, List<ActionRegistry.RaceAction> onBreak,
            List<ActionRegistry.RaceAction> onExpire) {
    }

    /** The owner's state in one tick, for clones with a delay. */
    private record Snapshot(Vec3 position, float yRot, float xRot, float headRot, float bodyRot, Pose pose) {
        static Snapshot of(Player owner) {
            return new Snapshot(owner.position(), owner.getYRot(), owner.getXRot(), owner.getYHeadRot(),
                    owner.yBodyRot, owner.getPose());
        }
    }

    private final ArrayDeque<Snapshot> history = new ArrayDeque<>();
    @Nullable
    private Behaviour behaviour;
    private int age;

    public CloneEntity(EntityType<? extends CloneEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(CENTER, new Vector3f());
        builder.define(BASE_YAW, 0f);
        builder.define(ROTATION, 0f);
        builder.define(MIRROR, (byte) 0);
        builder.define(OFFSET, new Vector3f());
        builder.define(DELAY, 0);
    }

    /** Call this before adding the clone to the level. */
    public void setup(Player owner, Vec3 center, float baseYaw, Placement placement, Behaviour behaviour,
            float health) {
        this.entityData.set(OWNER, Optional.of(EntityReference.of(owner)));
        this.entityData.set(CENTER, center.toVector3f());
        this.entityData.set(BASE_YAW, baseYaw);
        this.entityData.set(ROTATION, placement.rotation());
        this.entityData.set(MIRROR, (byte) placement.mirror().ordinal());
        this.entityData.set(OFFSET, placement.offset().toVector3f());
        this.entityData.set(DELAY, Mth.clamp(placement.delay(), 0, MAX_DELAY));
        this.behaviour = behaviour;

        AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(Math.max(1, health));
        }
        setHealth(getMaxHealth());

        follow(owner);
        RaceIncidents.copySize(owner, this);
        // Don't interpolate from the old position
        this.xo = this.xOld = getX();
        this.yo = this.yOld = getY();
        this.zo = this.zOld = getZ();
        this.yRotO = getYRot();
        this.xRotO = getXRot();
        this.yBodyRotO = this.yBodyRot;
        this.yHeadRotO = this.yHeadRot;
    }

    @Override
    public void tick() {
        super.tick();
        Player owner = owner();
        boolean server = !level().isClientSide();
        if (owner == null || !owner.isAlive() || owner.isSpectator()
                || distanceToSqr(owner) > MAX_DISTANCE * MAX_DISTANCE) {
            // Clients that don't see the owner use the server's position
            if (server) {
                vanish();
            }
            return;
        }
        follow(owner);
        if (server) {
            serverTick(owner);
        }
    }

    private void serverTick(Player owner) {
        if (behaviour == null) {
            vanish();
            return;
        }
        // The owner's size can change
        RaceIncidents.copySize(owner, this);
        age++;
        if (behaviour.lifetime() >= 0 && age >= behaviour.lifetime()) {
            runAsClone(owner, behaviour.onExpire(), null);
            vanish();
            return;
        }
        if (behaviour.distract() && age % 20 == 1) {
            for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(DISTRACT_RANGE),
                    mob -> mob.getTarget() == owner)) {
                mob.setTarget(this);
            }
        }
    }

    /** Moves the clone based on its owner's position. */
    private void follow(Player owner) {
        history.addLast(Snapshot.of(owner));
        while (history.size() > this.entityData.get(DELAY) + 1) {
            history.removeFirst();
        }
        Snapshot echo = history.peekFirst();

        Vector3fc c = this.entityData.get(CENTER);
        Vec3 center = new Vec3(c.x(), c.y(), c.z());
        double baseYaw = Math.toRadians(this.entityData.get(BASE_YAW));
        // The owner faced +Z when casting, with -X to the right
        Vec3 local = turn(echo.position().subtract(center), -baseYaw);
        local = switch (mirror()) {
            case LEFT_RIGHT -> new Vec3(-local.x, local.y, local.z);
            case FRONT_BACK -> new Vec3(local.x, local.y, -local.z);
            case NONE -> local;
        };
        local = turn(local, Math.toRadians(this.entityData.get(ROTATION)));
        Vector3fc offset = this.entityData.get(OFFSET);
        local = local.add(-offset.x(), offset.y(), offset.z());
        Vec3 position = center.add(turn(local, baseYaw));
        setPos(position.x, position.y, position.z);

        setYRot(turnYaw(echo.yRot()));
        setXRot(echo.xRot());
        this.yHeadRot = turnYaw(echo.headRot());
        this.yBodyRot = turnYaw(echo.bodyRot());
        setPose(echo.pose());
    }

    /** Rotates a vector around the vertical axis, in the direction of yaw. */
    private static Vec3 turn(Vec3 vector, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(vector.x * cos - vector.z * sin, vector.y, vector.x * sin + vector.z * cos);
    }

    private float turnYaw(float yaw) {
        float base = this.entityData.get(BASE_YAW);
        float relative = yaw - base;
        relative = switch (mirror()) {
            case LEFT_RIGHT -> -relative;
            case FRONT_BACK -> 180 - relative;
            case NONE -> relative;
        };
        return Mth.wrapDegrees(base + relative + this.entityData.get(ROTATION));
    }

    private Mirror mirror() {
        Mirror[] mirrors = Mirror.values();
        return mirrors[Mth.clamp(this.entityData.get(MIRROR), 0, mirrors.length - 1)];
    }

    /** Runs actions from this clone, with its owner as the caster. */
    public void runAsClone(Player owner, List<ActionRegistry.RaceAction> actions, @Nullable LivingEntity target) {
        if (actions.isEmpty()) {
            return;
        }
        CastSource.run(new CastSource.Replay(this, damageMultiplier()),
                () -> ActionRegistry.runChain(actions, owner, target, null, blockPosition()));
    }

    /** Runs the break actions, without loot or kill credit. */
    @Override
    public void die(DamageSource source) {
        Player owner = owner();
        if (!level().isClientSide() && owner != null && behaviour != null) {
            runAsClone(owner, behaviour.onBreak(), source.getEntity() instanceof LivingEntity attacker
                    ? attacker : null);
        }
        vanish();
    }

    private void vanish() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 8, 0.2,
                    0.4, 0.2, 0.02);
        }
        discard();
    }

    /** Passes on the owner's damage_to_owner share. */
    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        super.actuallyHurt(level, source, amount);
        Player owner = owner();
        if (owner != null && behaviour != null && behaviour.damageToOwner() > 0) {
            owner.hurtServer(level, source, (float) (amount * behaviour.damageToOwner()));
        }
    }

    /** Only takes damage from entities. */
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return super.isInvulnerableTo(level, source)
                || source.getEntity() == null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Nullable
    public Player owner() {
        UUID id = getOwnerUUID();
        return id != null ? level().getPlayerByUUID(id) : null;
    }

    public boolean isOwnedBy(Player player) {
        return player.getUUID().equals(getOwnerUUID());
    }

    @Nullable
    @Override
    public EntityReference<LivingEntity> getOwnerReference() {
        return this.entityData.get(OWNER).orElse(null);
    }

    @Nullable
    public UUID getOwnerUUID() {
        EntityReference<LivingEntity> owner = getOwnerReference();
        return owner != null ? owner.getUUID() : null;
    }

    public boolean copiesAbilities() {
        return behaviour != null && behaviour.copyAbilities();
    }

    public boolean copiesAttacks() {
        return behaviour != null && behaviour.copyAttacks();
    }

    public double damageMultiplier() {
        return behaviour != null ? behaviour.damageMultiplier() : 1.0;
    }

    @Override
    public Component getName() {
        Player owner = owner();
        return owner != null ? owner.getName() : super.getName();
    }

    @Override
    public SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    public HumanoidArm getMainArm() {
        Player owner = owner();
        return owner != null ? owner.getMainArm() : HumanoidArm.RIGHT;
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
