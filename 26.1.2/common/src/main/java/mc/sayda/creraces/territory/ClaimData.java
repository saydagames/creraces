package mc.sayda.creraces.territory;

import net.minecraft.resources.Identifier;

import java.util.UUID;

public final class ClaimData {
    private final Identifier raceId;
    private final boolean persistent;
    private final UUID ownerUUID;
    private final int pricePaid;

    public ClaimData(Identifier raceId, boolean persistent, UUID ownerUUID) {
        this(raceId, persistent, ownerUUID, 0);
    }

    public ClaimData(Identifier raceId, boolean persistent, UUID ownerUUID, int pricePaid) {
        this.raceId = raceId;
        this.persistent = persistent;
        this.ownerUUID = ownerUUID;
        this.pricePaid = pricePaid;
    }

    public Identifier getRaceId() { return raceId; }
    public boolean isPersistent() { return persistent; }
    public UUID getOwnerUUID() { return ownerUUID; }
    public int getPricePaid() { return pricePaid; }
}
