package mc.sayda.creraces.network;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.SpellcraftingTableBlockEntity;
import mc.sayda.creraces.world.inventory.SpellcraftingTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** C2S: writes a composed spell onto the page in the spellcrafting table. */
public class WriteSpellPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "write_spell");
    // Mostly for long gestures.
    private static final int MAX_JSON_LENGTH = 65536;

    private final BlockPos table;
    private final String spell;

    public WriteSpellPacket(BlockPos table, String spell) {
        this.table = table;
        this.spell = spell;
    }

    public WriteSpellPacket(FriendlyByteBuf buf) {
        this.table = buf.readBlockPos();
        this.spell = buf.readUtf(MAX_JSON_LENGTH);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(table);
        buf.writeUtf(spell, MAX_JSON_LENGTH);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (!(ctx.get().getPlayer() instanceof ServerPlayer player)) {
                return;
            }
            // Only the table the player has open
            if (!(player.containerMenu instanceof SpellcraftingTableMenu menu) || !menu.tablePos().equals(table)
                    || !menu.stillValid(player)
                    || !(player.level().getBlockEntity(table) instanceof SpellcraftingTableBlockEntity entity)) {
                return;
            }
            try {
                entity.writeSpell(player, JsonParser.parseString(spell).getAsJsonObject());
            } catch (JsonParseException | IllegalStateException e) {
                CreRaces.LOGGER.warn("{} sent a spell that isn't valid JSON", player.getScoreboardName());
            }
        });
    }
}
