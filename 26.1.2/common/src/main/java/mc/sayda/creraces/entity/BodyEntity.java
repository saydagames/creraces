package mc.sayda.creraces.entity;

import com.mojang.serialization.Codec;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.registry.ModDataSerializers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A second body of a player, from the split_body action. It follows its owner or stays, and has its
 * own values for some of their states and customizations, which decide its size and health through
 * the owner's race. The owner can swap places or merge with it. Looks like its owner and is saved
 * with the world.
 */
@SuppressWarnings("null")
public class BodyEntity extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> OWNER =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<Boolean> FOLLOWING =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.BOOLEAN);
    /** Calculated on the server. */
    private static final EntityDataAccessor<CompoundTag> ADDON_TINTS =
            SynchedEntityData.defineId(BodyEntity.class, ModDataSerializers.COMPOUND_TAG);
    private static final Codec<Map<Identifier, Double>> STATES_CODEC =
            Codec.unboundedMap(Identifier.CODEC, Codec.DOUBLE);
    private static final Codec<Map<String, String>> CUSTOMIZATIONS_CODEC =
            Codec.unboundedMap(Codec.STRING, Codec.STRING);

    /**
     * Whether and from what distance the body follows its owner, how close it gets, and whether the
     * owner can move into it when dying.
     */
    public record Behaviour(boolean following, double followStart, double followStop, boolean takesOverOnDeath) {
    }

    private final Map<Identifier, Double> carriedStates = new HashMap<>();
    /** Customizations of the body itself, empty for none. */
    private final Map<String, String> carriedCustomizations = new HashMap<>();
    private double followStart = 3;
    private double followStop = 1;
    private boolean takesOverOnDeath;

    public BodyEntity(EntityType<? extends BodyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(FOLLOWING, true);
        builder.define(ADDON_TINTS, new CompoundTag());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** Call this before adding the body to the level. */
    public void setup(Player owner, Map<Identifier, Double> states, Map<String, String> customizations,
            Behaviour behaviour) {
        this.entityData.set(OWNER, Optional.of(EntityReference.of(owner)));
        this.entityData.set(FOLLOWING, behaviour.following());
        this.carriedStates.clear();
        this.carriedStates.putAll(states);
        this.carriedCustomizations.clear();
        this.carriedCustomizations.putAll(customizations);
        this.followStart = behaviour.followStart();
        this.followStop = behaviour.followStop();
        this.takesOverOnDeath = behaviour.takesOverOnDeath();
        snapTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
        this.yHeadRot = owner.getYHeadRot();
        this.yBodyRot = owner.yBodyRot;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            BodyManager.track(this);
            // Every second, since the race's values can change
            if (this.tickCount % 20 == 0 && owner() instanceof ServerPlayer owner) {
                BodyManager.applyOwnerRace(this, owner);
            }
        }
    }

    /** Disappears right away. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 8, 0.2,
                    0.4, 0.2, 0.02);
        }
        remove(RemovalReason.KILLED);
    }

    /** Removes the body without a death, e.g. when merging. */
    public void vanish() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 8, 0.2,
                    0.4, 0.2, 0.02);
        }
        discard();
    }

    public Map<Identifier, Double> carriedStates() {
        return carriedStates;
    }

    public double carriedState(Identifier id) {
        return carriedStates.getOrDefault(id, 0.0);
    }

    public Map<String, String> carriedCustomizations() {
        return carriedCustomizations;
    }

    /** Empty if the body doesn't have it. */
    public String carriedCustomization(String key) {
        return carriedCustomizations.getOrDefault(key, "");
    }

    public Map<String, Integer> addonTints() {
        CompoundTag tag = this.entityData.get(ADDON_TINTS);
        Map<String, Integer> tints = new HashMap<>();
        for (String addon : tag.keySet()) {
            tints.put(addon, tag.getIntOr(addon, 0));
        }
        return tints;
    }

    public void setAddonTints(Map<String, Integer> tints) {
        CompoundTag tag = new CompoundTag();
        tints.forEach(tag::putInt);
        this.entityData.set(ADDON_TINTS, tag);
    }

    public boolean takesOverOnDeath() {
        return takesOverOnDeath;
    }

    public boolean isFollowing() {
        return this.entityData.get(FOLLOWING);
    }

    public void setFollowing(boolean following) {
        this.entityData.set(FOLLOWING, following);
        if (!following) {
            getNavigation().stop();
        }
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

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        EntityReference.store(getOwnerReference(), output, "Owner");
        output.putBoolean("Following", isFollowing());
        output.putDouble("FollowStart", followStart);
        output.putDouble("FollowStop", followStop);
        output.putBoolean("TakesOverOnDeath", takesOverOnDeath);
        output.store("CarriedStates", STATES_CODEC, carriedStates);
        output.store("CarriedCustomizations", CUSTOMIZATIONS_CODEC, carriedCustomizations);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(OWNER, Optional.ofNullable(EntityReference.read(input, "Owner")));
        this.entityData.set(FOLLOWING, input.getBooleanOr("Following", false));
        this.followStart = input.getDoubleOr("FollowStart", 0.0);
        this.followStop = input.getDoubleOr("FollowStop", 0.0);
        this.takesOverOnDeath = input.getBooleanOr("TakesOverOnDeath", false);
        this.carriedStates.clear();
        input.read("CarriedStates", STATES_CODEC).ifPresent(this.carriedStates::putAll);
        this.carriedCustomizations.clear();
        input.read("CarriedCustomizations", CUSTOMIZATIONS_CODEC).ifPresent(this.carriedCustomizations::putAll);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public Component getName() {
        Player owner = owner();
        return owner != null ? owner.getName() : super.getName();
    }

    @Override
    public HumanoidArm getMainArm() {
        Player owner = owner();
        return owner != null ? owner.getMainArm() : HumanoidArm.RIGHT;
    }

    @Override
    public SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    public SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    /**
     * Starts to follow when the owner is followStart away, until within followStop. From 12 blocks
     * it teleports to them, like a wolf.
     */
    private static final class FollowOwnerGoal extends Goal {
        private static final double TELEPORT_DISTANCE = 12;

        private final BodyEntity body;
        @Nullable
        private Player owner;
        private int timeToRecalcPath;
        private float oldWaterCost;

        FollowOwnerGoal(BodyEntity body) {
            this.body = body;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player found = body.owner();
            if (!body.isFollowing() || found == null || found.isSpectator()
                    || body.distanceToSqr(found) < body.followStart * body.followStart) {
                return false;
            }
            this.owner = found;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return body.isFollowing() && owner != null && owner.isAlive() && owner.level() == body.level()
                    && !body.getNavigation().isDone()
                    && body.distanceToSqr(owner) > body.followStop * body.followStop;
        }

        @Override
        public void start() {
            this.timeToRecalcPath = 0;
            // Walk through water, like wolves do
            this.oldWaterCost = body.getPathfindingMalus(PathType.WATER);
            body.setPathfindingMalus(PathType.WATER, 0.0f);
        }

        @Override
        public void stop() {
            this.owner = null;
            body.getNavigation().stop();
            body.setPathfindingMalus(PathType.WATER, oldWaterCost);
        }

        @Override
        public void tick() {
            if (owner == null) {
                return;
            }
            body.getLookControl().setLookAt(owner, 10.0f, body.getMaxHeadXRot());
            if (--timeToRecalcPath > 0) {
                return;
            }
            timeToRecalcPath = adjustedTickDelay(10);
            if (body.distanceToSqr(owner) >= TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
                teleportNearOwner(owner);
            } else {
                body.getNavigation().moveTo(owner, 1.0);
            }
        }

        /** Tries ten spots within 3 blocks, but not right next to the owner. */
        private void teleportNearOwner(Player owner) {
            BlockPos center = owner.blockPosition();
            for (int i = 0; i < 10; i++) {
                BlockPos pos = center.offset(between(-3, 3), between(-1, 1), between(-3, 3));
                if (Math.abs(pos.getX() - owner.getX()) < 2 && Math.abs(pos.getZ() - owner.getZ()) < 2
                        || !canStandAt(pos)) {
                    continue;
                }
                body.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, body.getYRot(), body.getXRot());
                body.getNavigation().stop();
                return;
            }
        }

        private boolean canStandAt(BlockPos pos) {
            if (WalkNodeEvaluator.getPathTypeStatic(body, pos) != PathType.WALKABLE
                    || body.level().getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
                return false;
            }
            return body.level().noCollision(body, body.getBoundingBox().move(pos.subtract(body.blockPosition())));
        }

        private int between(int min, int max) {
            return body.getRandom().nextInt(max - min + 1) + min;
        }
    }
}
