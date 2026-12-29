package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.render.SlotShading;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Relights mini and large blocks when the server sends light, which doesn't call onLightUpdate (see
 * ClientChunkCacheLightMixin).
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSectionDirtyMixin {

    @Inject(method = "setSectionDirtyWithNeighbors(III)V", at = @At("HEAD"))
    private void creraces$relightSlots(int x, int y, int z, CallbackInfo ci) {
        ClientLevel level = (ClientLevel) (Object) this;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    SlotShading.lightChanged(level, SectionPos.of(x + dx, y + dy, z + dz));
                }
            }
        }
    }
}
