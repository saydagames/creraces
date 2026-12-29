package mc.sayda.creraces.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GsonHelper {
    /** Enough for text components. */
    private static final HolderLookup.Provider STATIC_REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Nonnull
    public static String getAsString(JsonObject json, String memberName, @Nonnull String fallback) {
        if (!json.has(memberName) || json.get(memberName).isJsonNull())
            return fallback;
        return json.get(memberName).getAsString();
    }

    @Nonnull
    public static String getAsString(JsonObject json, String memberName) {
        if (json.has(memberName))
            return json.get(memberName).getAsString();
        throw new JsonSyntaxException("Missing " + memberName);
    }

    @Nullable
    public static String getNullableString(JsonObject json, String memberName, @Nullable String fallback) {
        if (!json.has(memberName) || json.get(memberName).isJsonNull())
            return fallback;
        return json.get(memberName).getAsString();
    }

    /**
     * Reads text, either a translation key (or plain text) or a component like {"text": "Fox",
     * "color": "gold"}. Uses {@code fallbackKey} if it's missing or invalid.
     */
    public static Component getAsText(JsonObject json, String memberName, String fallbackKey) {
        return asText(json.get(memberName), fallbackKey);
    }

    /** Same as {@link #getAsText}, for list entries. */
    public static Component asText(@Nullable JsonElement element, String fallbackKey) {
        if (element == null || element.isJsonNull())
            return Component.translatable(fallbackKey);
        if (element.isJsonPrimitive())
            return Component.translatable(element.getAsString());
        return ComponentSerialization.CODEC
                .parse(STATIC_REGISTRIES.createSerializationContext(JsonOps.INSTANCE), element)
                .ifError(error -> CreRaces.LOGGER.error("Malformed text component {}: {}", element, error.message()))
                .result()
                .orElseGet(() -> Component.translatable(fallbackKey));
    }

    /** Empty if it's missing or not a list. */
    public static List<String> getStringList(JsonObject json, String memberName) {
        List<String> strings = new ArrayList<>();
        if (json.has(memberName) && json.get(memberName).isJsonArray()) {
            json.getAsJsonArray(memberName).forEach(entry -> strings.add(entry.getAsString()));
        }
        return strings;
    }

    /** Reads SNBT, for example "{CustomModelData: 3}". */
    public static CompoundTag getAsCompound(JsonObject json, String memberName) {
        try {
            return TagParser.parseCompoundFully(getAsString(json, memberName));
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("malformed " + memberName + ": " + e.getMessage());
        }
    }

    public static int getAsInt(JsonObject json, String memberName, int fallback) {
        return json.has(memberName) ? json.get(memberName).getAsInt() : fallback;
    }

    public static double getAsDouble(JsonObject json, String memberName, double fallback) {
        return json.has(memberName) ? json.get(memberName).getAsDouble() : fallback;
    }

    public static float getAsFloat(JsonObject json, String memberName, float fallback) {
        return json.has(memberName) ? json.get(memberName).getAsFloat() : fallback;
    }

    public static boolean getAsBoolean(JsonObject json, String memberName, boolean fallback) {
        return json.has(memberName) ? json.get(memberName).getAsBoolean() : fallback;
    }

    /**
     * Reads all .json files in {@code folder}, sorted from the lowest priority pack to the highest.
     * With DEVELOPER_RESOURCE_PATH set, files from there come last and replace the whole namespace.
     */
    @Nonnull
    public static Map<Identifier, JsonElement> getJsonFiles(ResourceManager resourceManager, String folder) {
        Map<Identifier, JsonElement> map = new LinkedHashMap<>();
        List<String> packOrder = resourceManager.listPacks().map(PackResources::packId).toList();
        List<Map.Entry<Identifier, Resource>> found = new ArrayList<>(
                resourceManager.listResources(folder, path -> path.getPath().endsWith(".json")).entrySet());
        found.sort(Comparator.comparingInt((Map.Entry<Identifier, Resource> entry) ->
                packOrder.indexOf(entry.getValue().sourcePackId())).thenComparing(Map.Entry::getKey));

        for (Map.Entry<Identifier, Resource> entry : found) {
            Identifier id = entry.getKey();
            Resource resource = entry.getValue();
            // Java 17 on Windows doesn't default to UTF-8
            try (InputStream is = resource.open()) {
                JsonElement json = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8));

                String path = id.getPath();
                int startIndex = path.lastIndexOf(folder + "/");
                if (startIndex == -1) {
                    startIndex = path.indexOf("/") + 1;
                } else {
                    startIndex += folder.length() + 1;
                }

                String name = path.substring(startIndex, path.length() - 5);
                Identifier registryId = Identifier.fromNamespaceAndPath(id.getNamespace(), name);

                map.put(registryId, json);
                CreRaces.LOGGER.info("Discovered JSON file: {} -> {} from pack: {}", id, registryId,
                        resource.sourcePackId());
            } catch (Exception e) {
                // Skip broken files
                CreRaces.LOGGER.error("Failed to parse JSON file {}: {}", id, e.getMessage());
            }
        }

        String devPathStr = CreRacesConfig.DEVELOPER_RESOURCE_PATH.get();
        if (devPathStr != null && !devPathStr.isEmpty()) {
            File devDir = new File(devPathStr);
            if (devDir.exists() && devDir.isDirectory()) {
                // <devPath>/<namespace>/<folder>/...
                File[] namespaces = devDir.listFiles(File::isDirectory);
                if (namespaces != null) {
                    for (File namespaceDir : namespaces) {
                        String namespace = namespaceDir.getName();
                        File categoryDir = new File(namespaceDir, folder);
                        if (categoryDir.exists() && categoryDir.isDirectory()) {
                            // Remove the packaged ones, so files deleted from the dev path are gone too
                            map.keySet().removeIf(id -> id.getNamespace().equals(namespace));

                            scanDevDirectory(categoryDir, namespace, "", map);
                        }
                    }
                }
            }
        }

        return map;
    }

    /** Reads "#RRGGBB" or "#AARRGGBB" as ARGB. Uses {@code fallback} if it's missing or invalid, which is logged. */
    public static int getAsColor(JsonObject json, String memberName, int fallback) {
        if (!json.has(memberName)) {
            return fallback;
        }
        String text = json.get(memberName).getAsString();
        String hex = text.startsWith("#") ? text.substring(1) : "";
        if (hex.length() != 6 && hex.length() != 8) {
            CreRaces.LOGGER.error("Colour '{}' in '{}' should be \"#RRGGBB\" or \"#AARRGGBB\"", text, memberName);
            return fallback;
        }
        try {
            long value = Long.parseLong(hex, 16);
            return (int) (hex.length() == 6 ? 0xFF000000L | value : value);
        } catch (NumberFormatException e) {
            CreRaces.LOGGER.error("Colour '{}' in '{}' is not hexadecimal", text, memberName);
            return fallback;
        }
    }

    private static void scanDevDirectory(File dir, String namespace, String prefix,
            Map<Identifier, JsonElement> map) {
        File[] files = dir.listFiles();
        if (files == null)
            return;

        for (File file : files) {
            if (file.isDirectory()) {
                scanDevDirectory(file, namespace, prefix + file.getName() + "/", map);
            } else if (file.getName().endsWith(".json")) {
                try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
                    JsonElement json = JsonParser.parseReader(reader);
                    String name = prefix + file.getName().substring(0, file.getName().length() - 5);
                    Identifier registryId = Identifier.fromNamespaceAndPath(namespace, name);
                    map.put(registryId, json);
                    CreRaces.LOGGER.info("Discovered DEV JSON file: {} -> {}", file.getAbsolutePath(),
                            registryId);
                } catch (Exception e) {
                    CreRaces.LOGGER.error("Failed to parse DEV JSON file {}: {}",
                            file.getAbsolutePath(), e.getMessage());
                }
            }
        }
    }
}
