package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Plays songs from the real position of a mini or large jukebox. */
@Mixin(SimpleSoundInstance.class)
public abstract class SlotViewJukeboxMixin {

    @ModifyVariable(method = "forJukeboxSong(Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;",
            at = @At("HEAD"), argsOnly = true)
    private static Vec3 creraces$slotSongPlace(Vec3 pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !SlotView.isVirtual(pos.x)) {
            return pos;
        }
        Vec3 real = SlotView.toReal(level, pos.x, pos.y, pos.z);
        return real != null ? real : pos;
    }
}
