package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A player's spells and spellcasting progress, stored as "spellbook" in their variables. Spells are
 * kept as JSON, so datapack changes also apply to known ones.
 */
@SuppressWarnings("null")
public final class SpellBook {
    /** The id is for packets. */
    public record Entry(UUID id, JsonObject json) {
        public String name() {
            return GsonHelper.getAsString(json, "name", "?");
        }

        public Spell spell(SpellcraftingData data) {
            return Spell.fromJson(json, data);
        }
    }

    private final List<Entry> spells = new CopyOnWriteArrayList<>();
    private final Map<SpellPool, Integer> spentPoints = new EnumMap<>(SpellPool.class);
    private int level = 1;
    private double xp;
    private int unspentPoints;

    public List<Entry> spells() {
        return spells;
    }

    @Nullable
    public Entry find(UUID id) {
        for (Entry entry : spells) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }
        return null;
    }

    public Entry add(JsonObject json) {
        Entry entry = new Entry(UUID.randomUUID(), json.deepCopy());
        spells.add(entry);
        return entry;
    }

    public boolean remove(UUID id) {
        return spells.removeIf(entry -> entry.id().equals(id));
    }

    public int level() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }

    public double xp() {
        return xp;
    }

    public void setXp(double xp) {
        this.xp = Math.max(0, xp);
    }

    public int unspentPoints() {
        return unspentPoints;
    }

    public void setUnspentPoints(int points) {
        this.unspentPoints = Math.max(0, points);
    }

    /** Points the player added, without the ones from the config. */
    public int spentPoints(SpellPool pool) {
        return spentPoints.getOrDefault(pool, 0);
    }

    public void setSpentPoints(SpellPool pool, int points) {
        spentPoints.put(pool, Math.max(0, points));
    }

    public void clear() {
        spells.clear();
        spentPoints.clear();
        level = 1;
        xp = 0;
        unspentPoints = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Entry entry : spells) {
            CompoundTag spell = new CompoundTag();
            spell.store("Id", UUIDUtil.CODEC, entry.id());
            spell.putString("Spell", entry.json().toString());
            list.add(spell);
        }
        tag.put("Spells", list);
        tag.putInt("Level", level);
        tag.putDouble("Xp", xp);
        tag.putInt("UnspentPoints", unspentPoints);
        CompoundTag pools = new CompoundTag();
        spentPoints.forEach((pool, points) -> pools.putInt(pool.key(), points));
        tag.put("Pools", pools);
        return tag;
    }

    public void load(CompoundTag tag) {
        spells.clear();
        for (Tag element : tag.getListOrEmpty("Spells")) {
            CompoundTag spell = (CompoundTag) element;
            UUID id = spell.read("Id", UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
            try {
                spells.add(new Entry(id, JsonParser.parseString(spell.getStringOr("Spell", "")).getAsJsonObject()));
            } catch (JsonParseException | IllegalStateException e) {
                CreRaces.LOGGER.error("Dropping a known spell that no longer parses: {}", e.getMessage());
            }
        }
        level = Math.max(1, tag.getIntOr("Level", 1));
        xp = tag.getDoubleOr("Xp", 0.0);
        unspentPoints = tag.getIntOr("UnspentPoints", 0);
        spentPoints.clear();
        CompoundTag pools = tag.getCompoundOrEmpty("Pools");
        for (String key : pools.keySet()) {
            SpellPool pool = SpellPool.byKey(key);
            if (pool != null) {
                spentPoints.put(pool, pools.getIntOr(key, 0));
            }
        }
    }
}
