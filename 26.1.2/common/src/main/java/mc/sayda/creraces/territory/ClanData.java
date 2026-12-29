package mc.sayda.creraces.territory;

import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** A race's relations to others. Neutral is the default and isn't saved. */
public final class ClanData {
    private final Identifier raceId;
    private final Map<Identifier, DiplomacyStatus> relations = new HashMap<>();

    public ClanData(Identifier raceId) {
        this.raceId = raceId;
    }

    public Identifier getRaceId() { return raceId; }

    public DiplomacyStatus getRelation(Identifier other) {
        return relations.getOrDefault(other, DiplomacyStatus.NEUTRAL);
    }

    public void setRelation(Identifier other, DiplomacyStatus status) {
        if (status == DiplomacyStatus.NEUTRAL) {
            relations.remove(other);
        } else {
            relations.put(other, status);
        }
    }

    public Map<Identifier, DiplomacyStatus> getRelations() {
        return Collections.unmodifiableMap(relations);
    }
}
