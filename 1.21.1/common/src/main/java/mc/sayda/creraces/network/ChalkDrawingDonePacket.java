package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;
import java.util.function.Supplier;

/** S2C: a drawing of {@code spell} was completed, removes its guide. */
public class ChalkDrawingDonePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID,
            "chalk_drawing_done");

    private final UUID spell;

    public ChalkDrawingDonePacket(UUID spell) {
        this.spell = spell;
    }

    public ChalkDrawingDonePacket(FriendlyByteBuf buf) {
        this.spell = buf.readUUID();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(spell);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientAccess.chalkDrawingDone(spell));
    }
}
