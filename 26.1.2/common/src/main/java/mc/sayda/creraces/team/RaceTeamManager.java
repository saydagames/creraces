package mc.sayda.creraces.team;

import dev.architectury.platform.Platform;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.compat.ftb.FtbChunks;
import mc.sayda.creraces.compat.ftb.FtbTeams;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.TeamUpdatePacket;
import mc.sayda.creraces.util.CombatUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Race teams on the server: members, invites, ranks and friendly fire. */
@SuppressWarnings("null")
public class RaceTeamManager {
    private static final Map<UUID, RaceTeam> TEAMS = new ConcurrentHashMap<>();
    // By invited player
    private static final Map<UUID, InviteData> PENDING_INVITES = new ConcurrentHashMap<>();
    // Kicked while offline, their team data is cleared on the next join
    private static final Set<UUID> PENDING_REMOVALS = ConcurrentHashMap.newKeySet();
    private static final int INVITE_EXPIRY_TICKS = 1200;
    /** FTB Teams' teams and allies are used instead when it is installed. */
    public static final boolean FTB_TEAMS = Platform.isModLoaded("ftbteams");
    private static final boolean FTB_CHUNKS = Platform.isModLoaded("ftbchunks");

    public enum Role {
        MEMBER, OFFICER, LEADER
    }

    public static void broadcastUpdate(RaceTeam team, MinecraftServer server) {
        List<TeamUpdatePacket.MemberInfo> memberInfos = new ArrayList<>();
        for (UUID memberId : team.getMembers()) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            String name;
            if (member != null) {
                name = member.getName().getString();
            } else {
                name = server.services().nameToIdCache()
                        .get(memberId)
                        .map(NameAndId::name)
                        .orElse("Unknown");
            }
            memberInfos.add(new TeamUpdatePacket.MemberInfo(memberId, name, team.getRole(memberId)));
        }

        TeamUpdatePacket pkt = new TeamUpdatePacket(memberInfos, team.isFriendlyFire(), null);

