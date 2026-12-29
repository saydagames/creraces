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
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

/**
 * Position and rotation of a possessed mob. The spirit's client moves the mob and sends this every
 * tick (ID). If the server refuses a move it sends the real position back (CORRECTION_ID), like for
 * a ridden horse.
 */
public class PossessedBodyMovePacket {
    public static final ResourceLocation ID = CreRaces.id("possessed_body_move");
    public static final ResourceLocation CORRECTION_ID = CreRaces.id("possessed_body_correction");

    private final double x;
    private final double y;
    private final double z;
    private final float yRot;
    private final float xRot;
    private final float yHeadRot;
    private final boolean onGround;

    public PossessedBodyMovePacket(double x, double y, double z, float yRot, float xRot, float yHeadRot,
            boolean onGround) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yRot = yRot;
        this.xRot = xRot;
        this.yHeadRot = yHeadRot;
        this.onGround = onGround;
    }

    public static PossessedBodyMovePacket of(LivingEntity body) {
        return new PossessedBodyMovePacket(body.getX(), body.getY(), body.getZ(), body.getYRot(), body.getXRot(),
                body.getYHeadRot(), body.onGround());
    }

    public PossessedBodyMovePacket(FriendlyByteBuf buf) {
        this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yRot);
        buf.writeFloat(xRot);
        buf.writeFloat(yHeadRot);
        buf.writeBoolean(onGround);
    }

    /** False for NaN and infinite values. */
    public boolean isValid() {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yRot)
                && Float.isFinite(xRot) && Float.isFinite(yHeadRot)
                && Math.abs(x) < 3.0E7 && Math.abs(y) < 2.0E7 && Math.abs(z) < 3.0E7;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    public float yRot() {
        return yRot;
    }

    public float xRot() {
        return xRot;
    }

    public float yHeadRot() {
        return yHeadRot;
    }

    public boolean onGround() {
        return onGround;
    }

    /** C2S: the client moved its possessed mob. */
    public void handleMove(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> {
            if (context.get().getPlayer() instanceof ServerPlayer spirit && isValid()) {
                Possession.receiveBodyMove(spirit, this);
            }
        });
    }

    /** S2C: the server moved the mob back. */
    public void handleCorrection(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> PossessionClient.correctBody(this)));
    }
}
