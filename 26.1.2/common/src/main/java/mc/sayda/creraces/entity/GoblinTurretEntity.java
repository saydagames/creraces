package mc.sayda.creraces.entity;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.item.Ammo;
import mc.sayda.creraces.item.TargetListItem;
import mc.sayda.creraces.item.TurretCrateItem;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModSounds;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.TargetList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.UUID;

/**
 * A Goblin's turret from a Turret Crate, basic or advanced. It shoots monsters and anything that
 * fights it or its owner, and has to be loaded with ammo.
 * <p>Anyone can load it unless the config says otherwise, but only the owner can upgrade it, pack
 * it up or give it a target list.
 */
public class GoblinTurretEntity extends TamableAnimal {
    /** One magazine. */
    public static final int CAPACITY = Ammo.MAGAZINE_ROUNDS;
    private static final double RANGE = 16;
    // In ticks
    private static final int RETARGET_INTERVAL = 10;
    // How long whoever fights the owner stays a target, in ticks
    private static final int OWNER_FIGHT_MEMORY = 200;
    private static final float BULLET_SPEED = 2.5f;
    private static final float BULLET_SPREAD = 1.0f;
    private static final float HAMMER_REPAIR = 2.0f;
    // Synced for the mad face
    private static final EntityDataAccessor<Boolean> AIMING =
            SynchedEntityData.defineId(GoblinTurretEntity.class, EntityDataSerializers.BOOLEAN);

    public enum Kind {
        BASIC(12, 20, 3.0f),
        ADVANCED(16, 10, 3.5f);

        final double health;
        final int fireInterval;
        final float damage;

        Kind(double health, int fireInterval, float damage) {
            this.health = health;
            this.fireInterval = fireInterval;
            this.damage = damage;
        }
    }

    private final TargetList targets = new TargetList();
    private int rounds;
    private int reload;

    public GoblinTurretEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes(Kind kind) {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, kind.health)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, RANGE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public static EntityType<GoblinTurretEntity> typeOf(Kind kind) {
        return switch (kind) {
            case BASIC -> ModEntities.GOBLIN_TURRET.get();
            case ADVANCED -> ModEntities.GOBLIN_TURRET_ADVANCED.get();
        };
    }

