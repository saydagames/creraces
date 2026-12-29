package mc.sayda.creraces.race;

import mc.sayda.creraces.CreRaces;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The race of every player, for /creraces total, which also counts offline ones. Saved with the server. */
public final class RaceRoster extends SavedData {
    // Saved as <world>/data/creraces/race_roster.dat, without DataFixTypes
    private static final SavedDataType<RaceRoster> TYPE = new SavedDataType<>(CreRaces.id("race_roster"),
            RaceRoster::new, CompoundTag.CODEC.xmap(RaceRoster::load, RaceRoster::toTag), null);

    private final Map<UUID, Identifier> races = new HashMap<>();

    public static RaceRoster get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /** RaceRegistry.NONE removes the player. */
    public void record(UUID player, Identifier race) {
        boolean changed = race.equals(RaceRegistry.NONE)
                ? races.remove(player) != null
                : !race.equals(races.put(player, race));
        if (changed) {
            setDirty();
        }
    }

    /** Null if they have none. */
    @Nullable
    public Identifier raceOf(UUID player) {
        return races.get(player);
    }

    /** Number of players per race. */
    public Map<Identifier, Integer> counts() {
        Map<Identifier, Integer> counts = new HashMap<>();
        for (Identifier race : races.values()) {
            counts.merge(race, 1, Integer::sum);
        }
        return counts;
    }

    private static RaceRoster load(CompoundTag tag) {
        RaceRoster roster = new RaceRoster();
        CompoundTag players = tag.getCompoundOrEmpty("players");
        for (String key : players.keySet()) {
            Identifier race = Identifier.tryParse(players.getStringOr(key, ""));
            try {
                if (race != null) {
                    roster.races.put(UUID.fromString(key), race);
                }
            } catch (IllegalArgumentException notAUuid) {
                // Skip keys that were edited by hand
            }
        }
        return roster;
    }

    private CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        CompoundTag players = new CompoundTag();
        races.forEach((uuid, race) -> players.putString(uuid.toString(), race.toString()));
        tag.put("players", players);
        return tag;
    }
}
