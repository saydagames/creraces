package mc.sayda.creraces.client;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.mixin.ClientInputAccessor;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.PossessedBodyMovePacket;
import mc.sayda.creraces.network.PossessionInputPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The client side of possession. The spirit's client moves a possessed mob itself, like a ridden
 * horse, and sends its keys and facing for a possessed player. The possessed player's client walks
 * by those keys and blocks their own actions (see StruggleOverlay for breaking free).
 */
public final class PossessionClient {
    private static PossessionInputPacket received = PossessionInputPacket.still(0, 0);
    @Nullable
    private static PossessionInputPacket sent;
    private static boolean sprinting;

    private PossessionClient() {
    }

    public static void register() {
        ClientTickEvent.CLIENT_PRE.register(minecraft -> {
            blockActions(minecraft);
            StruggleOverlay.tick(minecraft);
        });
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            if (minecraft.level != null) {
                Possession.pruneClient(minecraft.level);
            }
            steerBody(minecraft);
            lookWithSpirit(minecraft);
        });
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> reset());
        ClientPlayerEvent.CLIENT_PLAYER_RESPAWN.register((oldPlayer, newPlayer) -> reset());
    }

    private static void reset() {
        Possession.clearClient();
        Possession.setClientMovedBody(-1);
        StruggleOverlay.reset();
        received = PossessionInputPacket.still(0, 0);
        sent = null;
        sprinting = false;
    }

    /** The server rejected a move. */
    public static void correctBody(PossessedBodyMovePacket where) {
        if (localHost() instanceof Mob body) {
            body.absSnapTo(where.x(), where.y(), where.z(), where.yRot(), where.xRot());
            body.setDeltaMovement(Vec3.ZERO);
        }
    }

    public static void receiveInput(PossessionInputPacket input) {
        received = input;
    }

    public static boolean isLocalPossessed() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Possession.isPossessed(player);
    }

    /** Null if the local player isn't possessing anyone. */
    @Nullable
    public static LivingEntity localHost() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? null : Possession.hostOf(player);
    }

    /** Uses the spirit's keys instead of the possessed player's own. */
    public static void overrideInput(ClientInput input) {
        if (!isLocalPossessed()) {
            return;
        }
        boolean sprint = received.sprint() && received.forward() > 0;
        ((ClientInputAccessor) input).creraces$setMoveVector(new Vec2(received.strafe(), received.forward()));
        input.keyPresses = new Input(received.forward() > 0, received.forward() < 0, received.strafe() > 0,
                received.strafe() < 0, received.jump(), received.sneak(), sprint);
        // Hunger and walls still stop the sprint
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.isSprinting() != sprint) {
            player.setSprinting(sprint);
        }
    }

    /** Ignores the possessed player's clicks and sprint key. */
    private static void blockActions(Minecraft minecraft) {
        if (!isLocalPossessed()) {
            return;
        }
        for (KeyMapping key : new KeyMapping[] { minecraft.options.keyAttack, minecraft.options.keyUse,
                minecraft.options.keyPickItem, minecraft.options.keyDrop, minecraft.options.keySwapOffhand,
                minecraft.options.keySprint }) {
            while (key.consumeClick()) {
            }
            key.setDown(false);
        }
    }

    /** Sends the spirit's keys and facing. They are read every tick even while the camera is elsewhere. */
    private static void steerBody(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        LivingEntity host = localHost();
        if (player == null || host == null) {
            sent = null;
            sprinting = false;
            Possession.setClientMovedBody(-1);
            return;
        }
        sprinting = sprints(minecraft, player, host);
        Vec2 move = player.input.getMoveVector();
        PossessionInputPacket controls = new PossessionInputPacket(move.x, move.y, player.input.keyPresses.jump(),
                player.input.keyPresses.shift(), sprinting, player.getYRot(), player.getXRot());
        if (!controls.equals(sent)) {
            sent = controls;
            BoundaryHandler.sendPossessionControls(controls);
        }
        if (host instanceof Mob mob) {
            // Mobs are moved here so there is no lag. They walk like a player
            Possession.setClientMovedBody(mob.getId());
            Possession.steer(mob, controls);
            BoundaryHandler.sendBodyMove(PossessedBodyMovePacket.of(mob));
        } else {
            Possession.setClientMovedBody(-1);
            // The server's own turn arrives too late for aiming
            turnTo(host, player);
        }
        // Keep the spirit at the body, for sounds and the dark screen in walls
        player.setPos(host.position());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    /** Sprinting by a player's rules: sprint key or double tap to start, until they stop, sneak or hit a wall. */
    private static boolean sprints(Minecraft minecraft, LocalPlayer player, LivingEntity body) {
        if (!player.input.hasForwardImpulse() || player.input.keyPresses.shift()
                || body.horizontalCollision && !body.minorHorizontalCollision) {
            return false;
        }
        return sprinting || minecraft.options.keySprint.isDown() || player.isSprinting();
    }

    /** Done after the tick so the camera can interpolate. */
    private static void lookWithSpirit(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player != null && isLocalPossessed()) {
            player.setYRot(received.yRot());
            player.setXRot(received.xRot());
            player.setYHeadRot(received.yRot());
        }
    }

    private static void turnTo(LivingEntity body, LocalPlayer spirit) {
        body.yRotO = spirit.yRotO;
        body.xRotO = spirit.xRotO;
        body.yHeadRotO = spirit.yRotO;
        body.yBodyRotO = spirit.yRotO;
        body.setYRot(spirit.getYRot());
        body.setXRot(spirit.getXRot());
        body.setYHeadRot(spirit.getYRot());
        body.setYBodyRot(spirit.getYRot());
    }

    /** The body's facing every frame, or null if the camera isn't a possessed body. */
    @Nullable
    public static Float viewYRot(Entity camera, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && camera != player && localHost() == camera ? player.getViewYRot(partialTick) : null;
    }

    @Nullable
    public static Float viewXRot(Entity camera, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && camera != player && localHost() == camera ? player.getViewXRot(partialTick) : null;
    }

    /** The spirit's arm isn't there. */
    public static boolean hidesHand() {
        return localHost() != null;
    }

    /** Possessing spirits are invisible. */
    public static boolean hidden(LivingEntity entity) {
        return Possession.isPossessing(entity);
    }

    /** Possessing spirits can't be targeted. */
    public static boolean unselectable(Entity entity) {
        return entity instanceof LivingEntity living && Possession.isPossessing(living);
    }
}
