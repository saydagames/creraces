package mc.sayda.creraces.client;

import dev.architectury.event.events.client.ClientTickEvent;
import mc.sayda.creraces.block.LevitationShaft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Moves the local player in a Levitation Stone's shaft. Jumping rises, sneaking sinks, and a light
 * pull keeps them in the middle.
 */
public final class LevitationClient {
    /** Blocks per tick. */
    private static final double SPEED = 0.4;
    /** The share of the distance to the middle covered each tick. Weak enough to walk out. */
    private static final double CENTERING = 0.03;

    private LevitationClient() {
    }

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            if (minecraft.player != null) {
                steer(minecraft.player);
            }
        });
    }

    private static void steer(LocalPlayer player) {
        if (player.getAbilities().flying || player.isSpectator() || player.isPassenger()) {
            return;
        }
        LevitationShaft.Ride ride = LevitationShaft.find(player);
        if (ride == null || !ride.active()) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        player.resetFallDistance();
        double rise;
        if (player.input.keyPresses.jump() && ride.canRise()) {
            rise = SPEED;
        } else if (player.input.keyPresses.shift()) {
            rise = -SPEED;
        } else {
            rise = 0;
        }
        double toMiddleX = ride.stone().getX() + 0.5 - player.getX();
        double toMiddleZ = ride.stone().getZ() + 0.5 - player.getZ();
        player.setDeltaMovement(motion.x + toMiddleX * CENTERING, rise, motion.z + toMiddleZ * CENTERING);
    }
}
