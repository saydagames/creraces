package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import mc.sayda.creraces.CreRaces;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Finds Origins addons in the mods folder that weren't loaded: jars for another loader and zips
 * without a pack.mcmeta. The race pack provider loads them as packs.
 */
public final class OriginsAddonFiles {
    private static final Pattern ORIGIN_LAYER = Pattern.compile("data/[^/]+/origin_layers/.+\\.json");
    private static final Pattern TOML_MOD_ID = Pattern.compile("^modId\\s*=\\s*[\"']([^\"']+)[\"']");

    private OriginsAddonFiles() {
    }

    public static boolean shouldMount(File file) {
        if (!file.isFile() || !OriginsBridge.isAllowed()) {
            return false;
        }
        String name = file.getName().toLowerCase(Locale.ROOT);
        boolean jar = name.endsWith(".jar");
        if (!jar && !name.endsWith(".zip")) {
            return false;
        }
        try (ZipFile zip = new ZipFile(file)) {
            // Already a race pack
            if (!jar && zip.getEntry("pack.mcmeta") != null) {
                return false;
            }
            if (!hasOriginLayer(zip)) {
                return false;
            }
            if (jar) {
                for (String modId : modIds(zip)) {
                    if (Platform.isModLoaded(modId)) {
                        return false;
                    }
                }
            }
            return true;
        } catch (IOException e) {
            CreRaces.LOGGER.warn("Origins bridge: can't read {}: {}", file.getName(), e.getMessage());
            return false;
        }
    }

    private static boolean hasOriginLayer(ZipFile zip) {
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            if (ORIGIN_LAYER.matcher(entries.nextElement().getName()).matches()) {
                return true;
            }
        }
        return false;
    }

    /** The mod ids for Fabric, Forge or NeoForge. */
    private static List<String> modIds(ZipFile jar) throws IOException {
        List<String> ids = new ArrayList<>();
        ZipEntry fabric = jar.getEntry("fabric.mod.json");
        if (fabric != null) {
            try (Reader reader = new InputStreamReader(jar.getInputStream(fabric), StandardCharsets.UTF_8)) {
                JsonElement json = JsonParser.parseReader(reader);
                if (json.isJsonObject() && json.getAsJsonObject().has("id")) {
                    ids.add(json.getAsJsonObject().get("id").getAsString());
                }
            } catch (RuntimeException e) {
                CreRaces.LOGGER.warn("Origins bridge: {} has a malformed fabric.mod.json", jar.getName());
            }
        }
        for (String toml : List.of("META-INF/mods.toml", "META-INF/neoforge.mods.toml")) {
            ZipEntry entry = jar.getEntry(toml);
            if (entry == null) {
                continue;
            }
            try (InputStream in = jar.getInputStream(entry)) {
                ids.addAll(tomlModIds(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            }
        }
        return ids;
    }

    /** The modId of each [[mods]] entry. Skips [[dependencies]], or minecraft would count as one. */
    static List<String> tomlModIds(String toml) {
        List<String> ids = new ArrayList<>();
        boolean inMods = false;
        for (String line : toml.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("[")) {
                inMods = trimmed.equals("[[mods]]");
                continue;
            }
            Matcher matcher = TOML_MOD_ID.matcher(trimmed);
            if (inMods && matcher.find()) {
                ids.add(matcher.group(1));
            }
        }
        return ids;
    }
}
