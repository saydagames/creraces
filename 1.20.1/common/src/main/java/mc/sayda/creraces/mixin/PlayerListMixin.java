package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.Possession;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    // Vanilla saves a player's mount with them and removes it from the world, which would also
    // remove a player they ride on. So dismount first. Ends possessions as well
    @Inject(method = "remove(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("HEAD"))
    private void creraces$leaveOtherPlayers(ServerPlayer player, CallbackInfo ci) {
        Possession.end(player, false);
        if (player.getVehicle() instanceof Player) {
            player.stopRiding();
        }
    }
}
