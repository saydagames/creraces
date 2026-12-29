package mc.sayda.creraces.territory;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** A race's relations to others. Neutral is the default and isn't saved. */
public final class ClanData {
    private final ResourceLocation raceId;
    private final Map<ResourceLocation, DiplomacyStatus> relations = new HashMap<>();

    public ClanData(ResourceLocation raceId) {
        this.raceId = raceId;
    }

    public ResourceLocation getRaceId() { return raceId; }

    public DiplomacyStatus getRelation(ResourceLocation other) {
        return relations.getOrDefault(other, DiplomacyStatus.NEUTRAL);
    }

    public void setRelation(ResourceLocation other, DiplomacyStatus status) {
        if (status == DiplomacyStatus.NEUTRAL) {
            relations.remove(other);
        } else {
            relations.put(other, status);
        }
    }

    public Map<ResourceLocation, DiplomacyStatus> getRelations() {
        return Collections.unmodifiableMap(relations);
    }
}
