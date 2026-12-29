package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mc.sayda.creraces.race.RaceInventories;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.util.IKeptInventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * creraces:keep_inventory works like the gamerule. Decided once on death, since the condition could
 * change before ServerPlayerMixin copies the items at respawn.
 */
@Mixin(Player.class)
public abstract class PlayerDeathMixin implements IKeptInventory {
    @Unique
    private boolean creraces$keptInventory;

    @ModifyExpressionValue(method = "dropEquipment", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean creraces$keepInventory(boolean keepInventory) {
        Player player = (Player) (Object) this;
        creraces$keptInventory = RacePassives.of(player).keepInventory();
        boolean kept = keepInventory || creraces$keptInventory;
        if (!kept) {
            // Race inventories can drop items as well
            RaceInventories.dropOnDeath(player);
        }
        return kept;
    }

    // Keeps the experience too
    @ModifyExpressionValue(method = "getBaseExperienceReward", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean creraces$keepExperience(boolean keepInventory) {
        return keepInventory || creraces$keptInventory;
    }

    @Override
    public boolean creraces$keptInventory() {
        return creraces$keptInventory;
    }
}
