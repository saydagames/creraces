package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.race.RaceIncidents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Updates the caster's race modifiers and size right away. Use it after changing a state they
 * depend on, for example before healing to full.
 */
public class RefreshStatsAction implements ActionRegistry.RaceAction {
    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player instanceof ServerPlayer serverPlayer) {
            RaceIncidents.refreshStats(serverPlayer);
        }
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("refresh_stats"), json -> new RefreshStatsAction());
    }
}
