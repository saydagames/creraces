package mc.sayda.creraces.ability;

import mc.sayda.creraces.util.RemoteDocConfig;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Every loaded ability, filled by AbilityManager on each data reload. */
public class AbilityRegistry {
    private static final Map<ResourceLocation, Ability> ABILITIES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RemoteDocConfig> REMOTE_DOCS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RemoteDocConfig> REMOTE_FULL_DOCS = new ConcurrentHashMap<>();

    public static void register(Ability ability) {
        ABILITIES.put(ability.id(), ability);
    }

    public static Ability get(ResourceLocation id) {
        return ABILITIES.get(id);
    }

    public static Collection<Ability> getAll() {
        return Collections.unmodifiableCollection(ABILITIES.values());
    }

    public static void clear() {
        ABILITIES.clear();
        clearRemoteDocs();
    }

    public static void clearRemoteDocs() {
        REMOTE_DOCS.clear();
        REMOTE_FULL_DOCS.clear();
    }

    /** Swaps in a new set of abilities without emptying the registry first; see RaceRegistry.replaceAll. */
    public static void replaceAll(Collection<Ability> abilities) {
        Map<ResourceLocation, Ability> byId = new HashMap<>();
        abilities.forEach(ability -> byId.put(ability.id(), ability));
        ABILITIES.putAll(byId);
        ABILITIES.keySet().retainAll(byId.keySet());
    }

    public static void registerRemoteDoc(ResourceLocation id, RemoteDocConfig config) {
        REMOTE_DOCS.put(id, config);
    }

    public static RemoteDocConfig getRemoteDoc(ResourceLocation id) {
        return REMOTE_DOCS.get(id);
    }

    public static void registerRemoteFullDoc(ResourceLocation id, RemoteDocConfig config) {
        REMOTE_FULL_DOCS.put(id, config);
    }

    public static RemoteDocConfig getRemoteFullDoc(ResourceLocation id) {
        return REMOTE_FULL_DOCS.get(id);
    }
}
