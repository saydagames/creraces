package mc.sayda.creraces.entity;

import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

/** A poison emitter that follows its owner and can be ridden. Otherwise works like {@link PoisonEmitterEntity}. */
@SuppressWarnings("null")
public class PoisonEmitterMobileEntity extends TamableAnimal {

    private int ticksAlive = 0;

    public PoisonEmitterMobileEntity(EntityType<? extends PoisonEmitterMobileEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    @Override
    public float maxUpStep() {
        return 0.6f;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, CreRacesConfig.ENTITY_POISON_EMITTER_MOBILE_MOVEMENT_SPEED.get())
                .add(Attributes.MAX_HEALTH, CreRacesConfig.ENTITY_POISON_EMITTER_MOBILE_MAX_HEALTH.get())
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.ATTACK_DAMAGE, 0.0)
                .add(Attributes.FOLLOW_RANGE, CreRacesConfig.ENTITY_POISON_EMITTER_FOLLOW_RANGE.get());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new FollowOwnerGoal(this, 1.0, 10.0f, 2.0f));
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
    }

    @Override
    public void baseTick() {
        super.baseTick();
        if (this.level().isClientSide())
            return;

        ticksAlive++;
        PoisonEmitterEntity.pulseVenom(this, ticksAlive);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide() && this.isOwnedBy(player)) {
            player.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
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
}
