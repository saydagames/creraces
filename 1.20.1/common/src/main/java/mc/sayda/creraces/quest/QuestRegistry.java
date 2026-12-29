package mc.sayda.creraces.quest;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** All loaded quests, filled by QuestManager. */
public class QuestRegistry {
    private static final Map<ResourceLocation, Quest> QUESTS = new ConcurrentHashMap<>();

    public static Quest get(ResourceLocation id) {
        return QUESTS.get(id);
    }

    public static Collection<Quest> getAll() {
        return Collections.unmodifiableCollection(QUESTS.values());
    }

    /** See RaceRegistry.replaceAll. */
    public static void replaceAll(Collection<Quest> quests) {
        Map<ResourceLocation, Quest> byId = new HashMap<>();
        quests.forEach(quest -> byId.put(quest.id(), quest));
        QUESTS.putAll(byId);
        QUESTS.keySet().retainAll(byId.keySet());
    }
}
