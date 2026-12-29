package mc.sayda.creraces.engine;

import mc.sayda.creraces.CreRaces;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Commands that may use "permission_level" in creraces:command and creraces:command_result. Only
 * the Origins bridge adds any, from the addons' own files. Races can't raise the permissions of
 * their own commands.
 */
public final class TrustedCommands {
    private static volatile Map<String, Integer> levels = Map.of();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private TrustedCommands() {
    }

    /** The commands and the highest level each can run at. */
    public static void replaceAll(Map<String, Integer> trusted) {
        levels = Map.copyOf(trusted);
        WARNED.clear();
    }

    /** Logs each refused command once. */
    public static boolean allows(String command, int level) {
        Integer trusted = levels.get(command);
        if (trusted != null && level <= trusted) {
            return true;
        }
        if (WARNED.add(command)) {
            CreRaces.LOGGER.warn("Command '{}' asks for permission level {} but isn't trusted for it; "
                    + "running it with the player's own permissions", command, level);
        }
        return false;
    }

    /** From 0 (anyone) to 4 (the server owner). */
    public static PermissionSet atLevel(int level) {
        return LevelBasedPermissionSet.forLevel(PermissionLevel.byId(level));
    }
}
