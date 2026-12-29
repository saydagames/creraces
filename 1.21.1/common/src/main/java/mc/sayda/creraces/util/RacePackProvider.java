package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.compat.origins.OriginsAddonFiles;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;

import javax.annotation.Nonnull;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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

            Pack.ResourcesSupplier resourcesSupplier = file.isFile()
                ? new FilePackResources.FileResourcesSupplier(file)
                : new PathPackResources.PathResourcesSupplier(file.toPath());

            PackLocationInfo locationInfo =
                    new PackLocationInfo(id, Component.literal(file.getName()), RACE_PACK_SOURCE, Optional.empty());
            // Required, so it's always enabled
            PackSelectionConfig selectionConfig = new PackSelectionConfig(true, Pack.Position.TOP, false);

            Pack pack = isPack
                ? Pack.readMetaAndCreate(locationInfo, resourcesSupplier, this.packType, selectionConfig)
                : new Pack(locationInfo, resourcesSupplier, originsAddonMetadata(file), selectionConfig);

            if (pack != null) {
                String kind = isPack ? "Race Pack" : "Origins addon";
                CreRaces.LOGGER.info("Discovered {} ({}): {}", kind, this.packType, id);
                consumer.accept(pack);
            }
        }
    }

    /**
     * Always compatible. Origins addons can have a pack.mcmeta for another version, but only their
     * data, lang files and tags are used.
     */
    private static Pack.Metadata originsAddonMetadata(File file) {
        return new Pack.Metadata(Component.literal("Origins addon: " + file.getName()), PackCompatibility.COMPATIBLE,
                FeatureFlagSet.of(), List.of());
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
