package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.race.StandInEntityTypes;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Pufferfish.class)
public abstract class PufferfishMixin {

    // Aquatic players don't scare pufferfish
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/entity/animal/fish/Pufferfish;SCARY_MOB:"
                    + "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions$Selector;"))
    private static TargetingConditions.Selector creraces$skipStandInSeaLife(TargetingConditions.Selector selector) {
        return StandInEntityTypes.excluding(selector, EntityTypeTags.NOT_SCARY_FOR_PUFFERFISH);
    }
}
