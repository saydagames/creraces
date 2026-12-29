package mc.sayda.creraces.mixin;

import mc.sayda.creraces.registry.ModAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// creraces:jump_strength, like generic.jump_strength in 1.21
@Mixin(LivingEntity.class)
public abstract class LivingEntityJumpMixin {

    @ModifyConstant(method = "getJumpPower", constant = @Constant(floatValue = 0.42F))
    private float creraces$jumpStrength(float strength) {
        if ((Object) this instanceof Player player) {
            AttributeInstance jump = player.getAttribute(ModAttributes.JUMP_STRENGTH.get());
            if (jump != null) {
                return (float) jump.getValue();
            }
        }
        return strength;
    }
}
