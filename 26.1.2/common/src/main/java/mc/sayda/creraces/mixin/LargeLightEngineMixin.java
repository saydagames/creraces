package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.block.scaled.LargeLight;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Adds the light of large blocks to vanilla's block light, which spreads it from there (see LargeLight). */
@Mixin(BlockLightEngine.class)
public abstract class LargeLightEngineMixin {

    @ModifyReturnValue(method = "getEmission(JLnet/minecraft/world/level/block/state/BlockState;)I", at = @At("RETURN"))
    private int creraces$largeLight(int emission, @Local(argsOnly = true) long pos,
            @Local(argsOnly = true) BlockState state) {
        LightEngineAccessor engine = (LightEngineAccessor) this;
        int large = LargeLight.lightIn(engine.creraces$chunkSource().getLevel(), pos, state);
        return large > emission && ((LightSectionStorageInvoker) engine.creraces$storage())
                .creraces$lightOnInSection(SectionPos.blockToSection(pos)) ? large : emission;
    }
}
