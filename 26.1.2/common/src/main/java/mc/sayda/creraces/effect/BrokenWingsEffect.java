package mc.sayda.creraces.effect;

import net.minecraft.world.effect.MobEffectCategory;

/**
 * Given to fairies that stay too long in a biome of the wrong temperature. Blocks flight through
 * blocked_by_effects and is cured by fairy source.
 */
public class BrokenWingsEffect extends SimpleEffect {
    public BrokenWingsEffect() {
        super(MobEffectCategory.HARMFUL, 0x9B4F96);
    }
}
