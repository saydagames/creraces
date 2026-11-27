package mc.sayda.creraces.capability;

import net.minecraft.nbt.CompoundTag;

/** Data that saves to and loads from NBT. */
public interface ISerializableData {
    CompoundTag serialize();

    /** Serialize with an option to include resource values (mana, rage, etc.). */
    default CompoundTag serialize(boolean fullSync) {
        return serialize();
    }

    void deserialize(CompoundTag tag);
}
