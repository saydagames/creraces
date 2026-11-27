package mc.sayda.creraces.race;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The race of every player who has picked one in this world, so /creraces total can count players
 * who are offline. RaceIncidents.transformPlayer records each change, and the roster is kept with
 * the overworld's saved data.
 */
public final class RaceRoster extends SavedData {
    private static final String DATA_ID = "creraces_race_roster";

    private final Map<UUID, ResourceLocation> races = new HashMap<>();

    public static RaceRoster get(MinecraftServer server) {
        // No datafixer: this is mod data, not level.dat. NeoForge and Fabric API both accept null here.
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RaceRoster::new, RaceRoster::load, null), DATA_ID);
    }

    /** Records the player's race. RaceRegistry.NONE takes them off the roster. */
    public void record(UUID player, ResourceLocation race) {
        boolean changed = race.equals(RaceRegistry.NONE)
                ? races.remove(player) != null
                : !race.equals(races.put(player, race));
        if (changed) {
            setDirty();
        }
    }

    /** The race recorded for the player, or null when they have none. */
    @Nullable
    public ResourceLocation raceOf(UUID player) {
        return races.get(player);
    }

    /** How many players have each race. */
    public Map<ResourceLocation, Integer> counts() {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (ResourceLocation race : races.values()) {
            counts.merge(race, 1, Integer::sum);
        }
        return counts;
    }

    private static RaceRoster load(CompoundTag tag, HolderLookup.Provider registries) {
        RaceRoster roster = new RaceRoster();
        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            ResourceLocation race = ResourceLocation.tryParse(players.getString(key));
            try {
                if (race != null) {
                    roster.races.put(UUID.fromString(key), race);
                }
            } catch (IllegalArgumentException notAUuid) {
                // Only this class writes the file, so a bad key means it was edited by hand: skip it.
            }
        }
        return roster;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag players = new CompoundTag();
        races.forEach((uuid, race) -> players.putString(uuid.toString(), race.toString()));
        tag.put("players", players);
        return tag;
    }
}
