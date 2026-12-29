package mc.sayda.creraces.effect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Turns trolls to stone in sunlight. Also blocks attacking and interacting (PlayerMixin) and
 * jumping (LivingEntityMixin).
 */
public class FrozenEffect extends SimpleEffect {
    public FrozenEffect(MobEffectCategory category, int color) {
        super(category, color);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath("creraces", "frozen_speed"), -1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
