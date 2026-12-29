package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Files we save in {@code <world>/creraces/}. The Path overload is for checking for old worlds
 * before the server exists.
 */
public final class WorldDataPaths {
    private static final String DATA_DIR = "creraces";

    private WorldDataPaths() {}

    public static Path resolve(MinecraftServer server, String fileName) {
        return resolve(server.getWorldPath(LevelResource.ROOT), fileName);
    }

    public static Path resolve(Path worldRoot, String fileName) {
        Path dir = worldRoot.resolve(DATA_DIR);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            CreRaces.LOGGER.error("Failed to create the world data folder {}: {}", dir, e.getMessage());
        }
        return dir.resolve(fileName);
    }
}