    public Kind kind() {
        return getType() == ModEntities.GOBLIN_TURRET_ADVANCED.get() ? Kind.ADVANCED : Kind.BASIC;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AIMING, false);
    }

    public boolean isAiming() {
        return entityData.get(AIMING);
    }

    /** From a Target List. */
    public TargetList targets() {
        return targets;
    }

    public int rounds() {
        return rounds;
    }

    public void setRounds(int rounds) {
        this.rounds = Math.max(0, Math.min(CAPACITY, rounds));
    }

    /** Without the taming advancement. */
    public void claim(Player owner) {
        setTame(true, false);
        setOwner(owner);
    }

    /** In all loaded worlds. */
    public static int countOwnedBy(MinecraftServer server, UUID owner) {
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            count += level.getEntities(EntityTypeTest.forClass(GoblinTurretEntity.class), turret -> {
                EntityReference<LivingEntity> turretOwner = turret.getOwnerReference();
                return turretOwner != null && owner.equals(turretOwner.getUUID());
            }).size();
        }
        return count;
    }

    // ---- Aiming and firing ----

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (reload > 0) {
            reload--;
        }
        if (tickCount % RETARGET_INTERVAL == 0 || !canShoot(getTarget())) {
            setTarget(findTarget());
        }
        LivingEntity target = getTarget();
        entityData.set(AIMING, target != null);
        if (target == null) {
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        if (reload <= 0) {
            fireAt(target);
        }
    }

    @Nullable
    private LivingEntity findTarget() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RANGE), this::canShoot)
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
    }

    private boolean canShoot(@Nullable LivingEntity entity) {
        if (entity == null || entity == this || !entity.isAlive() || entity instanceof ArmorStand) {
            return false;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (distanceToSqr(entity) > RANGE * RANGE || !hasLineOfSight(entity)) {
            return false;
        }
        if (!RaceTeamManager.canHurt(entity, this)) {
            return false;
        }
        // The target list goes first, but can't be used on friends
        Boolean listed = targets.verdict(entity.getType());
        return listed != null ? listed : isThreat(entity);
    }

    /** Monsters, and anything that fights the turret or its owner. */
    private boolean isThreat(LivingEntity entity) {
        if (entity == getLastHurtByMob()) {
            return true;
        }
        LivingEntity owner = getOwner();
        if (owner != null && (entity == owner.getLastHurtByMob() || (entity == owner.getLastHurtMob()
                && owner.tickCount - owner.getLastHurtMobTimestamp() < OWNER_FIGHT_MEMORY))) {
            return true;
        }
        // Neutral monsters like Endermen only when angry
        return entity instanceof Enemy && !(entity instanceof NeutralMob neutral && !neutral.isAngry());
    }

    private void fireAt(LivingEntity target) {
        if (rounds <= 0) {
            // Clicks and smokes when it's empty
            reload = 40;
            playSound(SoundEvents.DISPENSER_FAIL, 0.6f, 1.2f);
            ((ServerLevel) level()).sendParticles(ParticleTypes.SMOKE, getX(), getEyeY(), getZ(),
                    4, 0.1, 0.1, 0.1, 0.01);
            return;
        }
        rounds--;
        reload = kind().fireInterval;
        TurretBulletEntity bullet = new TurretBulletEntity(level(), this, kind().damage);
        double dx = target.getX() - getX();
        double dy = target.getY(0.5) - bullet.getY();
        double dz = target.getZ() - getZ();
        bullet.shoot(dx, dy, dz, BULLET_SPEED, BULLET_SPREAD);
        level().addFreshEntity(bullet);
        playSound(SoundEvents.DISPENSER_LAUNCH, 0.5f, 1.6f);
    }

    // ---- The owner's tools ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isOwnedBy(player) || !RacePassives.of(player).canControlTurrets()) {
            // Others can only load it, if the config allows it
            if (!Ammo.isAmmo(held) || !CreRacesConfig.ENTITY_TURRET_REFILL_BY_ANYONE.get()) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide()) {
                load(player, held);
            }
            return InteractionResult.SUCCESS;
        }
        boolean upgrade = held.is(ModItems.MACHINE_UPGRADE.get()) && kind() == Kind.BASIC;
        boolean packUp = held.isEmpty() && player.isShiftKeyDown();
        boolean targetList = held.is(ModItems.TARGET_LIST.get());
        if (!Ammo.isAmmo(held) && !upgrade && !targetList && !held.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            if (Ammo.isAmmo(held)) {
                load(player, held);
            } else if (upgrade) {
                upgrade(player, held);
            } else if (targetList) {
                targets.copyFrom(TargetListItem.targets(held));
                player.sendOverlayMessage(Component.translatable("msg.creraces.turret.targets_set"));
                level().playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, getSoundSource(), 1.0f, 1.0f);
            } else if (packUp) {
                packUp(player);
            } else {
                showStatus(player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private void load(Player player, ItemStack ammo) {
        int loaded = Ammo.draw(ammo, CAPACITY - rounds, player.isShiftKeyDown(), player.getAbilities().instabuild);
        if (loaded == 0) {
            player.sendOverlayMessage(Component.translatable("msg.creraces.turret.full"));
            return;
        }
        rounds += loaded;
        level().playSound(null, blockPosition(), ModSounds.COIN_PICKUP_2.get(), getSoundSource(), 1.0f, 1.2f);
        showStatus(player);
    }

    private void upgrade(Player player, ItemStack upgrade) {
        GoblinTurretEntity advanced =
                ModEntities.GOBLIN_TURRET_ADVANCED.get().create(level(), EntitySpawnReason.CONVERSION);
        if (advanced == null) {
            return;
        }
        advanced.snapTo(getX(), getY(), getZ(), getYRot(), getXRot());
        advanced.setYHeadRot(getYHeadRot());
        advanced.claim(player);
        advanced.setRounds(rounds);
        advanced.setCustomName(getCustomName());
        advanced.targets().copyFrom(targets);
        advanced.setHealth(advanced.getMaxHealth() * getHealth() / getMaxHealth());
        level().addFreshEntity(advanced);
        discard();
        if (!player.getAbilities().instabuild) {
            upgrade.shrink(1);
        }
        level().playSound(null, blockPosition(), SoundEvents.SMITHING_TABLE_USE, getSoundSource(), 1.0f, 1.0f);
    }

    /** Turns the turret back into a crate, with its rounds, name and target list. */
    private void packUp(Player player) {
        give(player, TurretCrateItem.packed(kind(), rounds, getCustomName(), targets));
        level().playSound(null, blockPosition(), ModSounds.UNLOADING.get(), getSoundSource(), 0.4f, 1.2f);
        discard();
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private void showStatus(Player player) {
        player.sendOverlayMessage(Component.translatable("msg.creraces.turret.status",
                rounds, CAPACITY, Math.round(getHealth()), Math.round(getMaxHealth())));
    }

    // ---- Damage ----

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // Hammers repair it, for the owner and allies
        if (source.getEntity() instanceof Player player && player.getMainHandItem().is(ModItems.GOBLIN_HAMMER.get())
                && !RaceTeamManager.canHurt(this, player)) {
            repair(player);
            return false;
        }
        if (ignoresDamageFrom(source)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    private void repair(Player player) {
        if (level().isClientSide() || getHealth() >= getMaxHealth()) {
            return;
        }
        heal(HAMMER_REPAIR);
        level().playSound(null, blockPosition(), SoundEvents.ANVIL_USE, getSoundSource(), 0.4f, 1.6f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, getX(), getY(0.5), getZ(), 6, 0.2, 0.2, 0.2, 0.1);
        // A short speed boost after repairing
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, false, false));
    }

    /** Machines ignore falls, drowning, suffocation, withering and magic. */
    private static boolean ignoresDamageFrom(DamageSource source) {
        return source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.WITHER) || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    public SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Rounds", rounds);
        output.store("Targets", CompoundTag.CODEC, targets.save());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setRounds(input.getIntOr("Rounds", 0));
        targets.copyFrom(TargetList.load(input.read("Targets", CompoundTag.CODEC).orElseGet(CompoundTag::new)));
    }
}
