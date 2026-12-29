package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.client.render.AnimationHandler;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fades in the pose of a gliding dash. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @WrapOperation(method = "extractFlightData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Avatar;getFallFlyingTicks()I"))
    private int creraces$glidePoseTicks(Avatar entity, Operation<Integer> original) {
        return AnimationHandler.isGliding(entity.getUUID())
                ? AnimationHandler.glideTicks(entity.getUUID())
                : original.call(entity);
    }
}
