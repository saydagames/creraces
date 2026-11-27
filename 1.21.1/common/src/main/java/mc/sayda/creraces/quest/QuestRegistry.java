package mc.sayda.creraces.quest;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Every loaded quest, filled by QuestManager on each data reload. */
public class QuestRegistry {
    private static final Map<ResourceLocation, Quest> QUESTS = new ConcurrentHashMap<>();

    public static void register(Quest quest) {
        QUESTS.put(quest.id(), quest);
    }

    public static Quest get(ResourceLocation id) {
        return QUESTS.get(id);
    }

    public static Collection<Quest> getAll() {
        return Collections.unmodifiableCollection(QUESTS.values());
    }

    public static void clear() {
        QUESTS.clear();
    }

    /** Swaps in a new set of quests without emptying the registry first; see RaceRegistry.replaceAll. */
    public static void replaceAll(Collection<Quest> quests) {
        Map<ResourceLocation, Quest> byId = new HashMap<>();
        quests.forEach(quest -> byId.put(quest.id(), quest));
        QUESTS.putAll(byId);
        QUESTS.keySet().retainAll(byId.keySet());
    }
}
