package mc.sayda.creraces.network;

import com.google.gson.JsonParseException;
import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.spellcraft.GestureRecognizer;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellBook;
import mc.sayda.creraces.spellcraft.SpellCaster;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** C2S: a gesture and the spell the client matched it to. The server checks it again. */
public class CastSpellPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "cast_spell");
    private static final int MAX_POINTS = 256;

    private final UUID spell;
    private final List<Spell.Point> stroke;

    public CastSpellPacket(UUID spell, List<Spell.Point> stroke) {
        this.spell = spell;
        this.stroke = stroke;
    }

    public CastSpellPacket(FriendlyByteBuf buf) {
        this.spell = buf.readUUID();
        int count = Math.min(buf.readVarInt(), MAX_POINTS);
        this.stroke = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            stroke.add(new Spell.Point(buf.readFloat(), buf.readFloat()));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(spell);
        int count = Math.min(stroke.size(), MAX_POINTS);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeFloat(stroke.get(i).x());
            buf.writeFloat(stroke.get(i).y());
        }
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (!(ctx.get().getPlayer() instanceof ServerPlayer player) || Possession.isPossessed(player)) {
                return;
            }
            SpellBook.Entry entry = Spellcasting.book(player).find(spell);
            if (entry == null) {
                return;
            }
            try {
                if (entry.spell(SpellcraftingData.current()).trigger() instanceof Spell.Gesture gesture
                        && GestureRecognizer.matches(stroke, gesture.points())) {
                    SpellCaster.cast(player, entry, null);
                }
            } catch (JsonParseException | IllegalStateException e) {
                CreRaces.LOGGER.warn("{} tried to cast a spell that no longer reads", player.getScoreboardName());
            }
        });
    }
}
