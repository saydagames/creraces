package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.spellcraft.ChalkDrawing;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** C2S: removes chalk, or places or lights a candle at (x, floor, z). */
public class ChalkActionPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "chalk_action");
    private static final ChalkDrawing.Action[] ACTIONS = ChalkDrawing.Action.values();

    private final ChalkDrawing.Action action;
    private final double x;
    private final double floor;
    private final double z;

    public ChalkActionPacket(ChalkDrawing.Action action, double x, double floor, double z) {
        this.action = action;
        this.x = x;
        this.floor = floor;
        this.z = z;
    }

    public ChalkActionPacket(FriendlyByteBuf buf) {
        this.action = ACTIONS[Math.floorMod(buf.readVarInt(), ACTIONS.length)];
        this.x = buf.readDouble();
        this.floor = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(action.ordinal());
        buf.writeDouble(x);
        buf.writeDouble(floor);
        buf.writeDouble(z);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer player) {
                ChalkDrawing.act(player, action, x, floor, z);
            }
        });
    }
}
