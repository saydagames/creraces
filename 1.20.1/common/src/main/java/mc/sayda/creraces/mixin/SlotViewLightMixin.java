package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotLight;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Uses the slot's own light (see SlotLight), for crops, ice and rendering. */
@Mixin(LightEngine.class)
public abstract class SlotViewLightMixin {

    @Shadow
    @Final
    protected LightChunkGetter chunkSource;

    @Inject(method = "getLightValue(Lnet/minecraft/core/BlockPos;)I", at = @At("HEAD"), cancellable = true)
    private void creraces$slotLight(BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (SlotView.isVirtual(pos) && chunkSource.getLevel() instanceof Level level) {
            LightLayer layer = (Object) this instanceof SkyLightEngine ? LightLayer.SKY : LightLayer.BLOCK;
            cir.setReturnValue(SlotLight.lightAt(level, pos, layer));
        }
    }
}
