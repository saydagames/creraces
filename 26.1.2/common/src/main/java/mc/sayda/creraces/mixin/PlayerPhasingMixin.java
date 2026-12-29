package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.util.IPhasingPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import javax.annotation.Nullable;

// Collision asks for this very often, so only read it once per tick. Stored on the player to keep
// client and server apart
@Mixin(Player.class)
public abstract class PlayerPhasingMixin implements IPhasingPlayer {
    @Unique
    @Nullable
    private Race.Phasing creraces$phasing;
    @Unique
    private int creraces$phasingReadAt = -1;

    @Override
    @Nullable
    public Race.Phasing creraces$phasing() {
        Player player = (Player) (Object) this;
        if (creraces$phasingReadAt != player.tickCount) {
            creraces$phasingReadAt = player.tickCount;
            creraces$phasing = RacePassives.of(player).phasing();
        }
        return creraces$phasing;
    }
}
