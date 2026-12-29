package mc.sayda.creraces.race;

import mc.sayda.creraces.util.RemoteDocConfig;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** All loaded races, filled by RaceManager. */
public class RaceRegistry {
    private static final Map<ResourceLocation, Race> RACES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RemoteDocConfig> REMOTE_DOCS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RemoteDocConfig> REMOTE_PASSIVES = new ConcurrentHashMap<>();

    // Used for players without a race.
    public static final ResourceLocation NONE = ResourceLocation.fromNamespaceAndPath("creraces", "none");

    public static void register(Race race) {
        RACES.put(race.id(), race);
    }

    public static Race get(ResourceLocation id) {
        return RACES.get(id);
    }

    public static Collection<Race> getAll() {
        return Collections.unmodifiableCollection(RACES.values());
    }

    public static void clear() {
        RACES.clear();
        clearRemoteDocs();
    }

    public static void clearRemoteDocs() {
        REMOTE_DOCS.clear();
        REMOTE_PASSIVES.clear();
    }

    /** Doesn't clear the map first, since in singleplayer the client may be reading it. */
    public static void replaceAll(Collection<Race> races) {
        Map<ResourceLocation, Race> byId = new HashMap<>();
        races.forEach(race -> byId.put(race.id(), race));
        RACES.putAll(byId);
        RACES.keySet().retainAll(byId.keySet());
    }

    public static void registerRemoteDoc(ResourceLocation id, RemoteDocConfig config) {
        REMOTE_DOCS.put(id, config);
    }

    public static RemoteDocConfig getRemoteDoc(ResourceLocation id) {
        return REMOTE_DOCS.get(id);
    }

    public static void registerRemotePassive(ResourceLocation id, RemoteDocConfig config) {
        REMOTE_PASSIVES.put(id, config);
    }

    public static RemoteDocConfig getRemotePassive(ResourceLocation id) {
        return REMOTE_PASSIVES.get(id);
    }

    public static List<Race> getSubRaces(ResourceLocation parentId) {
        return RACES.values().stream()
                .filter(r -> r.selectable() && r.parentRaces().contains(parentId))
                .toList();
    }

    public static boolean isSelectableRoot(Race r) {
        if (!r.selectable())
            return false;
        if (r.parentRaces().isEmpty())
            return true;
        // Parents that can't be picked are only groups, so list it at the top level
        return r.parentRaces().stream().allMatch(pId -> {
            Race p = get(pId);
            return p != null && !p.selectable();
        });
    }

    public static boolean isParent(ResourceLocation id) {
        return RACES.values().stream().anyMatch(r -> r.parentRaces().contains(id));
    }

    public static boolean exists(ResourceLocation id) {
        return RACES.containsKey(id);
    }
}
