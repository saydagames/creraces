package mc.sayda.creraces.race;

import mc.sayda.creraces.util.RemoteDocConfig;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Every loaded race, filled by RaceManager on each data reload. */
public class RaceRegistry {
    private static final Map<ResourceLocation, Race> RACES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RemoteDocConfig> REMOTE_DOCS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RemoteDocConfig> REMOTE_PASSIVES = new ConcurrentHashMap<>();

    // Default race when none is selected.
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

    /**
     * Swaps in a new set of races without emptying the registry first. In singleplayer the client
     * reads it while the server reloads, and must never find it empty.
     */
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
        // If all parents are non-selectable, this race is a root entry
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
