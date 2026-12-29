package mc.sayda.creraces.effect;

import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Roots the target. */
public class TalonStrikeEffect extends SimpleEffect {
    public TalonStrikeEffect(MobEffectCategory category, int color) {
        super(category, color);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                Identifier.fromNamespaceAndPath("creraces", "talon_strike_speed"), -1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
