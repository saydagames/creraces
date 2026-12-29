package mc.sayda.creraces.entity;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The pillar from the Troll Pillar ability. Gives Troll's Curse to everyone in range until its
 * lifetime is over (30 seconds by default). Can only be damaged directly.
 */
public class TrollPillarEntity extends TamableAnimal {

    private int ticksAlive = 0;

    public TrollPillarEntity(EntityType<TrollPillarEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setNoAi(true);
    }

    @Override
    public float maxUpStep() {
        return 0.6f;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.MAX_HEALTH, CreRacesConfig.ENTITY_TROLL_PILLAR_MAX_HEALTH.get())
                .add(Attributes.ARMOR, CreRacesConfig.ENTITY_TROLL_PILLAR_ARMOR.get())
                .add(Attributes.ATTACK_DAMAGE, 0.0)
                .add(Attributes.FOLLOW_RANGE, CreRacesConfig.ENTITY_TROLL_PILLAR_FOLLOW_RANGE.get())
                .add(Attributes.KNOCKBACK_RESISTANCE, CreRacesConfig.ENTITY_TROLL_PILLAR_KNOCKBACK_RES.get());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (ignoresDamageFrom(source)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    /** Only direct hits do damage. */
    private static boolean ignoresDamageFrom(DamageSource source) {
        return source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.FALL)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.LIGHTNING_BOLT)
                || source.is(DamageTypes.EXPLOSION) || source.is(DamageTypes.PLAYER_EXPLOSION)
                || source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)
                || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.TRIDENT)
                || source.getDirectEntity() instanceof AbstractArrow
                || source.getDirectEntity() instanceof AbstractThrownPotion
                || source.getDirectEntity() instanceof AreaEffectCloud;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public void baseTick() {
        super.baseTick();
        if (this.level().isClientSide())
            return;

        ticksAlive++;

        if (ticksAlive % Math.max(1, CreRacesConfig.ENTITY_TROLL_PILLAR_PULSE_INTERVAL.get()) == 0) {
            if (!pulseCurse()) {
                return;
            }
        }

        if (ticksAlive >= CreRacesConfig.ENTITY_TROLL_PILLAR_LIFETIME_TICKS.get()) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.STONE_BREAK,
                    SoundSource.NEUTRAL, 1.0f, 1.0f);
            this.discard();
        } else if (ticksAlive % 2 == 0) {
            spawnMistParticles();
        }
    }

    /**
     * Curses enemies in range and players of the owner's race, since it speeds up trolls. Returns
     * false if the pillar was removed.
     */
    private boolean pulseCurse() {
        var curseEffect = ModMobEffects.TROLL_CURSE;
        if (curseEffect == null) {
            return true;
        }
        LivingEntity owner = getOwner();
        // Disappears when the owner dies or logs out
        if (owner instanceof Player player && (!player.isAlive() || !this.level().players().contains(player))) {
            this.discard();
            return false;
        }

        Identifier ownerRace = owner instanceof Player ownerPlayer ? RaceUtils.raceOf(ownerPlayer) : null;
        double radius = CreRacesConfig.ENTITY_TROLL_PILLAR_CURSE_RADIUS.get();
        List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(radius),
                e -> e != this && (owner == null || RaceTeamManager.canHurt(e, owner) || isOfRace(e, ownerRace)));
        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(curseEffect,
                    CreRacesConfig.ENTITY_TROLL_PILLAR_CURSE_DURATION.get(), 0, true, true));
        }
        return true;
    }

    private void spawnMistParticles() {
        ServerLevel serverLevel = (ServerLevel) this.level();
        double px = this.getX() + (this.random.nextDouble() - 0.5) * 1.5;
        double py = this.getY() + this.random.nextDouble() * 2.5;
        double pz = this.getZ() + (this.random.nextDouble() - 0.5) * 1.5;
        serverLevel.sendParticles(ParticleTypes.CLOUD, px, py, pz, 1, 0.0, 0.05, 0.0, 0.0);
        if (this.random.nextDouble() < 0.3) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, px, py, pz, 1, 0.0, 0.02, 0.0, 0.0);
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("TicksAlive", this.ticksAlive);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.ticksAlive = input.getIntOr("TicksAlive", 0);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    // Skip feeding and breeding
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    private static boolean isOfRace(LivingEntity entity, @Nullable Identifier race) {
        return race != null && entity instanceof Player player && race.equals(RaceUtils.raceOf(player));
    }
}
