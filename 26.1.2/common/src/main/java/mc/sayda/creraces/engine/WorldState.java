package mc.sayda.creraces.engine;

import com.google.common.collect.MapMaker;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Set;

/** States of the world that depend on the time. */
public class WorldState {
    private static final int SPIRIT_MOON_CYCLE_DAYS = 9;
    // Dusk until just before sunrise
    private static final long NIGHT_START = 12500;
    private static final long NIGHT_END = 23500;

    // To announce the moon only once. Weak, so closed worlds can be freed
    private static final Set<ServerLevel> MOON_UP = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    public static void register() {
        TickEvent.SERVER_LEVEL_POST.register(WorldState::announceSpiritMoon);
    }

    private static void announceSpiritMoon(ServerLevel level) {
        if (!level.dimensionType().hasSkyLight()) {
            return;
        }
        if (!isSpiritMoon(level)) {
            MOON_UP.remove(level);
        } else if (MOON_UP.add(level)) {
            Component message = Component.translatable("msg.creraces.spirit_moon_rising");
            level.players().forEach(player -> player.sendSystemMessage(message));
        }
    }

    /** Starts at 0, from the overworld's clock. */
    public static long currentDay(Level level) {
        return Math.floorDiv(level.getOverworldClockTime(), SharedConstants.TICKS_PER_GAME_DAY);
    }

    /** The night of every 9th day. */
    public static boolean isSpiritMoon(Level level) {
        if (level == null) return false;

        long timeOfDay = Math.floorMod(level.getOverworldClockTime(), SharedConstants.TICKS_PER_GAME_DAY);
        boolean isCycleDay = Math.floorMod(currentDay(level), SPIRIT_MOON_CYCLE_DAYS) == SPIRIT_MOON_CYCLE_DAYS - 1;
        return isCycleDay && timeOfDay >= NIGHT_START && timeOfDay < NIGHT_END;
    }
}
