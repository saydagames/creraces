package mc.sayda.creraces.entity;

import mc.sayda.creraces.engine.BodyManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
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
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A second body of a player, made by the split_body action. It walks about on its own, following
 * its owner or staying put, and carries its own values of some of the owner's states and
 * customizations, which swap with the owner's when they trade places. Its owner's race
 * works out its size and health from those, as it would for the owner. The owner can swap into it
 * or merge it back in. It renders as its owner and is saved with the world.
 */
@SuppressWarnings("null")
public class BodyEntity extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> FOLLOWING =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.BOOLEAN);
    /** The body's own colour for each of its owner's tinted addons, worked out by the server. */
    private static final EntityDataAccessor<CompoundTag> ADDON_TINTS =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /**
     * How a new body behaves: whether it follows its owner, how far away they get before it sets
     * off, how close it comes, and whether its owner can move into it instead of dying.
     */
    public record Behaviour(boolean following, double followStart, double followStop, boolean takesOverOnDeath) {
    }

    private final Map<ResourceLocation, Double> carriedStates = new HashMap<>();
    /** Customizations the body keeps for itself; an empty value means none is set. */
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
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, Optional.empty());
        this.entityData.define(FOLLOWING, true);
        this.entityData.define(ADDON_TINTS, new CompoundTag());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** Sets a new body up; call before adding it to the level. */
    public void setup(Player owner, Map<ResourceLocation, Double> states, Map<String, String> customizations,
            Behaviour behaviour) {
        this.entityData.set(OWNER, Optional.of(owner.getUUID()));
        this.entityData.set(FOLLOWING, behaviour.following());
        this.carriedStates.clear();
        this.carriedStates.putAll(states);
        this.carriedCustomizations.clear();
        this.carriedCustomizations.putAll(customizations);
        this.followStart = behaviour.followStart();
        this.followStop = behaviour.followStop();
        this.takesOverOnDeath = behaviour.takesOverOnDeath();
        moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
        this.yHeadRot = owner.getYHeadRot();
        this.yBodyRot = owner.yBodyRot;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            BodyManager.track(this);
            // Every second, so the owner's race and its scaling values stay current.
            if (this.tickCount % 20 == 0 && owner() instanceof ServerPlayer owner) {
                BodyManager.applyOwnerRace(this, owner);
            }
        }
    }

    /** No corpse: a body that dies bursts and is gone. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 8, 0.2, 0.4, 0.2, 0.02);
        }
        remove(RemovalReason.KILLED);
    }

    /** Gone without a death, as when merged back in or swapped out of. */
    public void vanish() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 8, 0.2, 0.4, 0.2, 0.02);
        }
        discard();
    }

    public Map<ResourceLocation, Double> carriedStates() {
        return carriedStates;
    }

    public double carriedState(ResourceLocation id) {
        return carriedStates.getOrDefault(id, 0.0);
    }

    public Map<String, String> carriedCustomizations() {
        return carriedCustomizations;
    }

    /** The body's own value of a customization it carries, or "" when it has none. */
    public String carriedCustomization(String key) {
        return carriedCustomizations.getOrDefault(key, "");
    }

    public Map<String, Integer> addonTints() {
        CompoundTag tag = this.entityData.get(ADDON_TINTS);
        Map<String, Integer> tints = new HashMap<>();
        for (String addon : tag.getAllKeys()) {
            tints.put(addon, tag.getInt(addon));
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
    public UUID getOwnerUUID() {
        return this.entityData.get(OWNER).orElse(null);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID owner = getOwnerUUID();
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putBoolean("Following", isFollowing());
        tag.putDouble("FollowStart", followStart);
        tag.putDouble("FollowStop", followStop);
        tag.putBoolean("TakesOverOnDeath", takesOverOnDeath);
        CompoundTag states = new CompoundTag();
        carriedStates.forEach((id, value) -> states.putDouble(id.toString(), value));
        tag.put("CarriedStates", states);
        CompoundTag customizations = new CompoundTag();
        carriedCustomizations.forEach(customizations::putString);
        tag.put("CarriedCustomizations", customizations);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : Optional.empty());
        this.entityData.set(FOLLOWING, tag.getBoolean("Following"));
        this.followStart = tag.getDouble("FollowStart");
        this.followStop = tag.getDouble("FollowStop");
        this.takesOverOnDeath = tag.getBoolean("TakesOverOnDeath");
        this.carriedStates.clear();
        CompoundTag states = tag.getCompound("CarriedStates");
        for (String key : states.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                this.carriedStates.put(id, states.getDouble(key));
            }
        }
        this.carriedCustomizations.clear();
        CompoundTag customizations = tag.getCompound("CarriedCustomizations");
        for (String key : customizations.getAllKeys()) {
            this.carriedCustomizations.put(key, customizations.getString(key));
        }
    }

    /** A body belongs to its owner, wherever they are, so it never despawns. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Bodies go by their owner's name. */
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
     * Follows the owner: it sets off once they are the body's followStart away and walks up to
     * within its followStop. As a tamed wolf does, from 12 blocks behind it teleports to a free spot
     * 2 to 3 blocks from them.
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
            // Like a wolf, it wades straight through water to keep up.
            this.oldWaterCost = body.getPathfindingMalus(BlockPathTypes.WATER);
            body.setPathfindingMalus(BlockPathTypes.WATER, 0.0f);
        }

        @Override
        public void stop() {
            this.owner = null;
            body.getNavigation().stop();
            body.setPathfindingMalus(BlockPathTypes.WATER, oldWaterCost);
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

        /** Ten tries at a spot up to 3 blocks around the owner, but not right next to them. */
        private void teleportNearOwner(Player owner) {
            BlockPos center = owner.blockPosition();
            for (int i = 0; i < 10; i++) {
                BlockPos pos = center.offset(between(-3, 3), between(-1, 1), between(-3, 3));
                if (Math.abs(pos.getX() - owner.getX()) < 2 && Math.abs(pos.getZ() - owner.getZ()) < 2
                        || !canStandAt(pos)) {
                    continue;
                }
                body.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, body.getYRot(), body.getXRot());
                body.getNavigation().stop();
                return;
            }
        }

        private boolean canStandAt(BlockPos pos) {
            if (WalkNodeEvaluator.getBlockPathTypeStatic(body.level(), pos.mutable()) != BlockPathTypes.WALKABLE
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
