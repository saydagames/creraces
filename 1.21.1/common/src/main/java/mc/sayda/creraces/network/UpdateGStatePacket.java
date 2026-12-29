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

/** C2S: the appearance picked in the race menu (Automatic, Masculine or Feminine), and what Automatic prefers. */
public class UpdateGStatePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "update_gstate");

    private final int gState;
    private final int preference;

    public UpdateGStatePacket(int gState, int preference) {
        this.gState = gState;
        this.preference = preference;
    }

    public UpdateGStatePacket(FriendlyByteBuf buf) {
        this.gState = buf.readInt();
        this.preference = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(gState);
        buf.writeInt(preference);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            if (!(context.getPlayer() instanceof ServerPlayer player)) return;
            if (!GState.isChoice(this.gState) || !GState.isAppearance(this.preference)) return;
            DataUtils.getVariables(player).ifPresent(vars -> {
                // Masculine and Feminine override the race's gState
                vars.setGState(this.gState);
                vars.setGStatePreference(this.preference);
                // Race addons can use {gender}
                CosmeticIncidents.refreshCosmetics(player, vars);
                BoundaryHandler.resyncVariables(player, player);
            });
        });
    }
}
