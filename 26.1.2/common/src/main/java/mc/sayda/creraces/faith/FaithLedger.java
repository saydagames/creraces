package mc.sayda.creraces.faith;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.race.RaceRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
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
import java.util.Objects;
import java.util.UUID;

/**
 * Faith data that is needed while players are offline: their faith and last day online for the
 * rank, unclaimed devotion, their donation boxes, whom they follow and their work as a shrine
 * maiden. Saved with the server.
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
        // As an owner, the last day one of their shrine maidens worked
        long maidenWorkedDay = -1;
        // Goes up each time they let their believers go
        int believerGeneration;
        // As a follower
        @Nullable
        UUID following;
        String followingName = "";
        @Nullable
        GlobalPos maidenBox;
        int daysWorked;
        long lastWorkedDay = -1;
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

    /** Null if they follow no one. */
    @Nullable
    public UUID following(UUID player) {
        Entry entry = entries.get(player);
        return entry != null ? entry.following : null;
    }

    public String followingName(UUID player) {
        Entry entry = entries.get(player);
        return entry != null ? entry.followingName : "";
    }

    /**
     * Makes {@code player} follow {@code owner}, or no one when it is null. A change also ends their
     * work as a shrine maiden, and their work days start over.
     */
    public void follow(UUID player, @Nullable UUID owner, String ownerName) {
        Entry entry = entries.get(player);
        if (entry == null ? owner == null : Objects.equals(entry.following, owner)) {
            return;
        }
        entry = entry(player);
        entry.following = owner;
        entry.followingName = owner != null ? ownerName : "";
        entry.maidenBox = null;
        entry.daysWorked = 0;
        entry.lastWorkedDay = -1;
        setDirty();
    }

    public int followers(UUID owner) {
        int count = 0;
        for (Entry entry : entries.values()) {
            if (owner.equals(entry.following)) {
                count++;
            }
        }
        return count;
    }

    /** The box a player works at as a shrine maiden, null if none. */
    @Nullable
    public GlobalPos maidenBox(UUID player) {
        Entry entry = entries.get(player);
        return entry != null ? entry.maidenBox : null;
    }

    public void setMaidenBox(UUID player, @Nullable GlobalPos box) {
        Entry entry = entry(player);
        if (!Objects.equals(entry.maidenBox, box)) {
            entry.maidenBox = box;
            setDirty();
        }
    }

    /** Counts {@code today} as a work day once and returns the days worked. */
    public int countWorkDay(UUID player, long today) {
        Entry entry = entry(player);
        if (entry.lastWorkedDay != today) {
            entry.lastWorkedDay = today;
            entry.daysWorked++;
            setDirty();
        }
        return entry.daysWorked;
    }

    public int daysWorked(UUID player) {
        Entry entry = entries.get(player);
        return entry != null ? entry.daysWorked : 0;
    }

    /** Believers keep the generation they came to believe in, and no longer count once it's behind. */
    public int believerGeneration(UUID owner) {
        Entry entry = entries.get(owner);
        return entry != null ? entry.believerGeneration : 0;
    }

    /**
     * Lets everyone who believed in {@code owner} go: their followers at once, and their believing
     * mobs when next seen. Returns the followers.
     */
    public List<UUID> releaseBelievers(UUID owner) {
        entry(owner).believerGeneration++;
        List<UUID> followers = new ArrayList<>();
        entries.forEach((player, entry) -> {
            if (owner.equals(entry.following)) {
                followers.add(player);
            }
        });
        for (UUID follower : followers) {
            follow(follower, null, "");
        }
        setDirty();
        return followers;
    }

    public void recordMaidenWork(UUID owner, long day) {
        Entry entry = entry(owner);
        if (entry.maidenWorkedDay < day) {
            entry.maidenWorkedDay = day;
            setDirty();
        }
    }

    /** Whether one of their shrine maidens worked on {@code day} or later. */
    public boolean maidenWorkedSince(UUID owner, long day) {
        Entry entry = entries.get(owner);
        // -1 means never, even when asked about the day before day 0
        return entry != null && entry.maidenWorkedDay >= 0 && entry.maidenWorkedDay >= day;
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
                GlobalPos box = loadPos(boxes.getCompoundOrEmpty(i));
                if (box != null) {
                    entry.boxes.add(box);
                }
            }
            entry.maidenWorkedDay = playerTag.getLongOr("maidenWorkedDay", -1L);
            entry.believerGeneration = playerTag.getIntOr("believerGeneration", 0);
            entry.following = playerTag.read("following", UUIDUtil.CODEC).orElse(null);
            entry.followingName = playerTag.getStringOr("followingName", "");
            entry.maidenBox = playerTag.getCompound("maidenBox").map(FaithLedger::loadPos).orElse(null);
            entry.daysWorked = playerTag.getIntOr("daysWorked", 0);
            entry.lastWorkedDay = playerTag.getLongOr("lastWorkedDay", -1L);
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
                boxes.add(savePos(box));
            }
            playerTag.put("boxes", boxes);
            playerTag.putLong("maidenWorkedDay", entry.maidenWorkedDay);
            playerTag.putInt("believerGeneration", entry.believerGeneration);
            if (entry.following != null) {
                playerTag.store("following", UUIDUtil.CODEC, entry.following);
                playerTag.putString("followingName", entry.followingName);
            }
            if (entry.maidenBox != null) {
                playerTag.put("maidenBox", savePos(entry.maidenBox));
            }
            playerTag.putInt("daysWorked", entry.daysWorked);
            playerTag.putLong("lastWorkedDay", entry.lastWorkedDay);
            players.put(uuid.toString(), playerTag);
        });
        tag.put("players", players);
        return tag;
    }

    private static CompoundTag savePos(GlobalPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", pos.dimension().identifier().toString());
        tag.putLong("pos", pos.pos().asLong());
        return tag;
    }

    @Nullable
    private static GlobalPos loadPos(CompoundTag tag) {
        Identifier dimension = Identifier.tryParse(tag.getStringOr("dimension", ""));
        return dimension != null
                ? GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension),
                        BlockPos.of(tag.getLongOr("pos", 0L)))
                : null;
    }
}
