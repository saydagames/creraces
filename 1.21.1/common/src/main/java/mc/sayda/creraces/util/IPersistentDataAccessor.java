package mc.sayda.creraces.util;

import net.minecraft.nbt.CompoundTag;

/** Persistent data that works on every loader, implemented by Entity. */
public interface IPersistentDataAccessor {
    CompoundTag creraces$getPersistentData();
}
