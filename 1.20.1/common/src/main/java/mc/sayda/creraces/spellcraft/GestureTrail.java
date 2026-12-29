package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonParseException;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * White dust in the air where a player draws a gesture, visible to everyone nearby. The client
 * sends the points as degrees from where the player looked at the start. Redrawn every few ticks
 * until shortly after they stop.
 */
@SuppressWarnings("null")
public final class GestureTrail {
    private static final double DISTANCE = 2.0;
    // Not possible in one stroke
    private static final float MAX_DEGREES = 180;
    private static final int MAX_POINTS = 256;
    private static final int REDRAW_INTERVAL = 5;
    private static final int LINGER = 30;
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(1, 1, 1), 0.6f);

    /** Position and view of a player when they started, and the stroke so far. */
    private static final class Trail {
        final ServerLevel level;
        final Vec3 eye;
        final float yaw;
        final float pitch;
        final List<Vec3> points = new ArrayList<>();
        int quietTicks;

        Trail(ServerPlayer player, float yaw, float pitch) {
            this.level = player.serverLevel();
            this.eye = player.getEyePosition();
            this.yaw = yaw;
            this.pitch = pitch;
        }

        /** Where the player looked for this point. */
        Vec3 place(Spell.Point point) {
            return eye.add(Vec3.directionFromRotation(pitch + point.y(), yaw + point.x()).scale(DISTANCE));
        }
    }

    private static final Map<UUID, Trail> TRAILS = new HashMap<>();
    private static int ticks;

    private GestureTrail() {
    }

    public static void register() {
        TickEvent.SERVER_POST.register(GestureTrail::tick);
    }

    /**
     * Adds points to the player's gesture. {@code start} begins a new one from {@code yaw} and
     * {@code pitch}. Only for players with a gesture spell.
     */
    public static void extend(ServerPlayer player, boolean start, float yaw, float pitch, List<Spell.Point> points) {
        if (!Spellcasting.canUseMagic(player) || !knowsGesture(player)) {
            return;
        }
        Trail trail = TRAILS.get(player.getUUID());
        if (start || trail == null || trail.level != player.serverLevel()) {
            trail = new Trail(player, yaw, pitch);
            TRAILS.put(player.getUUID(), trail);
        }
        trail.quietTicks = 0;
        for (Spell.Point point : points) {
            if (trail.points.size() >= MAX_POINTS) {
                break;
            }
            if (Math.abs(point.x()) <= MAX_DEGREES && Math.abs(point.y()) <= MAX_DEGREES) {
                Vec3 at = trail.place(point);
                trail.points.add(at);
                trail.level.sendParticles(WHITE, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private static boolean knowsGesture(ServerPlayer player) {
        SpellcraftingData data = SpellcraftingData.current();
        for (SpellBook.Entry entry : Spellcasting.book(player).spells()) {
            try {
                if (entry.spell(data).trigger() instanceof Spell.Gesture) {
                    return true;
                }
            } catch (JsonParseException | IllegalStateException e) {
                // Skip spells that can't be read
            }
        }
        return false;
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        Iterator<Trail> trails = TRAILS.values().iterator();
        while (trails.hasNext()) {
            Trail trail = trails.next();
            if (++trail.quietTicks > LINGER) {
                trails.remove();
            } else if (ticks % REDRAW_INTERVAL == 0) {
                for (Vec3 at : trail.points) {
                    trail.level.sendParticles(WHITE, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                }
            }
        }
    }
}
