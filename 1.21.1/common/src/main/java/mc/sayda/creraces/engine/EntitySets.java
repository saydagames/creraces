package mc.sayda.creraces.engine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * A player's named lists of entities (see EntitySetTrait). Entries can expire, and stay while the
 * entity is unloaded. Saved with the race data. Names ignore case.
 */
@SuppressWarnings("null")
public final class EntitySets {
    /** For entries that don't expire. */
    public static final long NEVER = Long.MAX_VALUE;

    private final Map<String, LinkedHashMap<UUID, Long>> sets = new HashMap<>();

    /** Makes the name lowercase. */
    public static String name(String written) {
        return written.toLowerCase(Locale.ROOT);
    }

    /** Returns true if the entity is new. Otherwise only updates its expiry, unless that is NEVER. */
    public boolean add(String set, UUID entity, long expiresAt) {
        LinkedHashMap<UUID, Long> entries = sets.computeIfAbsent(set, name -> new LinkedHashMap<>());
        boolean added = !entries.containsKey(entity);
        if (added || expiresAt != NEVER) {
            entries.put(entity, expiresAt);
        }
        return added;
    }

    /** Returns true if the entity was in the set. */
    public boolean remove(String set, UUID entity) {
        LinkedHashMap<UUID, Long> entries = sets.get(set);
        if (entries == null || entries.remove(entity) == null) {
            return false;
        }
        if (entries.isEmpty()) {
            sets.remove(set);
        }
        return true;
    }

    public boolean contains(String set, UUID entity) {
        LinkedHashMap<UUID, Long> entries = sets.get(set);
        return entries != null && entries.containsKey(entity);
    }

    public int size(String set) {
        LinkedHashMap<UUID, Long> entries = sets.get(set);
        return entries != null ? entries.size() : 0;
    }

    /** A copy, oldest first. */
    public List<UUID> members(String set) {
        LinkedHashMap<UUID, Long> entries = sets.get(set);
        return entries != null ? new ArrayList<>(entries.keySet()) : new ArrayList<>();
    }

    public boolean isEmpty() {
        return sets.isEmpty();
    }

    /** Removes expired entries and returns them by set. */
    public Map<String, List<UUID>> expire(long now) {
        Map<String, List<UUID>> expired = new HashMap<>();
        Iterator<Map.Entry<String, LinkedHashMap<UUID, Long>>> setIterator = sets.entrySet().iterator();
        while (setIterator.hasNext()) {
            Map.Entry<String, LinkedHashMap<UUID, Long>> set = setIterator.next();
            set.getValue().entrySet().removeIf(entry -> {
                if (entry.getValue() > now) {
                    return false;
                }
                expired.computeIfAbsent(set.getKey(), name -> new ArrayList<>()).add(entry.getKey());
                return true;
            });
            if (set.getValue().isEmpty()) {
                setIterator.remove();
            }
        }
        return expired;
    }

    /** Removes the entity from all sets. Returns true if it was in any. */
    public boolean forget(UUID entity) {
        boolean found = false;
        for (String set : List.copyOf(sets.keySet())) {
            found |= remove(set, entity);
        }
        return found;
    }

    public void clear() {
        sets.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        sets.forEach((set, entries) -> {
            ListTag list = new ListTag();
            entries.forEach((entity, expiresAt) -> {
                CompoundTag entry = new CompoundTag();
                entry.put("entity", NbtUtils.createUUID(entity));
                if (expiresAt != NEVER) {
                    entry.putLong("expires", expiresAt);
                }
                list.add(entry);
            });
            tag.put(set, list);
        });
        return tag;
    }

    public void load(CompoundTag tag) {
        sets.clear();
        for (String set : tag.getAllKeys()) {
            for (Tag element : tag.getList(set, Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) element;
                add(set, NbtUtils.loadUUID(entry.get("entity")),
                        entry.contains("expires") ? entry.getLong("expires") : NEVER);
            }
        }
    }
}
