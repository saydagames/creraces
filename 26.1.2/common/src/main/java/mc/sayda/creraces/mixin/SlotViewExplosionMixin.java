package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.scaled.SlotExplosions;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Breaks mini blocks slot by slot (see SlotExplosions). */
@Mixin(ServerExplosion.class)
public abstract class SlotViewExplosionMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "interactWithBlocks", at = @At("HEAD"))
    private void creraces$breakSlotsOneByOne(List<BlockPos> targetBlocks, CallbackInfo ci) {
        if (CreRacesConfig.MINI_RESPECT_HARDNESS.get()) {
            SlotExplosions.breakSlots(level, (ServerExplosion) (Object) this, targetBlocks);
        }
    }
}
