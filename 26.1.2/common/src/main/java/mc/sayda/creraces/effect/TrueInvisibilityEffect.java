package mc.sayda.creraces.effect;

import mc.sayda.creraces.capability.DataUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nonnull;

/**
 * Hides the model, the name tag and the entity from mobs (see ModMobEffects.isInvisible). Uses mana
 * for players and ends without any.
 */
public class TrueInvisibilityEffect extends MobEffect {
    private static final double MANA_PER_TICK = 2.0;

    public TrueInvisibilityEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(@Nonnull ServerLevel level, @Nonnull LivingEntity entity, int amplifier) {
        if (!(entity instanceof Player player)) return true;

        DataUtils.getVariables(player).ifPresent(vars -> {
            double mana = vars.getMana();
            if (mana < MANA_PER_TICK) {
                // Can also be camouflage, which extends this
                player.removeEffect(level.registryAccess()
                        .lookupOrThrow(Registries.MOB_EFFECT).wrapAsHolder(this));
            } else {
                vars.setMana(mana - MANA_PER_TICK);
            }
        });
        return true;
    }
}
