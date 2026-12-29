package mc.sayda.creraces.mixin;

import mc.sayda.creraces.entity.ai.ServantAttackGoal;
import mc.sayda.creraces.entity.ai.ServantGoal;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the servant goals once a mob is a servant. */
@Mixin(Mob.class)
public abstract class MobGoalMixin {
    @Shadow
    public GoalSelector goalSelector;

    @Unique
    private boolean creraces$servantGoalAdded = false;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void creraces$checkServantGoal(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (mob.level().isClientSide() || creraces$servantGoalAdded)
            return;

        // Not for mobs without AI, like Remains
        if (!mob.isNoAi()
                && ((IPersistentDataAccessor) mob).creraces$getPersistentData().contains("creraces:servant_of")) {
            // Above the mob's own goals
            this.goalSelector.addGoal(0, new ServantGoal(mob));
            this.goalSelector.addGoal(0, new ServantAttackGoal(mob));
            creraces$servantGoalAdded = true;
        }
    }
}
