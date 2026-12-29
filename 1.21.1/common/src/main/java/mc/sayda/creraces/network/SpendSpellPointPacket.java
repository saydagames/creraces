package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.spellcraft.SpellPool;
import mc.sayda.creraces.spellcraft.Spellcasting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** C2S: puts a spellcasting point into a pool. */
public class SpendSpellPointPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID,
            "spend_spell_point");

    private final SpellPool pool;

    public SpendSpellPointPacket(SpellPool pool) {
        this.pool = pool;
    }

    public SpendSpellPointPacket(FriendlyByteBuf buf) {
        this.pool = buf.readEnum(SpellPool.class);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(pool);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer player
                    && Spellcasting.spendPoint(Spellcasting.book(player), pool)) {
                BoundaryHandler.resyncVariables(player, player);
            }
        });
    }
}
