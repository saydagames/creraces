package mc.sayda.creraces.power;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.TraitDispatch;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;

/**
 * Runs on_power_lost and on_power_gained when a player's item powers change. The last known ones
 * are saved, so rejoining doesn't run them, but losing the items on death does.
 */
public final class ItemPowerTracker {
    private ItemPowerTracker() {
    }

    /** Every server tick. */
    public static void tick(ServerPlayer player) {
        if (!player.isAlive()) {
            return;
        }
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null || !vars.hasChosenRace() && !TraitDispatch.reachesPlayersWithoutRace()) {
            return;
        }
        Set<ResourceLocation> held = vars.getHeldItemPowers();
        Set<ResourceLocation> now = ItemPowers.granted(player);
        if (now.equals(held)) {
            return;
        }
        Set<ResourceLocation> lost = new HashSet<>(held);
        lost.removeAll(now);
        Set<ResourceLocation> gained = new HashSet<>(now);
        gained.removeAll(held);
        // Before the actions, which can change equipment
        held.clear();
        held.addAll(now);
        for (ResourceLocation power : lost) {
            TraitDispatch.runVoid("onPowerLost", player, trait -> trait.onPowerLost(player, power));
        }
        for (ResourceLocation power : gained) {
            TraitDispatch.runVoid("onPowerGained", player, trait -> trait.onPowerGained(player, power));
        }
    }
}
