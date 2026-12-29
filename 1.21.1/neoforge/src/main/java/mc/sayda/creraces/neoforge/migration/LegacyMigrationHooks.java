package mc.sayda.creraces.neoforge.migration;

import dev.architectury.event.events.common.PlayerEvent;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.neoforge.mixin.DedicatedServerConsoleAccessor;
import mc.sayda.creraces.race.CosmeticIncidents;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ConsoleInput;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import javax.annotation.Nullable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Looks for a CreRaces Classic world on server start, and asks on the console to abort, migrate or
 * skip. Singleplayer asks on the client before (see LegacyWorldLoadGate). When migrating, players
 * get their old race on join. For blocks see LegacyBlockRemaps.
 */
public final class LegacyMigrationHooks {
    /** Whether to migrate this world, read on each server start. */
    private static volatile boolean migrationModeActive = false;
    private static final Set<UUID> ATTEMPTED = ConcurrentHashMap.newKeySet();
    private static final int POLL_INTERVAL_MS = 50;

    private LegacyMigrationHooks() {}

    /**
     * Call this before {@link CreRaces#init()}, since races have to be migrated before
     * IncidentResolver's PLAYER_JOIN handler uses them.
     */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(LegacyMigrationHooks::onServerAboutToStart);
        PlayerEvent.PLAYER_JOIN.register(LegacyMigrationHooks::onPlayerJoin);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        migrationModeActive = false;
        ATTEMPTED.clear();

        if (!LegacyDetection.classicWorldPresent(server)) {
            return;
        }

        if (!server.isDedicatedServer()) {
            // Singleplayer already asked, see LegacyWorldLoadGate
            String choice = LegacyDetection.readChoice(server);
            migrationModeActive = "migrate".equals(choice);
            if (choice == null) {
                CreRaces.LOGGER.warn("[CreRaces] Legacy world reached server startup with no prior migration decision, skipping.");
                LegacyDetection.writeMarker(server, "skip");
            }
            return;
        }

        if (LegacyDetection.alreadyHandled(server)) {
            migrationModeActive = "migrate".equals(LegacyDetection.readChoice(server));
            return;
        }

        CreRaces.LOGGER.info("[CreRaces] Legacy world detected, prompting for migration choice (console).");
        int choice = promptConsole((DedicatedServer) server);
        CreRaces.LOGGER.info("[CreRaces] Legacy migration choice received: {}", choice);

        switch (choice) {
            case 1 -> {
                CreRaces.LOGGER.warn("[CreRaces] Legacy migration aborted by operator choice, shutting down, world untouched.");
                System.exit(0);
            }
            case 2 -> {
                migrationModeActive = true;
                LegacyDetection.writeMarker(server, "migrate");
                CreRaces.LOGGER.info("[CreRaces] Legacy migration enabled for this boot.");
            }
            default -> {
                LegacyDetection.writeMarker(server, "skip");
                CreRaces.LOGGER.info("[CreRaces] Legacy migration skipped by operator choice.");
            }
        }
    }

    /**
     * Waits for an answer on the console. Vanilla's "Server console handler" thread already reads
     * System.in, so take the lines from its queue (see DedicatedServerConsoleAccessor), which isn't
     * used until the server ticks.
     */
    private static int promptConsole(DedicatedServer server) {
        System.out.println();
        System.out.println("=====================================================================");
        System.out.println("IMPORTANT: a previous instance of CreRaces Classic has been detected");
        System.out.println("on the world you are trying to load.");
        System.out.println();
        System.out.println("  1) Stop loading now. The world will not be touched.");
        System.out.println("  2) Load with one-time migration: convert players' Classic races into");
        System.out.println("     the new system, then never ask again on this world.");
        System.out.println("  3) Load normally. Skip migration; Classic-only data is left as-is.");
        System.out.println("=====================================================================");

        List<ConsoleInput> queue = ((DedicatedServerConsoleAccessor) server).creraces$getConsoleInput();
        queue.clear();
        CreRaces.LOGGER.info("[CreRaces] Waiting for console input (1/2/3)...");
        System.out.print("Enter 1, 2, or 3: ");
        System.out.flush();

        while (true) {
            String line = pollNextLine(queue);
            if (line == null) {
                try {
                    Thread.sleep(POLL_INTERVAL_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return 3;
                }
                continue;
            }
            line = line.trim();
            if (line.equals("1") || line.equals("2") || line.equals("3")) {
                return Integer.parseInt(line);
            }
            System.out.println("Unrecognized input, please enter 1, 2, or 3.");
            System.out.print("Enter 1, 2, or 3: ");
            System.out.flush();
        }
    }

    private static String pollNextLine(List<ConsoleInput> queue) {
        if (queue.isEmpty()) return null;
        try {
            return queue.remove(0).msg;
        } catch (IndexOutOfBoundsException e) {
            return null;
        }
    }

    private static void onPlayerJoin(Player player) {
        if (!migrationModeActive || !(player instanceof ServerPlayer serverPlayer)) return;
        if (!ATTEMPTED.add(player.getUUID())) return;

        MinecraftServer server = serverPlayer.getServer();
        if (server == null) return;

        Path playerDataFile = server.getWorldPath(LevelResource.PLAYER_DATA_DIR)
                .resolve(player.getUUID() + ".dat");
        if (!Files.exists(playerDataFile)) return;

        double isRace;
        try {
            CompoundTag vars = classicVariables(NbtIo.readCompressed(playerDataFile, NbtAccounter.unlimitedHeap()));
            if (vars == null || !vars.contains("IsRace")) {
                CreRaces.LOGGER.info("[CreRaces] Player {} has no Classic race data, leaving for normal selection.",
                        player.getGameProfile().getName());
                return;
            }
            // We don't know which addons are from Classic, so remove all
            CosmeticIncidents.clearAllAddons(serverPlayer);
            isRace = vars.getDouble("IsRace");
            // IsRace is 0 by default, which is also Human
            if (!vars.getBoolean("HasChoosenRace")) {
                CreRaces.LOGGER.info("[CreRaces] Player {} never picked a Classic race, leaving for normal selection.",
                        player.getGameProfile().getName());
                return;
            }
        } catch (Exception e) {
            CreRaces.LOGGER.warn("[CreRaces] Could not read legacy playerdata for {}: {}", player.getUUID(),
                    e.getMessage());
            return;
        }

        ResourceLocation migratedRace = LegacyRaceMap.resolve(isRace);
        if (migratedRace == null || RaceRegistry.get(migratedRace) == null) {
            CreRaces.LOGGER.info("[CreRaces] Player {} had no migratable Classic race (IsRace={}), leaving for normal selection.",
                    player.getGameProfile().getName(), isRace);
            return;
        }

        // Same as picking the race, to get its abilities
        RaceIncidents.transformPlayer(serverPlayer, migratedRace);
        CreRaces.LOGGER.info("[CreRaces] Migrated {} to {} (Classic IsRace={})",
                player.getGameProfile().getName(), migratedRace, isRace);
    }

    /**
     * Classic's player variables, from a data attachment in 1.21.1 or a capability in 1.20.1. Null
     * if there are none.
     */
    @Nullable
    private static CompoundTag classicVariables(CompoundTag playerData) {
        for (String holder : List.of("neoforge:attachments", "ForgeCaps")) {
            CompoundTag holderTag = playerData.getCompound(holder);
            if (holderTag.contains("creraces:player_variables")) {
                return holderTag.getCompound("creraces:player_variables");
            }
        }
        return null;
    }
}
