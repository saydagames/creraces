package mc.sayda.creraces.util;

import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Fetches remote documentation and caches it, on disk and as Components. */
public class RemoteDocFetcher {
    private static final Map<ResourceLocation, Component> FETCHED_CACHE = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Component> PASSIVE_CACHE = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Component> FULL_CACHE = new ConcurrentHashMap<>();
    private static final Set<ResourceLocation> FETCHING_SET = ConcurrentHashMap.newKeySet();

    public static void clearCache() {
        FETCHED_CACHE.clear();
        PASSIVE_CACHE.clear();
        FULL_CACHE.clear();
        FETCHING_SET.clear();
    }

    /**
     * Returns the cached text, or a "loading" text while it's being fetched. Returns
     * {@code fallback} if there is no source or remote docs are off.
     */
    public static Component getRemoteDescription(ResourceLocation id, RemoteDocConfig config, Component fallback) {
        return getRemote(id, config, fallback, FETCHED_CACHE, "");
    }

    /** Same as {@link #getRemoteDescription}, for passives. */
    public static Component getRemotePassive(ResourceLocation id, RemoteDocConfig config, Component fallback) {
        return getRemote(id, config, fallback, PASSIVE_CACHE, "_passive");
    }

    /** Same as {@link #getRemoteDescription}, for the full description. */
    public static Component getRemoteFullDescription(ResourceLocation id, RemoteDocConfig config, Component fallback) {
        return getRemote(id, config, fallback, FULL_CACHE, "_full");
    }

    private static Component getRemote(ResourceLocation id, RemoteDocConfig config, Component fallback,
            Map<ResourceLocation, Component> cache, String cacheSuffix) {
        if (config == null || config.source().isEmpty())
            return fallback;
        if (CreRacesConfig.DISABLE_REMOTE_DOCS.get()) {
            return isMissing(fallback) ? Component.translatable("gui.creraces.docs_off") : fallback;
        }

        Component memoryCached = cache.get(id);
        if (memoryCached != null) {
            return memoryCached;
        }

        // Each part has its own cache entry
        ResourceLocation cacheId = cacheSuffix.isEmpty() ? id
                : ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + cacheSuffix);
        String diskCached = DocCache.get(cacheId);
        if (diskCached != null) {
            Component comp = WikitextUtil.toComponent(diskCached);
            cache.put(id, comp);
            return comp;
        }

        if (FETCHING_SET.add(cacheId)) {
            DocFetcher.fetch(config.source(), config.selector())
                    .handle((result, ex) -> {
                        try {
                            if (result != null && !result.isEmpty()) {
                                DocCache.store(cacheId, result);
                                cache.put(id, WikitextUtil.toComponent(result));
                            } else if (!config.fallback().isEmpty()) {
                                cache.put(id, Component.translatable(config.fallback()));
                            } else {
                                cache.put(id, fallback);
                            }
                        } finally {
                            FETCHING_SET.remove(cacheId);
                        }
                        return null;
                    });
        }

        return Component.translatable("gui.creraces.loading");
    }

    /** Whether it's empty or has no translation, for example if it's only on the wiki. */
    private static boolean isMissing(Component text) {
        String shown = text.getString();
        return shown.isEmpty() || !shown.contains(" ")
                && text.getContents() instanceof TranslatableContents contents && shown.equals(contents.getKey());
    }
}
