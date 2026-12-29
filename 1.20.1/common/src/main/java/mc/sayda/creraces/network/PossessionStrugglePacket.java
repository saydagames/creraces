package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.StruggleOverlay;
import mc.sayda.creraces.engine.Possession;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.function.Supplier;

/** S2C: a possessed player's progress to break free. */
public class PossessionStrugglePacket {
    public static final ResourceLocation ID = CreRaces.id("possession_struggle");

    private final int progress;
    private final Possession.Escape escape;

    public PossessionStrugglePacket(int progress, Possession.Escape escape) {
        this.progress = progress;
        this.escape = escape;
    }

    public PossessionStrugglePacket(FriendlyByteBuf buf) {
        this.progress = buf.readVarInt();
        // The overlay divides by the sweep time
        this.escape = new Possession.Escape(Math.max(1, buf.readVarInt()), Mth.clamp(buf.readFloat(), 0.01f, 1f),
                Math.max(1, buf.readVarInt()), Math.max(0, buf.readVarInt()));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(progress);
        buf.writeVarInt(escape.hits());
        buf.writeFloat(escape.zone());
        buf.writeVarInt(escape.sweepTicks());
        buf.writeVarInt(escape.stunTicks());
    }

    public int progress() {
        return progress;
    }

    public Possession.Escape escape() {
        return escape;
    }

    public void handle(Supplier<NetworkManager.PacketContext> context) {
        context.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> StruggleOverlay.receive(this)));
    }
}
