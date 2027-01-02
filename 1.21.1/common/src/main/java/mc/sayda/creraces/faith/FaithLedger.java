package mc.sayda.creraces.faith;

import mc.sayda.creraces.race.RaceRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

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
 * maiden. Saved with the overworld.
 */
@SuppressWarnings("null")
public final class FaithLedger extends SavedData {
    private static final String DATA_ID = "creraces_faith";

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
        // No DataFixTypes for mod data
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(FaithLedger::new, FaithLedger::load, null), DATA_ID);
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
    public int rank(UUID player, double faith, ResourceLocation race, RaceRoster roster, long today, int inactiveDays) {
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

    private static FaithLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        FaithLedger ledger = new FaithLedger();
        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException notAUuid) {
                // Skip keys that were edited by hand
                continue;
            }
            CompoundTag playerTag = players.getCompound(key);
            Entry entry = new Entry();
            entry.faith = playerTag.getDouble("faith");
            entry.lastSeenDay = playerTag.getLong("lastSeenDay");
            entry.heldDevotion = playerTag.getDouble("heldDevotion");
            ListTag boxes = playerTag.getList("boxes", Tag.TAG_COMPOUND);
            for (int i = 0; i < boxes.size(); i++) {
                GlobalPos box = loadPos(boxes.getCompound(i));
                if (box != null) {
                    entry.boxes.add(box);
                }
            }
            entry.maidenWorkedDay = playerTag.contains("maidenWorkedDay") ? playerTag.getLong("maidenWorkedDay") : -1;
            entry.believerGeneration = playerTag.getInt("believerGeneration");
            if (playerTag.hasUUID("following")) {
                entry.following = playerTag.getUUID("following");
                entry.followingName = playerTag.getString("followingName");
            }
            if (playerTag.contains("maidenBox")) {
                entry.maidenBox = loadPos(playerTag.getCompound("maidenBox"));
            }
            entry.daysWorked = playerTag.getInt("daysWorked");
            entry.lastWorkedDay = playerTag.contains("lastWorkedDay") ? playerTag.getLong("lastWorkedDay") : -1;
            ledger.entries.put(uuid, entry);
        }
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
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
                playerTag.putUUID("following", entry.following);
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
        tag.putString("dimension", pos.dimension().location().toString());
        tag.putLong("pos", pos.pos().asLong());
        return tag;
    }

    @Nullable
    private static GlobalPos loadPos(CompoundTag tag) {
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
        return dimension != null
                ? GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(tag.getLong("pos")))
                : null;
    }
}
