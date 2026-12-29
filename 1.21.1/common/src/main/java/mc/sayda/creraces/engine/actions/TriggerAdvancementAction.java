package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.registry.ModTriggers;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Grants advancements with a creraces:race_event criterion for this "event". */
public class TriggerAdvancementAction implements ActionRegistry.RaceAction {
    private final String event;

    public TriggerAdvancementAction(String event) {
        this.event = event;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player instanceof ServerPlayer serverPlayer) {
            ModTriggers.RACE_EVENT.trigger(serverPlayer, event);
        }
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("trigger_advancement"),
                json -> new TriggerAdvancementAction(GsonHelper.getAsString(json, "event")));
    }
}
