package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.render.AnimationHandler;
import mc.sayda.creraces.client.render.BeamRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * S2C: a beam to draw. A held beam follows its caster's view until stopped, and comes again every
 * second while it lasts; a flash is a beam fired once, shown briefly where it was fired.
 */
public class SyncBeamPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "sync_beam");

    private enum Kind {
        HELD, STOP, FLASH
    }

    private final Kind kind;
    private final UUID playerId;
    private final Vec3 start;
    private final Vec3 end;
    private final int color;
    private final float radius;
    private final float length;
    private final float yaw;
    private final float pitch;
    private final boolean pierceBlocks;

    private SyncBeamPacket(Kind kind, UUID playerId, Vec3 start, Vec3 end, int color, float radius, float length,
            float yaw, float pitch, boolean pierceBlocks) {
        this.kind = kind;
        this.playerId = playerId;
        this.start = start;
        this.end = end;
        this.color = color;
        this.radius = radius;
        this.length = length;
        this.yaw = yaw;
        this.pitch = pitch;
        this.pierceBlocks = pierceBlocks;
    }

    /** A held beam: {@code length} along the player's view turned by {@code yaw} and {@code pitch}. */
    public static SyncBeamPacket held(UUID playerId, int color, float radius, float length, float yaw, float pitch,
            boolean pierceBlocks) {
        return new SyncBeamPacket(Kind.HELD, playerId, Vec3.ZERO, Vec3.ZERO, color, radius, length, yaw, pitch,
                pierceBlocks);
    }

    public static SyncBeamPacket stop(UUID playerId) {
        return new SyncBeamPacket(Kind.STOP, playerId, Vec3.ZERO, Vec3.ZERO, 0, 0, 0, 0, 0, false);
    }

    /** A beam fired once from {@code start} to {@code end}. */
    public static SyncBeamPacket flash(Vec3 start, Vec3 end, int color, float radius) {
        return new SyncBeamPacket(Kind.FLASH, new UUID(0, 0), start, end, color, radius, 0, 0, 0, false);
    }

    public SyncBeamPacket(FriendlyByteBuf buf) {
        this.kind = buf.readEnum(Kind.class);
        if (this.kind == Kind.FLASH) {
            this.playerId = new UUID(0, 0);
            this.start = readVec3(buf);
            this.end = readVec3(buf);
        } else {
            this.playerId = buf.readUUID();
            this.start = Vec3.ZERO;
            this.end = Vec3.ZERO;
        }
        boolean drawn = this.kind != Kind.STOP;
        this.color = drawn ? buf.readInt() : 0;
        this.radius = drawn ? buf.readFloat() : 0;
        boolean held = this.kind == Kind.HELD;
        this.length = held ? buf.readFloat() : 0;
        this.yaw = held ? buf.readFloat() : 0;
        this.pitch = held ? buf.readFloat() : 0;
        this.pierceBlocks = held && buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(this.kind);
        if (this.kind == Kind.FLASH) {
            writeVec3(buf, this.start);
            writeVec3(buf, this.end);
        } else {
            buf.writeUUID(this.playerId);
        }
        if (this.kind != Kind.STOP) {
            buf.writeInt(this.color);
            buf.writeFloat(this.radius);
        }
        if (this.kind == Kind.HELD) {
            buf.writeFloat(this.length);
            buf.writeFloat(this.yaw);
            buf.writeFloat(this.pitch);
            buf.writeBoolean(this.pierceBlocks);
        }
    }

    private static Vec3 readVec3(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static void writeVec3(FriendlyByteBuf buf, Vec3 vec) {
        buf.writeDouble(vec.x);
        buf.writeDouble(vec.y);
        buf.writeDouble(vec.z);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> {
            switch (this.kind) {
                case HELD -> {
                    BeamRenderer.hold(this.playerId, this.color, this.radius, this.length, this.yaw, this.pitch,
                            this.pierceBlocks);
                    AnimationHandler.setBeamCasting(this.playerId, true);
                }
                case STOP -> {
                    BeamRenderer.release(this.playerId);
                    AnimationHandler.setBeamCasting(this.playerId, false);
                }
                case FLASH -> BeamRenderer.flash(this.start, this.end, this.color, this.radius);
            }
        }));
    }
}
