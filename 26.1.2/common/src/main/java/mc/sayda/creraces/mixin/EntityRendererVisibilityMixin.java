package mc.sayda.creraces.mixin;

import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.PossessionClient;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hides entities along with their shadow and name: truly invisible ones, possessing spirits, and
 * those in the spirit realm for others.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererVisibilityMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void creraces$hideFromViewer(Entity entity, Frustum culler, double camX, double camY, double camZ,
            CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        if (ModMobEffects.isInvisible(living) || PossessionClient.hidden(living)) {
            cir.setReturnValue(false);
            return;
        }

        // Only visible from inside the spirit realm
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null || ((IPlayerVariables) viewer).isInSpiritRealm()) {
            return;
        }
        boolean targetInSpirit = living instanceof IPlayerVariables vars
                ? vars.isInSpiritRealm()
                : living.entityTags().contains("creraces:spirit");
        if (targetInSpirit) {
            cir.setReturnValue(false);
        }
    }
}
