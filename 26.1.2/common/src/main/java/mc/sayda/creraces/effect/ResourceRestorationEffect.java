package mc.sayda.creraces.effect;

import mc.sayda.creraces.engine.Resources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Restores a share of a race resource per level. Does nothing for players without it. */
public class ResourceRestorationEffect extends InstantenousMobEffect {
    private final String resource;
    private final String maxAttribute;
    private final Supplier<Double> share;

    public ResourceRestorationEffect(int color, String resource, String maxAttribute, Supplier<Double> share) {
        super(MobEffectCategory.BENEFICIAL, color);
        this.resource = resource;
        this.maxAttribute = maxAttribute;
        this.share = share;
    }

    @Override
    public void applyInstantenousEffect(ServerLevel level, @Nullable Entity source, @Nullable Entity indirectSource,
            LivingEntity target, int amplifier, double effectiveness) {
        restore(target, amplifier, effectiveness);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        restore(entity, amplifier, 1.0);
        return true;
    }

    private void restore(LivingEntity target, int amplifier, double effectiveness) {
        Resources.Resource pool = Resources.get(resource);
        double max = Resources.maxOf(target, maxAttribute);
        if (pool == null || max <= 0 || max == Double.MAX_VALUE) {
            return;
        }
        double gain = max * share.get() * (amplifier + 1) * effectiveness;
        pool.write(target, pool.read(target) + gain);
    }
}
