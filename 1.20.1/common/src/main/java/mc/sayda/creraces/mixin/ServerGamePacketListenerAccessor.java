package mc.sayda.creraces.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Resets the ticks a player has been floating, for Levitation Stones and possession. The server
 * kicks for flying otherwise.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor {
    @Accessor("aboveGroundTickCount")
    void creraces$setAboveGroundTickCount(int ticks);
}
