package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.scaled.ScaledMining;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** S2C: the server's rules for mini and large blocks, sent on join (see ScaledMining.Rules). */
public class MiniRulesPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "mini_rules");

    private final ScaledMining.Rules rules;

    public MiniRulesPacket(ScaledMining.Rules rules) {
        this.rules = rules;
    }

    public MiniRulesPacket(FriendlyByteBuf buf) {
        this.rules = ScaledMining.Rules.read(buf);
    }

    public void encode(FriendlyByteBuf buf) {
        rules.write(buf);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> ScaledMining.setClientRules(rules));
    }
}