        for (UUID memberId : team.getMembers()) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member != null) {
                BoundaryHandler.sendTeamUpdate(member, pkt);
            }
        }
    }

    public static void syncInvite(ServerPlayer player) {
        String inviteTeamName = getPendingInvite(player.getUUID())
                .flatMap(RaceTeamManager::getTeam)
                .map(RaceTeam::getName).orElse(null);
        BoundaryHandler.sendTeamUpdate(player,
                new TeamUpdatePacket(Collections.emptyList(), false, inviteTeamName));
    }

    public static class RaceTeam {
        private final UUID id;
        private String name;
        private UUID leader;
        private boolean friendlyFire = false;
        private final Set<UUID> members = ConcurrentHashMap.newKeySet();
        private final Map<UUID, Role> memberRoles = new ConcurrentHashMap<>();

        public RaceTeam(UUID id, String name, UUID leader) {
            this.id = id;
            this.name = name;
            this.leader = leader;
            this.members.add(leader);
            this.memberRoles.put(leader, Role.LEADER);
        }

        public UUID getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = clampTeamName(name);
        }

        public UUID getLeader() {
            return leader;
        }

        public void setLeader(UUID leader) {
            this.leader = leader;
        }

        public Set<UUID> getMembers() {
            return members;
        }

        public boolean isFriendlyFire() {
            return friendlyFire;
        }

        public void setFriendlyFire(boolean friendlyFire) {
            this.friendlyFire = friendlyFire;
        }

        public Role getRole(UUID uuid) {
            return memberRoles.getOrDefault(uuid, Role.MEMBER);
        }

        public void setRole(UUID uuid, Role role) {
            if (role == Role.LEADER) {
                // The old leader becomes an officer
                memberRoles.put(leader, Role.OFFICER);
                leader = uuid;
            }
            memberRoles.put(uuid, role);
        }

        public Map<UUID, Role> getMemberRoles() {
            return memberRoles;
        }
    }

    public static boolean canHurt(LivingEntity victim, LivingEntity attacker) {
        if (victim == attacker) {
            return true;
        }

        // Use the owners of pets and servants
        Player vOwner = CombatUtils.getRootOwner(victim);
        Player aOwner = CombatUtils.getRootOwner(attacker);

        if (vOwner != null && aOwner != null) {
            // Players and their own pets or servants
            if (vOwner.getUUID().equals(aOwner.getUUID())) {
                return false;
            }
            // Claims with PvP off also keep pets and summons out of player fights
            if (FTB_CHUNKS && !FtbChunks.allowsPvp(victim, attacker)) {
                return false;
            }
            if (FTB_TEAMS) {
                return FtbTeams.canHurt(vOwner.getUUID(), aOwner.getUUID());
            }

            IPlayerVariables vVars = DataUtils.getVariables(vOwner).orElse(null);
            IPlayerVariables aVars = DataUtils.getVariables(aOwner).orElse(null);

            if (vVars != null && aVars != null) {
                UUID vTeam = vVars.getTeamId();
                UUID aTeam = aVars.getTeamId();

                if (vTeam != null && vTeam.equals(aTeam)) {
                    RaceTeam team = TEAMS.get(vTeam);
                    return team != null && team.isFriendlyFire();
                }
                // Different teams, or no team
                return true;
            }

            // Only if a player has no variables
            if (vOwner.isAlliedTo(aOwner)) {
                return false;
            }
        }

        // One of them has no player as owner. Owners still can't hurt their pets
        if (victim instanceof OwnableEntity ownable && ownable.getOwner() == attacker) {
            return false;
        }

        return true;
    }

    public static RaceTeam createTeam(ServerPlayer leader, String name) {
        leaveTeam(leader);

        UUID teamId = UUID.randomUUID();
        String finalName = clampTeamName(name);
        RaceTeam team = new RaceTeam(teamId, finalName, leader.getUUID());
        TEAMS.put(teamId, team);

        applyTeamToPlayer(leader, team);
        broadcastUpdate(team, leader.level().getServer());
        save(leader.level().getServer());
        leader.sendSystemMessage(Component.translatable("msg.creraces.team.created", finalName));
        return team;
    }

    public static void joinTeam(ServerPlayer player, UUID teamId) {
        RaceTeam team = TEAMS.get(teamId);
        if (team != null) {
            if (team.getMembers().size() >= CreRacesConfig.TEAM_MAX_SIZE.get()) {
                player.sendSystemMessage(Component.translatable("msg.creraces.team.full"));
                return;
            }

            leaveTeam(player);

            team.getMembers().add(player.getUUID());
            team.setRole(player.getUUID(), Role.MEMBER);
            applyTeamToPlayer(player, team);
            broadcastUpdate(team, player.level().getServer());
            save(player.level().getServer());
            player.sendSystemMessage(Component.translatable("msg.creraces.team.joined", team.getName()));
        }
    }

    public static void leaveTeam(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            UUID teamId = vars.getTeamId();
            if (teamId != null) {
                RaceTeam team = TEAMS.get(teamId);
                if (team != null) {
                    team.getMembers().remove(player.getUUID());
                    team.getMemberRoles().remove(player.getUUID());
                    if (team.getMembers().isEmpty()) {
                        TEAMS.remove(teamId);
                    } else {
                        if (team.getLeader().equals(player.getUUID())) {
                            // Officers first, then anyone
                            UUID next = team.getMemberRoles().entrySet().stream()
                                    .filter(e -> e.getValue() == Role.OFFICER)
                                    .map(Map.Entry::getKey)
                                    .findFirst()
                                    .orElseGet(() -> team.getMembers().stream().findFirst().orElse(null));

                            if (next != null) {
                                // Before setRole, which would add the old leader back as an officer
                                team.setLeader(next);
                                team.setRole(next, Role.LEADER);
                            }
                        }
                        broadcastUpdate(team, player.level().getServer());
                    }
                    save(player.level().getServer());
                }
                clearTeamData(player, vars);
                player.sendSystemMessage(Component.translatable("msg.creraces.team.left"));
            }
        });
    }

    private static void applyTeamToPlayer(ServerPlayer player, RaceTeam team) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            vars.setTeamId(team.getId());
            vars.setTeamName(team.getName());
        });
    }

    /** Also works for offline players. */
    public static Optional<RaceTeam> teamOf(UUID member) {
        return TEAMS.values().stream().filter(team -> team.getMembers().contains(member)).findFirst();
    }

    /** Also works for offline players. */
    public static boolean sameTeam(UUID first, UUID second) {
        if (FTB_TEAMS) {
            return FtbTeams.sameParty(first, second);
        }
        return teamOf(first).map(team -> team.getMembers().contains(second)).orElse(false);
    }

    public static Optional<RaceTeam> getTeam(UUID teamId) {
        return Optional.ofNullable(TEAMS.get(teamId));
    }

    public static void invitePlayer(ServerPlayer inviter, ServerPlayer invitee, UUID teamId) {
        RaceTeam team = TEAMS.get(teamId);
        if (team == null)
            return;

        Role role = team.getRole(inviter.getUUID());
        if (role != Role.LEADER && role != Role.OFFICER) {
            sendNoPermission(inviter);
            return;
        }
        if (team.getMembers().contains(invitee.getUUID())) {
            inviter.sendSystemMessage(Component.translatable("msg.creraces.team.already_member",
                    invitee.getName().getString()));
            return;
        }

        PENDING_INVITES.put(invitee.getUUID(), new InviteData(teamId, inviter.level().getServer().getTickCount()));
        invitee.sendSystemMessage(Component.translatable("msg.creraces.team.invite_received",
                inviter.getName().getString(), team.getName()));
        inviter.sendSystemMessage(Component.translatable("msg.creraces.team.invited",
                invitee.getName().getString()));
        syncInvite(invitee);
    }

    public static Optional<UUID> getPendingInvite(UUID invitee) {
        return Optional.ofNullable(PENDING_INVITES.get(invitee)).map(data -> data.teamId);
    }

    public static void clearInvite(UUID invitee) {
        PENDING_INVITES.remove(invitee);
    }

    public static Optional<RaceTeam> getPlayerTeam(ServerPlayer player) {
        return DataUtils.getVariables(player).flatMap(vars -> Optional.ofNullable(vars.getTeamId()))
                .flatMap(RaceTeamManager::getTeam);
    }

    public static void toggleFriendlyFire(ServerPlayer player) {
        getPlayerTeam(player).ifPresent(team -> {
            Role role = team.getRole(player.getUUID());
            if (role == Role.LEADER || role == Role.OFFICER) {
                team.setFriendlyFire(!team.isFriendlyFire());
                broadcastUpdate(team, player.level().getServer());
                save(player.level().getServer());
            } else {
                sendNoPermission(player);
            }
        });
    }

    public static void promoteMember(ServerPlayer actor, UUID targetId, MinecraftServer server) {
        getPlayerTeam(actor).ifPresent(team -> {
            if (team.getRole(actor.getUUID()) != Role.LEADER) {
                sendNoPermission(actor);
                return;
            }
            if (!team.getMembers().contains(targetId))
                return;

            Role current = team.getRole(targetId);
            if (current == Role.MEMBER) {
                team.setRole(targetId, Role.OFFICER);
            } else if (current == Role.OFFICER) {
                // Also makes the old leader an officer
                team.setRole(targetId, Role.LEADER);
            }
            String targetName = onlineNameOr(server, targetId, "Unknown");
            Role newRole = team.getRole(targetId);
            actor.sendSystemMessage(Component.translatable("msg.creraces.team.promoted", targetName,
                    Component.translatable("gui.creraces.team.role." + newRole.name().toLowerCase(Locale.ROOT))));
            broadcastUpdate(team, server);
            save(server);
        });
    }

    public static void demoteMember(ServerPlayer actor, UUID targetId, MinecraftServer server) {
        getPlayerTeam(actor).ifPresent(team -> {
            if (team.getRole(actor.getUUID()) != Role.LEADER) {
                sendNoPermission(actor);
                return;
            }
            if (!team.getMembers().contains(targetId))
                return;

            Role current = team.getRole(targetId);
            if (current == Role.OFFICER) {
                team.setRole(targetId, Role.MEMBER);
            } else if (current == Role.LEADER) {
                // Leaders have to promote someone else or leave
                actor.sendSystemMessage(Component.translatable("msg.creraces.team.cannot_demote_leader"));
                return;
            }
            String targetName = onlineNameOr(server, targetId, "Unknown");
            Role newRole = team.getRole(targetId);
            actor.sendSystemMessage(Component.translatable("msg.creraces.team.demoted", targetName,
                    Component.translatable("gui.creraces.team.role." + newRole.name().toLowerCase(Locale.ROOT))));
            broadcastUpdate(team, server);
            save(server);
        });
    }

    public static void kickMember(ServerPlayer actor, UUID targetId, MinecraftServer server) {
        getPlayerTeam(actor).ifPresent(team -> {
            if (!team.getMembers().contains(targetId))
                return;

            Role actorRole = team.getRole(actor.getUUID());
            Role targetRole = team.getRole(targetId);

            if (actorRole == Role.MEMBER) {
                sendNoPermission(actor);
                return;
            }

            if (actorRole == Role.OFFICER && targetRole != Role.MEMBER) {
                sendNoPermission(actor);
                return;
            }

            // There is a separate action for leaving
            if (actor.getUUID().equals(targetId)) {
                return;
            }

            team.getMembers().remove(targetId);
            team.getMemberRoles().remove(targetId);

            ServerPlayer target = server.getPlayerList().getPlayer(targetId);
            if (target != null) {
                DataUtils.getVariables(target).ifPresent(vars -> clearTeamData(target, vars));
                target.sendSystemMessage(Component.translatable("msg.creraces.team.kicked", team.getName()));
            } else {
                PENDING_REMOVALS.add(targetId);
            }

            String targetName = target != null ? target.getName().getString() : targetId.toString();
            actor.sendSystemMessage(Component.translatable("msg.creraces.team.actor_kicked", targetName));
            broadcastUpdate(team, server);
            save(server);
        });
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) {
            int currentTick = server.getTickCount();
            PENDING_INVITES.entrySet().removeIf(entry -> currentTick
                    - entry.getValue().timestamp > INVITE_EXPIRY_TICKS);
        }
    }

    public static void handlePlayerJoin(ServerPlayer player) {
        if (PENDING_REMOVALS.remove(player.getUUID())) {
            DataUtils.getVariables(player).ifPresent(vars -> {
                clearTeamData(player, vars);
                CreRaces.LOGGER.info("Cleared stale team data for kicked player: {}", player.getName().getString());
            });
        }

        getPlayerTeam(player).ifPresent(team -> broadcastUpdate(team, player.level().getServer()));
    }

    private static void sendNoPermission(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("msg.creraces.team.no_perm"));
    }

    /** Clears the player's team data and syncs it. */
    private static void clearTeamData(ServerPlayer player, IPlayerVariables vars) {
        vars.setTeamId(null);
        vars.setTeamName("");
        BoundaryHandler.sendTeamUpdate(player, new TeamUpdatePacket(Collections.emptyList(), false, null));
    }

    private static String clampTeamName(String name) {
        int maxLen = CreRacesConfig.NETWORK_TEAM_NAME_MAX_LEN.get();
        return name.length() > maxLen ? name.substring(0, maxLen) : name;
    }

    private static String onlineNameOr(MinecraftServer server, UUID playerId, String fallback) {
        ServerPlayer online = server.getPlayerList().getPlayer(playerId);
        return online != null ? online.getName().getString() : fallback;
    }

    private static class InviteData {
        final UUID teamId;
        final int timestamp;

        InviteData(UUID teamId, int timestamp) {
            this.teamId = teamId;
            this.timestamp = timestamp;
        }
    }

    // Saved as <world>/data/creraces/teams.dat
    private static final Identifier DATA_ID = CreRaces.id("teams");

    // Only for saving, the teams are in TEAMS
    private static Data CURRENT_DATA;

    private static class Data extends SavedData {
        // Always save, since teams are changed in many places
        @Override
        public boolean isDirty() {
            return true;
        }

        private CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            ListTag teamsList = new ListTag();
            TEAMS.values().forEach(team -> teamsList.add(serializeTeam(team)));
            tag.put("teams", teamsList);
            ListTag removals = new ListTag();
            PENDING_REMOVALS.forEach(id -> removals.add(StringTag.valueOf(id.toString())));
            tag.put("pendingRemovals", removals);
            return tag;
        }
    }

    /** Starts saving right away and not with the next autosave. */
    public static void save(MinecraftServer server) {
        if (CURRENT_DATA != null) {
            CURRENT_DATA.setDirty();
            server.getDataStorage().scheduleSave();
        }
    }

    public static void load(MinecraftServer server) {
        // Without a file nothing is loaded, so clear the last world's teams
        TEAMS.clear();
        PENDING_INVITES.clear();
        PENDING_REMOVALS.clear();
        // Without DataFixTypes. Reading it fills TEAMS
        SavedDataType<Data> type = new SavedDataType<>(DATA_ID, Data::new, CompoundTag.CODEC.xmap(
                tag -> { populateTeamsFromTag(server, tag); return new Data(); }, Data::toTag), null);
        CURRENT_DATA = server.getDataStorage().computeIfAbsent(type);
        CreRaces.LOGGER.info("Loaded {} team(s).", TEAMS.size());
    }

    private static CompoundTag serializeTeam(RaceTeam team) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", team.getId().toString());
        tag.putString("name", team.getName());
        tag.putString("leader", team.getLeader().toString());
        tag.putBoolean("friendlyFire", team.isFriendlyFire());
        ListTag members = new ListTag();
        team.getMembers().forEach(m -> {
            CompoundTag mTag = new CompoundTag();
            mTag.putString("uuid", m.toString());
            mTag.putString("role", team.getRole(m).name());
            members.add(mTag);
        });
        tag.put("members", members);
        return tag;
    }

    private static void populateTeamsFromTag(MinecraftServer server, CompoundTag tag) {
        TEAMS.clear();
        for (Tag t : tag.getListOrEmpty("teams")) {
            try {
                loadTeamEntry(server, (CompoundTag) t);
            } catch (Exception e) {
                CreRaces.LOGGER.warn("RaceTeamManager: failed to load team entry: {}", e.getMessage());
            }
        }
        for (Tag t : tag.getListOrEmpty("pendingRemovals")) {
            try {
                PENDING_REMOVALS.add(UUID.fromString(t.asString().orElse("")));
            } catch (IllegalArgumentException e) {
                // Skip broken entries
            }
        }
    }

    private static void loadTeamEntry(MinecraftServer server, CompoundTag obj) {
        if (!obj.contains("id") || !obj.contains("name") || !obj.contains("leader")) {
            CreRaces.LOGGER.warn("RaceTeamManager: skipping malformed team entry (missing id/name/leader)");
            return;
        }
        UUID id = UUID.fromString(obj.getStringOr("id", ""));
        String name = obj.getStringOr("name", "");
        UUID leader = UUID.fromString(obj.getStringOr("leader", ""));
        RaceTeam team = new RaceTeam(id, name, leader);
        team.setFriendlyFire(obj.getBooleanOr("friendlyFire", false));
        team.getMembers().clear();
        team.getMemberRoles().clear();
        for (Tag t : obj.getListOrEmpty("members")) {
            try {
                CompoundTag mObj = (CompoundTag) t;
                UUID mUuid = UUID.fromString(mObj.getStringOr("uuid", ""));
                Role role = Role.valueOf(mObj.getStringOr("role", ""));
                team.getMembers().add(mUuid);
                team.getMemberRoles().put(mUuid, role);
            } catch (Exception e) {
                CreRaces.LOGGER.warn("RaceTeamManager: skipping malformed team member: {}", e.getMessage());
            }
        }
        TEAMS.put(id, team);

        // Set the team data of members who are already online
        team.getMembers().forEach(memberId -> {
            ServerPlayer online = server.getPlayerList().getPlayer(memberId);
            if (online != null) applyTeamToPlayer(online, team);
        });
    }
}
