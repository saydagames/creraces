package mc.sayda.creraces.engine.traits;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Runs every {@code interval} ticks on the server. */
public abstract class PeriodicTrait implements TraitRegistry.RaceTrait {
    protected final ScalingValue interval;
    protected final ResourceLocation traitId;

    public PeriodicTrait(ResourceLocation traitId, ScalingValue interval) {
        this.traitId = traitId;
        this.interval = interval;
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide())
            return;

        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null)
            return;

        int currentTimer = vars.getTraitTimers().getOrDefault(traitId, 0);

        if (currentTimer <= 0) {
            if (shouldExecute(player, vars)) {
                execute(player, vars);
            }
            // Also restart if it didn't run, to check only once per interval
            int ticks = (int) interval.evaluate(player, null);
            vars.setTraitTimer(traitId, Math.max(0, ticks - 1));
        } else {
            vars.setTraitTimer(traitId, currentTimer - 1);
        }
    }

    /** Return false to skip this time. */
    protected abstract boolean shouldExecute(Player player, IPlayerVariables vars);

    protected abstract void execute(Player player, IPlayerVariables vars);
}
