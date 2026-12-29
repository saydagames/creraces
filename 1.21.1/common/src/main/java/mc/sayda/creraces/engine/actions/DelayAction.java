package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.CastSource;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.Scheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Runs its actions after "duration" ticks. The caster and target are found again by UUID. If the
 * caster is gone the actions don't run, if the target is gone it's null. Clones also have to still
 * exist. A Spell Stone's fake player isn't in any list, so it's used as is.
 */
public class DelayAction implements ActionRegistry.RaceAction {
    public static final ResourceLocation ID = CreRaces.id("delay");

    private final ScalingValue ticks;
    private final List<ActionRegistry.RaceAction> actions;

    public DelayAction(ScalingValue ticks, List<ActionRegistry.RaceAction> actions) {
        this.ticks = ticks;
        this.actions = actions;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        int delay = Math.max(1, (int) ticks.evaluate(player, target, slot, interactPos));
        runLater(capped(delay), player, target, slot, interactPos, actions);
        return true;
    }

    /** The config's longest delay, if it's above 0. */
    static int capped(int delay) {
        int maxDelay = CreRacesConfig.DELAY_ACTION_MAX_TICKS.get();
        return maxDelay > 0 ? Math.min(delay, maxDelay) : delay;
    }

    /** Doesn't run if the caster is gone by then. */
    static void runLater(int delay, Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos, List<ActionRegistry.RaceAction> actions) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        UUID playerId = player.getUUID();
        boolean listed = server.getPlayerList().getPlayer(playerId) == player;
        UUID targetId = target != null ? target.getUUID() : null;
        BlockPos pos = interactPos != null ? interactPos.immutable() : null;
        EventContext event = EventContext.current();
        CastSource.Replay replay = CastSource.current();
        ResourceLocation used = IdRef.used();
        boolean castAlive = player.isAlive();

        Scheduler.delay(delay, () -> {
            Player delayedPlayer = listed ? server.getPlayerList().getPlayer(playerId) : player;
            if (delayedPlayer == null || replay != null && replay.source().isRemoved()) {
                return;
            }
            // Dying cancels delays, except for ones started by the death (on_death)
            if (castAlive && (delayedPlayer != player || !delayedPlayer.isAlive())) {
                return;
            }
            LivingEntity delayedTarget = null;
            if (targetId != null && delayedPlayer.level() instanceof ServerLevel level
                    && level.getEntity(targetId) instanceof LivingEntity living) {
                delayedTarget = living;
            }
            LivingEntity finalTarget = delayedTarget;
            CastSource.run(replay, () -> event.run(() -> IdRef.whileUsing(used,
                    () -> ActionRegistry.runChain(actions, delayedPlayer, finalTarget, slot, pos))));
        });
    }

    public static void register() {
        ActionRegistry.register(ID, json -> new DelayAction(
                ScalingValue.fromJson(json, "duration", 20.0),
                ActionRegistry.listFromJson(json, "actions")));
    }
}
