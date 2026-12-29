package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.item.TubItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Spills a worn tub by the distance vanilla counts as walking, sprinting or crouching (see TubItem).
// This also runs on the client, where nothing spills
@Mixin(Player.class)
public abstract class WalkingStatsMixin {

    @WrapOperation(method = "checkMovementStatistics", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;"
                    + "awardStat(Lnet/minecraft/resources/ResourceLocation;I)V"))
    private void creraces$spillWornTub(Player player, ResourceLocation stat, int centimetres,
            Operation<Void> original) {
        original.call(player, stat, centimetres);
        boolean walked = stat.equals(Stats.WALK_ONE_CM) || stat.equals(Stats.SPRINT_ONE_CM)
                || stat.equals(Stats.CROUCH_ONE_CM);
        if (walked && player instanceof ServerPlayer serverPlayer) {
            TubItem.walked(serverPlayer, centimetres);
        }
    }
}
