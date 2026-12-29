package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonParseException;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.ChatEvent;
import mc.sayda.creraces.ability.AbilityIncidents;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Triggers for vocal spells and rituals. Vocal ones are cast by saying their phrase in chat with
 * the conduit in hand, which also styles the message. Rituals are cast by lighting the last candle
 * of a chalk drawing. Gestures are handled by CastSpellPacket.
 */
@SuppressWarnings("null")
public final class SpellTriggers {
    // Candles are on the lines, so only for uneven drawings
    private static final double CANDLE_SLACK = 0.5;
    // Ticks the candles keep burning after the cast
    private static final int CANDLE_AFTERGLOW = 30;

    private SpellTriggers() {
    }

    public static void register() {
        ChatEvent.RECEIVED.register(SpellTriggers::onChat);
    }

    private static EventResult onChat(@Nullable ServerPlayer player, Component message) {
        if (player == null || !AbilityIncidents.canAct(player) || Possession.isPossessed(player)
                || !Spellcasting.canUseMagic(player)) {
            return EventResult.pass();
        }
        String said = message.getString().strip();
        SpellBook.Entry entry = vocalSpell(player, said);
        if (entry == null) {
            return EventResult.pass();
        }
        broadcastIncantation(player, said);
        SpellCaster.cast(player, entry, null);
        // Sent as a styled message below
        return EventResult.interruptFalse();
    }

    /** A known vocal spell with this phrase, if the player holds its conduit. */
    @Nullable
    private static SpellBook.Entry vocalSpell(ServerPlayer player, String said) {
        SpellcraftingData data = SpellcraftingData.current();
        for (SpellBook.Entry entry : Spellcasting.book(player).spells()) {
            Spell spell = parse(entry, data);
            if (spell != null && spell.trigger() instanceof Spell.Vocal vocal && vocal.phrase().equalsIgnoreCase(said)
                    && SpellCaster.holdsConduit(player, spell.conduit())) {
                return entry;
            }
        }
        return null;
    }

    private static void broadcastIncantation(ServerPlayer speaker, String phrase) {
        Component line = Component.translatable("chat.creraces.incantation", speaker.getDisplayName(), phrase)
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC);
        int range = CreRacesConfig.SPELL_INCANTATION_RANGE.get();
        for (ServerPlayer listener : speaker.level().getServer().getPlayerList().getPlayers()) {
            boolean inRange = range < 0 || listener.level() == speaker.level() && listener.distanceTo(speaker) <= range;
            if (inRange) {
                listener.sendSystemMessage(line);
            }
        }
    }

    /**
     * If all candles of the drawing are lit and it matches one of the player's ritual spells, casts
     * it from the middle and puts out the candles.
     */
    public static void onCandleLit(ServerPlayer player, ChalkStrokeEntity litLine) {
        if (!Spellcasting.canUseMagic(player)) {
            return;
        }
        List<ChalkStrokeEntity> lines = ChalkDrawing.around(litLine);
        if (!lines.stream().allMatch(ChalkStrokeEntity::allCandlesLit)) {
            return;
        }
        // Relative to the line, to keep the numbers small
        double anchorX = litLine.getX();
        double anchorZ = litLine.getZ();
        List<List<Spell.Point>> strokes = ChalkDrawing.strokes(lines, anchorX, anchorZ);
        List<Spell.Point> candles = ChalkDrawing.candles(lines, anchorX, anchorZ);
        if (candles.isEmpty()) {
            return;
        }
        SpellcraftingData data = SpellcraftingData.current();
        for (SpellBook.Entry entry : Spellcasting.book(player).spells()) {
            Spell.Ritual ritual = ChalkDrawing.ritualOf(entry, data);
            if (ritual != null && PointCloudMatcher.matches(strokes, candles, ritual, CANDLE_SLACK)) {
                Spell.Point middle = PointCloudMatcher.centre(strokes);
                BlockPos origin = BlockPos.containing(anchorX + middle.x(), litLine.getY(), anchorZ + middle.y());
                if (SpellCaster.cast(player, entry, origin)) {
                    // Candles burn until the spell is cast
                    Spell spell = parse(entry, data);
                    int burning = (spell != null ? (int) Math.round(spell.time() * 20) : 0) + CANDLE_AFTERGLOW;
                    lines.forEach(line -> line.snuffCandlesIn(burning));
                }
                return;
            }
        }
    }

    @Nullable
    private static Spell parse(SpellBook.Entry entry, SpellcraftingData data) {
        try {
            return entry.spell(data);
        } catch (JsonParseException | IllegalStateException e) {
            return null;
        }
    }
}
