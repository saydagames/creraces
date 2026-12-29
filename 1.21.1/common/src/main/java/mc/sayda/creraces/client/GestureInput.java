package mc.sayda.creraces.client;

import com.google.gson.JsonParseException;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.CastSpellPacket;
import mc.sayda.creraces.network.GestureTracePacket;
import mc.sayda.creraces.spellcraft.GestureRecognizer;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellBook;
import mc.sayda.creraces.spellcraft.SpellCaster;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Drawing gestures in the air. Holding right-click with a conduit turns the crosshair into a pen,
 * and letting go casts the spell whose gesture matches best. The stroke is sent while drawing so
 * others can see it (GestureTrail).
 */
public final class GestureInput {
    private static final float MIN_POINT_SPACING = 1.5f;
    private static final int MAX_POINTS = 256;
    // Tells the server the gesture is still going while the player holds still
    private static final int KEEP_ALIVE_TICKS = 10;

    private static final List<Spell.Point> STROKE = new ArrayList<>();
    private static boolean drawing;
    private static int sent;
    private static int quietTicks;
    private static float startYaw;
    private static float startPitch;

    private GestureInput() {
    }

    public static boolean isDrawing() {
        return drawing;
    }

    /** Runs every frame to keep fast strokes smooth. */
    public static void follow(Minecraft minecraft) {
        if (drawing && minecraft.player != null) {
            addPoint(minecraft.player);
        }
    }

    /** In degrees turned right and down since the start. */
    private static void addPoint(LocalPlayer player) {
        float x = Mth.wrapDegrees(player.getYRot() - startYaw);
        float y = player.getXRot() - startPitch;
        Spell.Point last = STROKE.get(STROKE.size() - 1);
        if (STROKE.size() < MAX_POINTS && Math.hypot(x - last.x(), y - last.y()) >= MIN_POINT_SPACING) {
            STROKE.add(new Spell.Point(x, y));
        }
    }

    /** Whether a right-click would start drawing instead of using the item. */
    public static boolean wouldStart(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || minecraft.screen != null || !Spellcasting.canUseMagic(player)) {
            return false;
        }
        HitResult hit = minecraft.hitResult;
        return (hit == null || hit.getType() == HitResult.Type.MISS) && !candidates(player).isEmpty();
    }

    public static void tick(Minecraft minecraft) {
        boolean held = minecraft.options.keyUse.isDown();
        if (!drawing && held && wouldStart(minecraft)) {
            drawing = true;
            startYaw = minecraft.player.getYRot();
            startPitch = minecraft.player.getXRot();
            STROKE.clear();
            STROKE.add(new Spell.Point(0, 0));
            sent = 0;
            sendTrace();
        } else if (drawing && (!held || minecraft.screen != null)) {
            follow(minecraft);
            drawing = false;
            sendTrace();
            finish(minecraft);
        } else if (drawing) {
            follow(minecraft);
            sendTrace();
        }
    }

    /** Sends the new points, or an empty update to keep the drawing alive. */
    private static void sendTrace() {
        if (sent < STROKE.size() || ++quietTicks >= KEEP_ALIVE_TICKS) {
            List<Spell.Point> fresh = List.copyOf(STROKE.subList(sent, STROKE.size()));
            BoundaryHandler.sendGestureTrace(new GestureTracePacket(sent == 0, startYaw, startPitch, fresh));
            sent = STROKE.size();
            quietTicks = 0;
        }
    }

    private static void finish(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || STROKE.size() < 2) {
            return;
        }
        SpellBook.Entry best = null;
        double bestScore = GestureRecognizer.MATCH_THRESHOLD;
        for (Candidate candidate : candidates(player)) {
            double score = GestureRecognizer.similarity(STROKE, candidate.gesture().points());
            if (score >= bestScore) {
                best = candidate.entry();
                bestScore = score;
            }
        }
        if (best != null) {
            BoundaryHandler.sendCastSpell(new CastSpellPacket(best.id(), List.copyOf(STROKE)));
        } else {
            player.displayClientMessage(Component.translatable("msg.creraces.gesture_unknown")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private record Candidate(SpellBook.Entry entry, Spell.Gesture gesture) {
    }

    /** The gesture spells that work with the held items. */
    private static List<Candidate> candidates(LocalPlayer player) {
        List<Candidate> candidates = new ArrayList<>();
        SpellcraftingData data = SpellcraftingData.current();
        for (SpellBook.Entry entry : Spellcasting.book(player).spells()) {
            Spell spell = parse(entry, data);
            if (spell != null && spell.trigger() instanceof Spell.Gesture gesture
                    && SpellCaster.holdsConduit(player, spell.conduit())) {
                candidates.add(new Candidate(entry, gesture));
            }
        }
        return candidates;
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
