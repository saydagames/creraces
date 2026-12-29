package mc.sayda.creraces.network;

import com.google.common.collect.MapMaker;
import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilityIncidents;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.OnKeyTrait;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** C2S: the key of an on_key trait was pressed or is held. */
public class KeyPressPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "key_press");

    // When each trait last ran, limited to once per tick. Weak keys compare by identity
    private static final Map<ServerPlayer, Map<String, Long>> LAST_RUN = new MapMaker().weakKeys().makeMap();

    private final String traitId;

    public KeyPressPacket(String traitId) {
        this.traitId = traitId;
    }

    public KeyPressPacket(FriendlyByteBuf buf) {
        this.traitId = buf.readUtf(256);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(traitId, 256);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                press(player, traitId);
            }
        });
    }

    /** Checks that the player has the trait and can act. */
    public static void press(ServerPlayer player, String traitId) {
        if (!AbilityIncidents.canAct(player) || Possession.isPossessed(player)) {
            return;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof OnKeyTrait onKey && onKey.getTraitId().equals(traitId)) {
                long now = player.level().getGameTime();
                Map<String, Long> lastRun = LAST_RUN.computeIfAbsent(player, key -> new HashMap<>());
                Long last = lastRun.put(traitId, now);
                if (last == null || last != now) {
                    onKey.press(player);
                }
                return;
            }
        }
    }
}
