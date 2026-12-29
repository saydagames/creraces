package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Runs its actions "times" times, "interval" ticks apart. "anchor" is found once at the start and
 * is the interacted block for every run, to keep it in place while the caster moves. Stops if the
 * caster leaves the dimension.
 */
public class RepeatAction implements ActionRegistry.RaceAction {
    private final ScalingValue times;
    private final ScalingValue interval;
    @Nullable
    private final Position anchor;
    private final List<ActionRegistry.RaceAction> actions;

    private RepeatAction(ScalingValue times, ScalingValue interval, @Nullable Position anchor,
            List<ActionRegistry.RaceAction> actions) {
        this.times = times;
        this.interval = interval;
        this.anchor = anchor;
        this.actions = actions;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        BlockPos pos = interactPos;
        if (anchor != null) {
            pos = anchor.resolveBlock(player, target, slot, interactPos);
            if (pos == null) {
                return false;
            }
        }
        int count = (int) times.evaluate(player, target, slot, interactPos);
        int gap = DelayAction.capped(Math.max(1, (int) interval.evaluate(player, target, slot, interactPos)));
        return count <= 0 || run(player.level(), gap, count).execute(player, target, slot, pos);
    }

    /** Queues the next run as long as there are any {@code left} and the caster is in {@code level}. */
    private ActionRegistry.RaceAction run(Level level, int gap, int left) {
        return (player, target, slot, pos) -> {
            if (player.level() != level) {
                return false;
            }
            ActionRegistry.runChain(actions, player, target, slot, pos);
            if (left > 1) {
                DelayAction.runLater(gap, player, target, slot, pos, List.of(run(level, gap, left - 1)));
            }
            return true;
        };
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("repeat"), json -> new RepeatAction(
                ScalingValue.fromJson(json, "times", 1.0),
                ScalingValue.fromJson(json, "interval", 20.0),
                json.has("anchor") ? Position.fromJson(json, "anchor", Position.of(Position.Source.SELF)) : null,
                ActionRegistry.listFromJson(json, "actions")));
    }
}
