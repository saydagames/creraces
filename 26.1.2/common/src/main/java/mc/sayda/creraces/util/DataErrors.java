package mc.sayda.creraces.util;

import dev.architectury.event.events.common.PlayerEvent;
import mc.sayda.creraces.CreRaces;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Unit;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts errors while loading data packs and tells operators when they join. LOAD_START has to be
 * registered before our reload listeners and LOAD_END after them.
 */
public final class DataErrors {
    private static final AtomicInteger COUNT = new AtomicInteger();
    private static volatile boolean loading;

    /** Listeners start in order, so this runs before the others. */
    public static final PreparableReloadListener LOAD_START = (state, background, barrier, game) -> {
        COUNT.set(0);
        loading = true;
        return barrier.wait(Unit.INSTANCE).thenRun(() -> {
        });
    };

    /** Listeners apply in order, so this runs after the others. */
    public static final PreparableReloadListener LOAD_END = (state, background, barrier, game) ->
            barrier.wait(Unit.INSTANCE).thenRunAsync(() -> loading = false, game);

    private DataErrors() {
    }

    public static void init() {
        String modPackage = CreRaces.class.getPackageName();
        AbstractAppender counter = new AbstractAppender("creraces-data-errors", null, null, true,
                Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (loading && event.getLevel().isMoreSpecificThan(Level.ERROR)
                        && event.getLoggerName().startsWith(modPackage)) {
                    COUNT.incrementAndGet();
                }
            }
        };
        counter.start();
        ((Logger) LogManager.getRootLogger()).addAppender(counter);

        PlayerEvent.PLAYER_JOIN.register(DataErrors::tellOperator);
    }

    /** Errors from the last reload. */
    public static int count() {
        return COUNT.get();
    }

    private static void tellOperator(ServerPlayer player) {
        int errors = COUNT.get();
        if (errors > 0 && player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            player.sendSystemMessage(Component.translatable("msg.creraces.data_errors", errors)
                    .withStyle(ChatFormatting.RED));
        }
    }
}
