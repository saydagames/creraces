package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.render.SlotShading;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Relights mini and large blocks when the light changes (see SlotShading). */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheLightMixin {
    @Shadow
    @Final
    ClientLevel level;

    @Inject(method = "onLightUpdate(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/SectionPos;)V",
            at = @At("HEAD"))
    private void creraces$relightSlots(LightLayer layer, SectionPos section, CallbackInfo ci) {
        SlotShading.lightChanged(level, section);
    }
}
