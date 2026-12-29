package mc.sayda.creraces.mixin;

import mc.sayda.creraces.faith.Believers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Babies can get their parents' faith, and believers can lose theirs. */
@Mixin(Villager.class)
public abstract class VillagerMixin {
    // The full descriptor, as there is also a bridge method that returns AgeableMob
    @Inject(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/villager/Villager;",
            at = @At("RETURN"))
    private void creraces$inheritFaith(ServerLevel level, AgeableMob partner, CallbackInfoReturnable<Villager> cir) {
        Villager child = cir.getReturnValue();
        if (child != null) {
            Believers.inherit(child, (Villager) (Object) this, partner, level.getRandom());
        }
    }

    /** Checks if a believer still likes its owner. */
    @Inject(method = "onReputationEventFrom(Lnet/minecraft/world/entity/ai/village/ReputationEventType;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("RETURN"))
    private void creraces$reconsiderFaith(ReputationEventType type, Entity target, CallbackInfo ci) {
        Believers.renounceIfSoured((Villager) (Object) this);
    }
}
