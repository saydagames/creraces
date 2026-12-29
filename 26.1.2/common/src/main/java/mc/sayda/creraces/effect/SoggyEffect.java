package mc.sayda.creraces.effect;

import net.minecraft.world.effect.MobEffectCategory;

/** A marker for wet fairies. Blocks flight through blocked_by_effects and stops Fairy Dust. */
public class SoggyEffect extends SimpleEffect {
    public SoggyEffect() {
        super(MobEffectCategory.HARMFUL, 0x4682B4);
    }
}
