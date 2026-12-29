package mc.sayda.creraces.race;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.SlipperinessTrait;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** creraces:slipperiness, for the block a player walks on. */
public final class SlipperinessRules {
    private SlipperinessRules() {
    }

    public static float apply(LivingEntity entity, float slipperiness) {
        if (!(entity instanceof Player player)) {
            return slipperiness;
        }
        // Half a block below the feet, like vanilla
        BlockPos ground = BlockPos.containing(player.getX(), player.getY() - 0.500001, player.getZ());
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof SlipperinessTrait slippery) {
                slipperiness = slippery.apply(player, ground, slipperiness);
            }
        }
        return slipperiness;
    }
}
