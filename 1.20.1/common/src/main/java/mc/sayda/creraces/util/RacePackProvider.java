package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.compat.origins.OriginsAddonFiles;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;

import javax.annotation.Nonnull;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.zip.ZipFile;

/**
 * Loads folders and .zip files with a pack.mcmeta from the mods folder, both as data and resource
 * pack. Also Origins addons that nothing else loads (see OriginsAddonFiles).
 */
public class RacePackProvider implements RepositorySource {
    /** Relative to the game directory. */
    private static final String SCAN_DIR = "mods";

    // Shown in the pack selection
    public static final PackSource RACE_PACK_SOURCE = new PackSource() {
        @Override
        @Nonnull
        public Component decorate(@Nonnull Component component) {
            return Component.literal("Race Pack").append(" / ").append(component);
        }

        @Override
        public boolean shouldAddAutomatically() {
            return true;
        }
    };

    private final PackType packType;

    public RacePackProvider(PackType packType) {
        this.packType = packType;
    }

    @Override
    public void loadPacks(@Nonnull Consumer<Pack> consumer) {
        File[] files = new File(SCAN_DIR).listFiles();
        if (files == null)
            return;

        for (File file : files) {
            boolean isZip = file.isFile() && file.getName().endsWith(".zip");
            boolean isPack = (isZip || file.isDirectory()) && hasPackMeta(file);
            // Other files only if they are Origins addons
            boolean isOriginsAddon = !isPack && OriginsAddonFiles.shouldMount(file);
            if (!isPack && !isOriginsAddon) {
                continue;
            }

            String fileName = file.getName();
            String baseName = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
            // No double prefix
            String cleanName = baseName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
            String id = cleanName.startsWith("creraces_") ? cleanName : "creraces_" + cleanName;

            Pack.ResourcesSupplier resourcesSupplier = (name) -> file.isFile()
                ? new FilePackResources(id, file, false)
                : new PathPackResources(id, file.toPath(), false);

            // Required, so it's always enabled
            Pack pack = isPack
                ? Pack.readMetaAndCreate(id, Component.literal(file.getName()), true, resourcesSupplier,
                        this.packType, Pack.Position.TOP, RACE_PACK_SOURCE)
                : Pack.create(id, Component.literal(file.getName()), true, resourcesSupplier,
                        originsAddonInfo(file, this.packType), this.packType, Pack.Position.TOP, false,
                        RACE_PACK_SOURCE);

            if (pack != null) {
                String kind = isPack ? "Race Pack" : "Origins addon";
                CreRaces.LOGGER.info("Discovered {} ({}): {}", kind, this.packType, id);
                consumer.accept(pack);
            }
        }
    }

    /**
     * Uses the current pack format. Origins addons can have a pack.mcmeta for another version, but
     * only their data, lang files and tags are used.
     */
    private static Pack.Info originsAddonInfo(File file, PackType packType) {
        return new Pack.Info(Component.literal("Origins addon: " + file.getName()),
                SharedConstants.getCurrentVersion().getPackVersion(packType), FeatureFlagSet.of());
    }

    private boolean hasPackMeta(File file) {
        if (file.isDirectory()) {
            return new File(file, "pack.mcmeta").exists();
        } else if (file.isFile() && file.getName().endsWith(".zip")) {
            try (ZipFile zipFile = new ZipFile(file)) {
                return zipFile.getEntry("pack.mcmeta") != null;
            } catch (IOException e) {
                // Not readable, so not a pack
                return false;
            }
        }
        return false;
    }
}
