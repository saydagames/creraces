package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Slots count as loaded when their real position is. NeoForge checks this for crops, saplings and
 * grass. The client counts everything as loaded anyway.
 */
@Mixin(ServerChunkCache.class)
public abstract class SlotViewChunkCacheMixin {

    @Shadow
    @Final
    ServerLevel level;

    @Inject(method = "hasChunk(II)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$slotChunkLoaded(int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(chunkX << 4)) {
            cir.setReturnValue(SlotView.hasChunk(level, chunkX, chunkZ));
        }
    }
}
