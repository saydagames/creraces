package mc.sayda.creraces.item;

import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.RecordItem;

/** A RecordItem that looks up its sound later, in case it's registered before the mod's sounds. */
public class LazyRecordItem extends RecordItem {
    private final RegistrySupplier<SoundEvent> sound;

    public LazyRecordItem(int analogOutput, RegistrySupplier<SoundEvent> sound, Item.Properties properties,
            int lengthInSeconds) {
        // "Now Playing" uses this sound, so it has to be the disc's own. The fallback has to be
        // registered, for Forge, and not used by a vanilla disc
        super(analogOutput, sound.isPresent() ? sound.get() : SoundEvents.EMPTY, properties, lengthInSeconds);
        this.sound = sound;
    }

    @Override
    public SoundEvent getSound() {
        return this.sound.get();
    }
}
