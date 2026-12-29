package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Uses the biome at the slot's real position, or it would rain on mini blocks in a desert. */
@Mixin(BiomeManager.class)
public abstract class SlotViewBiomeMixin {

    @Shadow
    @Final
    private BiomeManager.NoiseBiomeSource noiseBiomeSource;

    @Inject(method = "getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;", at = @At("HEAD"),
            cancellable = true)
    private void creraces$slotBiome(BlockPos pos, CallbackInfoReturnable<Holder<Biome>> cir) {
        if (SlotView.isVirtual(pos) && noiseBiomeSource instanceof Level level) {
            BlockPos real = SlotView.toRealBlock(level, pos);
            if (real != null) {
                cir.setReturnValue(((BiomeManager) (Object) this).getBiome(real));
            }
        }
    }
}
