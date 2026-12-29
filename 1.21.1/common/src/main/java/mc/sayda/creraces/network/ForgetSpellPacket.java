package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.spellcraft.Spellcasting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.function.Supplier;

/** C2S: forgets a known spell. */
public class ForgetSpellPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "forget_spell");

    private final UUID spell;

    public ForgetSpellPacket(UUID spell) {
        this.spell = spell;
    }

    public ForgetSpellPacket(FriendlyByteBuf buf) {
        this.spell = buf.readUUID();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(spell);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer player) {
                Spellcasting.forget(player, spell);
            }
        });
    }
}
