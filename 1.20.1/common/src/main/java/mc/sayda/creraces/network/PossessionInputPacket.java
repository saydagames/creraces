package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.PossessionClient;
import mc.sayda.creraces.engine.Possession;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.function.Supplier;

/**
 * Movement keys, sprinting and rotation of a possessing spirit. The client sends them when they
 * change (CONTROL_ID), and the server passes them on to a possessed player's client (ID), which
 * uses them instead of its own.
 */
public class PossessionInputPacket {
    public static final ResourceLocation ID = CreRaces.id("possession_input");
    public static final ResourceLocation CONTROL_ID = CreRaces.id("possession_control");

    private final float strafe;
    private final float forward;
    private final boolean jump;
    private final boolean sneak;
    private final boolean sprint;
    private final float yRot;
    private final float xRot;

    public PossessionInputPacket(float strafe, float forward, boolean jump, boolean sneak, boolean sprint, float yRot,
            float xRot) {
        this.strafe = strafe;
        this.forward = forward;
        this.jump = jump;
        this.sneak = sneak;
        this.sprint = sprint;
        this.yRot = yRot;
        this.xRot = xRot;
    }

    /** No keys held. */
    public static PossessionInputPacket still(float yRot, float xRot) {
        return new PossessionInputPacket(0, 0, false, false, false, yRot, xRot);
    }

    public PossessionInputPacket(FriendlyByteBuf buf) {
        // Clients can send anything
        this.strafe = Mth.clamp(finite(buf.readFloat()), -1f, 1f);
        this.forward = Mth.clamp(finite(buf.readFloat()), -1f, 1f);
        this.jump = buf.readBoolean();
        this.sneak = buf.readBoolean();
        this.sprint = buf.readBoolean();
        this.yRot = Mth.wrapDegrees(finite(buf.readFloat()));
        this.xRot = Mth.clamp(finite(buf.readFloat()), -90f, 90f);
    }

    private static float finite(float value) {
        return Float.isFinite(value) ? value : 0f;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(strafe);
        buf.writeFloat(forward);
        buf.writeBoolean(jump);
        buf.writeBoolean(sneak);
        buf.writeBoolean(sprint);
        buf.writeFloat(yRot);
        buf.writeFloat(xRot);
    }

    public float strafe() {
        return strafe;
    }

    public float forward() {
        return forward;
    }

    public boolean jump() {
        return jump;
    }

    public boolean sneak() {
        return sneak;
    }

    public boolean sprint() {
        return sprint;
    }

    public float yRot() {
        return yRot;
    }

    public float xRot() {
        return xRot;
    }

    /** C2S: the spirit's keys. */
    public void handleControls(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> {
            if (context.get().getPlayer() instanceof ServerPlayer spirit) {
                Possession.receiveControls(spirit, this);
            }
        });
    }

    /** S2C: the keys for a possessed player. */
    public void handle(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> PossessionClient.receiveInput(this)));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PossessionInputPacket input && input.strafe == strafe && input.forward == forward
                && input.jump == jump && input.sneak == sneak && input.sprint == sprint && input.yRot == yRot
                && input.xRot == xRot;
    }

    @Override
    public int hashCode() {
        int hash = Float.hashCode(strafe);
        hash = hash * 31 + Float.hashCode(forward);
        hash = hash * 31 + Boolean.hashCode(jump);
        hash = hash * 31 + Boolean.hashCode(sneak);
        hash = hash * 31 + Boolean.hashCode(sprint);
        hash = hash * 31 + Float.hashCode(yRot);
        return hash * 31 + Float.hashCode(xRot);
    }
}
