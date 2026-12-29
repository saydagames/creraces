package mc.sayda.creraces.client;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.MirrorAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Asks the server for the Mirror while a player with a race carries one, until Done uses it up (see MirrorAccess). */
public final class MirrorPrompt {
    /** Ticks between requests. */
    private static final int REQUEST_INTERVAL = 40;
    private static int cooldown;

    private MirrorPrompt() {
    }

    public static void tick(Minecraft minecraft, LocalPlayer player) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (minecraft.screen != null || !player.isAlive() || player.getAbilities().instabuild || player.isSpectator()
                || ClientAccess.isWaitingForRaceSelection || !MirrorAccess.hasMirror(player)
                || !DataUtils.getVariables(player).map(IPlayerVariables::hasChosenRace).orElse(false)) {
            return;
        }
        cooldown = REQUEST_INTERVAL;
        BoundaryHandler.sendRequestMirror(true);
    }
}
