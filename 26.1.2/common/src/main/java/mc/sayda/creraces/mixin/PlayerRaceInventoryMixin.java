package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RaceInventories;
import mc.sayda.creraces.util.IRaceInventoryHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    private void creraces$saveRaceInventories(ValueOutput output, CallbackInfo ci) {
        creraces$raceInventories.save(output, ((Player) (Object) this).registryAccess());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void creraces$loadRaceInventories(ValueInput input, CallbackInfo ci) {
        creraces$raceInventories.load(input, ((Player) (Object) this).registryAccess());
    }
}
