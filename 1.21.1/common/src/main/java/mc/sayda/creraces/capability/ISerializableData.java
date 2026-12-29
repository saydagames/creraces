package mc.sayda.creraces.capability;

import net.minecraft.nbt.CompoundTag;

public interface ISerializableData {
    CompoundTag serialize();

    /** A partial sync leaves out values the client predicts, such as mana. */
    default CompoundTag serialize(boolean fullSync) {
        return serialize();
    }

    void deserialize(CompoundTag tag);
}
