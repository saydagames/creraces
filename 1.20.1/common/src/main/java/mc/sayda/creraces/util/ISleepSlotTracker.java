package mc.sayda.creraces.util;

/** The mini block slot of the entity's last bed, or -1. Implemented by LivingEntity. */
public interface ISleepSlotTracker {
    int creraces$getSleepSlot();

    void creraces$setSleepSlot(int slot);
}
