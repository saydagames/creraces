package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.SocialPassivesHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/** Mobs don't target players they respect. Also covers goats and fleeing (AvoidEntityGoal). */
@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsMixin {
    @Shadow
    @Final
    private boolean isCombat;

    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void creraces$skipRespectedPlayers(ServerLevel level, @Nullable LivingEntity attacker, LivingEntity target,
            CallbackInfoReturnable<Boolean> cir) {
        if (this.isCombat && attacker instanceof Mob mob && target instanceof Player player
                && SocialPassivesHelper.isRespectedBy(player, mob)) {
            cir.setReturnValue(false);
        }
    }
}
