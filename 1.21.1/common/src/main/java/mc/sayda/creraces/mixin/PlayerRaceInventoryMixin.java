package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RaceInventories;
import mc.sayda.creraces.util.IRaceInventoryHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Saves the race inventories with the player
@Mixin(Player.class)
public abstract class PlayerRaceInventoryMixin implements IRaceInventoryHolder {
    @Unique
    private final RaceInventories creraces$raceInventories = new RaceInventories();

    @Override
    public RaceInventories creraces$raceInventories() {
        return creraces$raceInventories;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void creraces$saveRaceInventories(CompoundTag tag, CallbackInfo ci) {
        creraces$raceInventories.save(tag, ((Player) (Object) this).registryAccess());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void creraces$loadRaceInventories(CompoundTag tag, CallbackInfo ci) {
        creraces$raceInventories.load(tag, ((Player) (Object) this).registryAccess());
    }
}
