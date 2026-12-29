package mc.sayda.creraces.territory;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Leaders of the faction groups. Not saved: the first member online becomes leader, and passes it
 * on when they leave. Without a leader it's the next one to use a territory action.
 */
public class FactionLeaderManager {

    private static final Map<String, UUID> GROUP_LEADERS = new ConcurrentHashMap<>();

    public static @Nullable String getFactionGroup(Player player) {
        return DataUtils.getVariables(player)
                .map(IPlayerVariables::getRace)
                .map(raceId -> {
                    Race race = RaceRegistry.get(raceId);
                    return race != null ? race.factionGroup() : null;
                })
                .orElse(null);
    }

    public static boolean isLeader(Player player) {
        String group = getFactionGroup(player);
        if (group == null) return false;
        UUID leader = GROUP_LEADERS.get(group);
        return player.getUUID().equals(leader);
    }

    /** Makes the player leader if there is none. Only tells them if other members are online. */
    public static void onPlayerJoin(ServerPlayer player) {
        String group = getFactionGroup(player);
        if (group == null) return;
        if (GROUP_LEADERS.putIfAbsent(group, player.getUUID()) != null) return;
        MinecraftServer server = player.level().getServer();
        if (server == null) return;
        boolean othersOnline = server.getPlayerList().getPlayers().stream()
                .anyMatch(p -> !p.getUUID().equals(player.getUUID()) && group.equals(getFactionGroup(p)));
        if (othersOnline) {
            player.sendSystemMessage(
                    Component.translatable("msg.creraces.faction.leader_assigned"));
        }
    }

    /** Passes leadership to another online member, if there is one. */
    public static void onPlayerLeave(ServerPlayer player, MinecraftServer server) {
        String group = getFactionGroup(player);
        if (group == null || !player.getUUID().equals(GROUP_LEADERS.get(group))) return;
        passLeadership(player, group, server);
    }

    /** Called before the race changes. If the leader leaves the group, someone else becomes leader. */
    public static void onRaceChange(ServerPlayer player, @Nullable Race newRace) {
        String group = getFactionGroup(player);
        if (group == null || !player.getUUID().equals(GROUP_LEADERS.get(group))) return;
        if (newRace != null && group.equals(newRace.factionGroup())) return;
        passLeadership(player, group, player.level().getServer());
    }

    private static void passLeadership(ServerPlayer leader, String group, MinecraftServer server) {
        GROUP_LEADERS.remove(group);
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            if (online.getUUID().equals(leader.getUUID())) continue;
            if (group.equals(getFactionGroup(online))) {
                GROUP_LEADERS.put(group, online.getUUID());
                online.sendSystemMessage(
                        Component.translatable("msg.creraces.faction.leader_assigned"));
                break;
            }
        }
    }

    /** Makes the player leader if there is none. Call this before leader-only actions. */
    public static void electIfAbsent(ServerPlayer player) {
        String group = getFactionGroup(player);
        if (group == null) return;
        if (!GROUP_LEADERS.containsKey(group)) {
            onPlayerJoin(player);
        }
    }

    public static void clear() {
        GROUP_LEADERS.clear();
    }
}
