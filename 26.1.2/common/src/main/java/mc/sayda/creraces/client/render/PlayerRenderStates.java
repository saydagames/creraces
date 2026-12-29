package mc.sayda.creraces.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Finds the player behind a render state. */
public final class PlayerRenderStates {
    private PlayerRenderStates() {
    }

    /** Null if it isn't a player's. */
    @Nullable
    public static Player playerOf(EntityRenderState state) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && state instanceof AvatarRenderState avatar
                && level.getEntity(avatar.id) instanceof Player player) {
            return player;
        }
        return null;
    }
}
