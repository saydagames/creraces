package mc.sayda.creraces.neoforge.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.WorldDataPaths;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import javax.annotation.Nullable;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Finds worlds from CreRaces Classic by a file only Classic saves, and stores whether to migrate
 * them in {@code <world>/creraces/migration.json}. Delete that to be asked again. The Path
 * overloads are for singleplayer, where it's asked before there is a server (see
 * LegacyWorldLoadGate).
 */
public final class LegacyDetection {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String MARKER_FILE = "migration.json";
    /** Saved data that only Classic has. */
    private static final String CLASSIC_MAPVARS_FILE = "creraces_mapvars.dat";

    private LegacyDetection() {}

    public static boolean classicWorldPresent(MinecraftServer server) {
        return classicWorldPresent(worldRoot(server));
    }

    public static boolean classicWorldPresent(Path worldRoot) {
        return Files.exists(worldRoot.resolve("data").resolve(CLASSIC_MAPVARS_FILE));
    }

    public static boolean alreadyHandled(MinecraftServer server) {
        return readChoice(server) != null;
    }

    public static boolean alreadyHandled(Path worldRoot) {
        return readChoice(worldRoot) != null;
    }

    /** "migrate", "skip", or null if there is no choice yet. */
    @Nullable
    public static String readChoice(MinecraftServer server) {
        return readChoiceFromFile(WorldDataPaths.resolve(server, MARKER_FILE));
    }

    @Nullable
    public static String readChoice(Path worldRoot) {
        return readChoiceFromFile(WorldDataPaths.resolve(worldRoot, MARKER_FILE));
    }

    @Nullable
    private static String readChoiceFromFile(Path markerPath) {
        if (!Files.exists(markerPath)) return null;
        try (Reader r = Files.newBufferedReader(markerPath)) {
            JsonObject root = GSON.fromJson(r, JsonObject.class);
            return root != null && root.has("choice") ? root.get("choice").getAsString() : null;
        } catch (Exception e) {
            CreRaces.LOGGER.warn("[CreRaces] Failed to read legacy migration marker: {}", e.getMessage());
            return null;
        }
    }

    /** {@code choice} is "migrate" or "skip". Aborting doesn't save anything, so it asks again next time. */
    public static void writeMarker(MinecraftServer server, String choice) {
        writeMarkerToFile(WorldDataPaths.resolve(server, MARKER_FILE), choice);
    }

    public static void writeMarker(Path worldRoot, String choice) {
        writeMarkerToFile(WorldDataPaths.resolve(worldRoot, MARKER_FILE), choice);
    }

    private static void writeMarkerToFile(Path markerPath, String choice) {
        JsonObject root = new JsonObject();
        root.addProperty("handled", true);
        root.addProperty("choice", choice);
        try (Writer w = Files.newBufferedWriter(markerPath)) {
            GSON.toJson(root, w);
        } catch (Exception e) {
            CreRaces.LOGGER.error("[CreRaces] Failed to write legacy migration marker: {}", e.getMessage());
        }
    }

    private static Path worldRoot(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT);
    }
}
