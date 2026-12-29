package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.util.EntityScale;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import javax.annotation.Nullable;

/**
 * Scales items an entity throws or drops with its size. Pehkui Rebuilt only does this in
 * Player.drop(ItemStack, boolean).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDropMixin {

    @ModifyReturnValue(method = "createItemStackToDrop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("RETURN"))
    private ItemEntity creraces$dropAtSize(@Nullable ItemEntity drop) {
        if (drop != null) {
            EntityScale.sizeDrop(drop, (LivingEntity) (Object) this);
        }
        return drop;
    }
}
