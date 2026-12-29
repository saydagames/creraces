package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.race.StandInEntityTypes;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The Wither ignores undead players. They can still damage it, unlike undead mobs
@Mixin(WitherBoss.class)
public abstract class WitherBossMixin {

    // TARGETING_CONDITIONS, for the side heads
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/entity/boss/wither/WitherBoss;LIVING_ENTITY_SELECTOR:"
                    + "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions$Selector;"))
    private static TargetingConditions.Selector creraces$skipStandInFriends(TargetingConditions.Selector selector) {
        return StandInEntityTypes.excluding(selector, EntityTypeTags.WITHER_FRIENDS);
    }

    // The main target
    @ModifyExpressionValue(method = "registerGoals", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/entity/boss/wither/WitherBoss;LIVING_ENTITY_SELECTOR:"
                    + "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions$Selector;"))
    private TargetingConditions.Selector creraces$skipStandInFriendsInGoal(TargetingConditions.Selector selector) {
        return StandInEntityTypes.excluding(selector, EntityTypeTags.WITHER_FRIENDS);
    }
}
