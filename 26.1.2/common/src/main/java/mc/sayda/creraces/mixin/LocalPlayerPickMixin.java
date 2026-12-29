package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.EntitySight;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

// The crosshair skips entities the race can't select (see EntitySight)
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerPickMixin {

    @ModifyArg(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"),
            index = 4)
    private static Predicate<Entity> creraces$unselectable(Predicate<Entity> pickable) {
        return pickable.and(entity -> !EntitySight.unselectable(entity));
    }
}
