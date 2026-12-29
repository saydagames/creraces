package mc.sayda.creraces.faith;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.race.RaceRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Faith data that is needed while players are offline: their faith and last day online for the
 * rank, unclaimed devotion, and their donation boxes. Saved with the server.
 */
@SuppressWarnings("null")
public final class FaithLedger extends SavedData {
    // <world>/data/creraces/faith.dat. No DataFixTypes for mod data
    private static final SavedDataType<FaithLedger> TYPE = new SavedDataType<>(CreRaces.id("faith"), FaithLedger::new,
            CompoundTag.CODEC.xmap(FaithLedger::load, FaithLedger::toTag), null);

    private final Map<UUID, Entry> entries = new HashMap<>();

    private static final class Entry {
        double faith;
        long lastSeenDay;
        double heldDevotion;
        final List<GlobalPos> boxes = new ArrayList<>();
    }

    public static FaithLedger get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public void record(UUID player, double faith, long day) {
        Entry entry = entry(player);
        if (entry.faith != faith || entry.lastSeenDay != day) {
            entry.faith = faith;
            entry.lastSeenDay = day;
            setDirty();
        }
    }

    /**
     * From 1 for the most faith in this race. Ties share a rank, and players offline for more than
     * {@code inactiveDays} are skipped.
     */
    public int rank(UUID player, double faith, Identifier race, RaceRoster roster, long today, int inactiveDays) {
        int rank = 1;
        for (Map.Entry<UUID, Entry> other : entries.entrySet()) {
            Entry entry = other.getValue();
            if (other.getKey().equals(player) || entry.faith <= faith || today - entry.lastSeenDay > inactiveDays) {
                continue;
            }
            if (race.equals(roster.raceOf(other.getKey()))) {
                rank++;
            }
        }
        return rank;
    }

    /** For owners that are offline. */
    public void holdDevotion(UUID owner, double amount) {
        entry(owner).heldDevotion += amount;
        setDirty();
    }

    /** Returns the saved devotion and removes it. */
    public double takeHeldDevotion(UUID owner) {
        Entry entry = entries.get(owner);
        if (entry == null || entry.heldDevotion <= 0) {
            return 0;
        }
        double held = entry.heldDevotion;
        entry.heldDevotion = 0;
        setDirty();
        return held;
    }

    public void addBox(UUID owner, GlobalPos box) {
        Entry entry = entry(owner);
        if (!entry.boxes.contains(box)) {
            entry.boxes.add(box);
            setDirty();
        }
    }

    public void removeBox(UUID owner, GlobalPos box) {
        Entry entry = entries.get(owner);
        if (entry != null && entry.boxes.remove(box)) {
            setDirty();
        }
    }

    /** Null if they have none in this dimension. */
    @Nullable
    public BlockPos nearestBox(UUID owner, ResourceKey<Level> dimension, BlockPos pos) {
        Entry entry = entries.get(owner);
        if (entry == null) {
            return null;
        }
        BlockPos nearest = null;
        for (GlobalPos box : entry.boxes) {
            if (box.dimension().equals(dimension)
                    && (nearest == null || box.pos().distSqr(pos) < nearest.distSqr(pos))) {
                nearest = box.pos();
            }
        }
        return nearest;
    }

    /** Keeps the donation boxes, in case they return to a race with faith. */
    public void leaveRace(UUID player) {
        Entry entry = entries.get(player);
        if (entry != null) {
            entry.faith = 0;
            entry.heldDevotion = 0;
            setDirty();
        }
    }

    private Entry entry(UUID player) {
        return entries.computeIfAbsent(player, uuid -> new Entry());
    }

    private static FaithLedger load(CompoundTag tag) {
        FaithLedger ledger = new FaithLedger();
        CompoundTag players = tag.getCompoundOrEmpty("players");
        for (String key : players.keySet()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException notAUuid) {
                // Skip keys that were edited by hand
                continue;
            }
            CompoundTag playerTag = players.getCompoundOrEmpty(key);
            Entry entry = new Entry();
            entry.faith = playerTag.getDoubleOr("faith", 0.0);
            entry.lastSeenDay = playerTag.getLongOr("lastSeenDay", 0L);
            entry.heldDevotion = playerTag.getDoubleOr("heldDevotion", 0.0);
            ListTag boxes = playerTag.getListOrEmpty("boxes");
            for (int i = 0; i < boxes.size(); i++) {
                CompoundTag boxTag = boxes.getCompoundOrEmpty(i);
                Identifier dimension = Identifier.tryParse(boxTag.getStringOr("dimension", ""));
                if (dimension != null) {
                    entry.boxes.add(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension),
                            BlockPos.of(boxTag.getLongOr("pos", 0L))));
                }
            }
            ledger.entries.put(uuid, entry);
        }
        return ledger;
    }

    private CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        CompoundTag players = new CompoundTag();
        entries.forEach((uuid, entry) -> {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putDouble("faith", entry.faith);
            playerTag.putLong("lastSeenDay", entry.lastSeenDay);
            playerTag.putDouble("heldDevotion", entry.heldDevotion);
            ListTag boxes = new ListTag();
            for (GlobalPos box : entry.boxes) {
                CompoundTag boxTag = new CompoundTag();
                boxTag.putString("dimension", box.dimension().identifier().toString());
                boxTag.putLong("pos", box.pos().asLong());
                boxes.add(boxTag);
            }
            playerTag.put("boxes", boxes);
            players.put(uuid.toString(), playerTag);
        });
        tag.put("players", players);
        return tag;
    }
}
