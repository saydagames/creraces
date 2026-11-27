package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.race.CosmeticIncidents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** C2S: the player picked Automatic, Masculine or Feminine on the menu screen. */
public class UpdateGStatePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "update_gstate");

    private final int gState;

    public UpdateGStatePacket(int gState) {
        this.gState = gState;
    }

    public UpdateGStatePacket(FriendlyByteBuf buf) {
        this.gState = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(gState);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            if (!(context.getPlayer() instanceof ServerPlayer player)) return;
            if (!GState.isChoice(this.gState)) return;
            DataUtils.getVariables(player).ifPresent(vars -> {
                // A pick of Masculine or Feminine holds whatever the race's own gState says.
                vars.setGState(this.gState);
                CosmeticIncidents.applyGStateAddons(player);
                BoundaryHandler.resyncVariables(player, player);
            });
        });
    }
}
