package mc.sayda.creraces.effect;

import mc.sayda.creraces.capability.DataUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nonnull;

/** Given by the Troll Pillar. Trolls get Speed, everyone else Slowness and Weakness. */
public class TrollCurseEffect extends MobEffect {
    private static final Identifier TROLL_RACE = Identifier.fromNamespaceAndPath("creraces", "troll");

    public TrollCurseEffect() {
        super(MobEffectCategory.NEUTRAL, 0xFF5500);
    }

    @Override
    public boolean applyEffectTick(@Nonnull ServerLevel level, @Nonnull LivingEntity entity, int amplifier) {
        boolean isTroll = entity instanceof Player player && DataUtils.getVariables(player)
                .map(vars -> TROLL_RACE.equals(vars.getRace()))
                .orElse(false);

        if (isTroll) {
            entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 2, 0, false, false));
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 2, 0, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2, 0, false, false));
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
