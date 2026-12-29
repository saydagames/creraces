package mc.sayda.creraces.entity;

import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class FloatingMoteEntity extends PathfinderMob {

    private double driftVX = 0;
    private double driftVY = 0;
    private double driftVZ = 0;
    private int driftTimer = 0;

    public FloatingMoteEntity(EntityType<? extends FloatingMoteEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 6.0f));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.getNodeEvaluator().setCanPassDoors(false);
        return nav;
    }

    @Override
    public boolean shouldDiscardFriction() { return true; }

    /** The constructor's setNoGravity(true) isn't enough, load() replaces it with the tag's value. */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    /** Motes don't use pathfinding, so they have to steer away from water. */
    private boolean waterUnderfoot() {
        BlockPos pos = blockPosition();
        return level().getFluidState(pos).is(FluidTags.WATER)
                || level().getFluidState(pos.below()).is(FluidTags.WATER);
    }

    @Override
    public void tick() {
        super.tick();

        if (--driftTimer <= 0) {
            driftTimer = 80 + random.nextInt(80);
            driftVX = (random.nextDouble() - 0.5) * 0.16;
            driftVY = (random.nextDouble() - 0.5) * 0.08;
            driftVZ = (random.nextDouble() - 0.5) * 0.16;
        }

        if (waterUnderfoot()) {
            // Up and back
            driftVY = 0.06;
            driftVX = -driftVX;
            driftVZ = -driftVZ;
        }

        Vec3 motion = getDeltaMovement();
        double newX = motion.x + (driftVX - motion.x) * 0.06;
        double newY = motion.y + (driftVY - motion.y) * 0.06 + Math.sin(tickCount * 0.05) * 0.005;
        double newZ = motion.z + (driftVZ - motion.z) * 0.06;
        setDeltaMovement(newX, newY, newZ);

        if (level().isClientSide() && level().getRandom().nextInt(12) == 0) {
            level().addParticle(ModParticles.VEIL_EMBER.get(),
                    getX() + (level().getRandom().nextDouble() - 0.5) * 0.15,
                    getY(),
                    getZ() + (level().getRandom().nextDouble() - 0.5) * 0.15,
                    0, 0.005, 0);
        }
    }

    /** Catches the mote with a glass bottle. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            level().playSound(null, blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0f, 1.2f);
            player.setItemInHand(hand,
                    ItemUtils.createFilledResult(held, player, new ItemStack(ModItems.BOTTLED_MOTE.get())));
            discard();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void checkDespawn() {
        if (!level().isClientSide() && level().isBrightOutside()) {
            this.discard();
            return;
        }
        super.checkDespawn();
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (super.isInvulnerableTo(level, source)) return true;
        return !source.is(DamageTypes.MAGIC)
                && !source.is(DamageTypes.THORNS)
                && !source.is(DamageTypes.INDIRECT_MAGIC);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isPushable() { return false; }

    @Override
    public SoundEvent getHurtSound(DamageSource source) { return null; }

    @Override
    public SoundEvent getDeathSound() { return null; }
}
